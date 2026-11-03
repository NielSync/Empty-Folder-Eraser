package com.danimorph.emptyfoldereraser

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files

data class ScanProgress(val scannedDirs: Int, val emptyFound: Int)

data class ScanResult(
    val emptyFolders: List<String>,
    val scannedDirs: Int,
    val unreadableDirs: List<String>,
)

/// Recursively scans a storage tree for folders that contain nothing at all.
///
/// The scan runs on Dispatchers.IO with live progress; [cancel] terminates
/// it immediately. Hidden folders and excluded names are skipped, symlinks
/// are never followed.
class Scanner {
    private val _progress = MutableStateFlow(ScanProgress(0, 0))
    val progress: StateFlow<ScanProgress> = _progress.asStateFlow()

    private var job: Job? = null
    val isRunning: Boolean get() = job?.isActive == true

    fun start(
        scope: CoroutineScope,
        root: String,
        includeHidden: Boolean,
        excludedNames: Set<String>,
        onResult: (ScanResult) -> Unit,
    ) {
        cancel()
        job = scope.launch(Dispatchers.IO) {
            val empty = mutableListOf<String>()
            val unreadable = mutableListOf<String>()
            var scanned = 0
            var lastReported = 0

            suspend fun walk(dir: File) {
                coroutineContext.ensureActive()
                val entries = dir.listFiles() ?: run {
                    unreadable.add(dir.path)
                    return
                }
                scanned++
                if (entries.isEmpty()) {
                    empty.add(dir.path)
                } else {
                    for (entry in entries) {
                        if (Files.isSymbolicLink(entry.toPath())) continue
                        val name = entry.name
                        if (!includeHidden && name.startsWith(".")) continue
                        if (name in excludedNames) continue
                        if (entry.isDirectory) walk(entry)
                    }
                }
                if (scanned - lastReported >= 128) {
                    lastReported = scanned
                    _progress.value = ScanProgress(scanned, empty.size)
                }
            }

            try {
                walk(File(root))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Whatever was collected so far is still worth reporting.
            }
            val result = ScanResult(empty.toList(), scanned, unreadable.toList())
            withContext(Dispatchers.Main) { onResult(result) }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
    }
}
