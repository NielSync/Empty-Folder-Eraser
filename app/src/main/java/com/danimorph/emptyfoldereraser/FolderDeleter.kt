package com.danimorph.emptyfoldereraser

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/// Deletes folders previously found by [Scanner].
///
/// Every path is re-validated right before deletion: it must still exist,
/// still be empty, live under the scan root and touch none of the excluded
/// names anywhere in its path. Children are deleted before their parents so
/// nested selections work.
object FolderDeleter {
    data class Result(val deleted: List<String>, val failures: Map<String, String>)

    fun delete(
        scope: CoroutineScope,
        paths: List<String>,
        root: String,
        excludedNames: Set<String>,
        onResult: (Result) -> Unit,
    ) {
        scope.launch(Dispatchers.IO) {
            val result = deleteSync(paths, root, excludedNames)
            withContext(Dispatchers.Main) { onResult(result) }
        }
    }

    private fun deleteSync(paths: List<String>, root: String, excludedNames: Set<String>): Result {
        val deleted = mutableListOf<String>()
        val failures = linkedMapOf<String, String>()
        val rootPrefix = if (root.endsWith('/')) root else "$root/"

        for (path in paths.sortedByDescending { it.length }) {
            if (path == root || !path.startsWith(rootPrefix)) {
                failures[path] = "Outside the scan root"
                continue
            }
            val relative = path.removePrefix(rootPrefix)
            if (relative.split('/').any { it in excludedNames }) {
                failures[path] = "Protected location"
                continue
            }
            val dir = File(path)
            try {
                if (!dir.exists()) {
                    // Already gone counts as success: the goal is a folder-free path.
                    deleted.add(path)
                    continue
                }
                if (!dir.listFiles().isNullOrEmpty()) {
                    failures[path] = "No longer empty"
                    continue
                }
                if (dir.delete()) {
                    deleted.add(path)
                } else {
                    failures[path] = "Delete failed"
                }
            } catch (e: Exception) {
                failures[path] = e.message ?: "Delete failed"
            }
        }
        return Result(deleted, failures)
    }
}
