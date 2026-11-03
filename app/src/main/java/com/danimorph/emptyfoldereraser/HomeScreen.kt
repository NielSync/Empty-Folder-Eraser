package com.danimorph.emptyfoldereraser

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch

private const val DEFAULT_ROOT = "/storage/emulated/0"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(appState: AppState, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scanner = remember { Scanner() }
    val progress by scanner.progress.collectAsState()

    var hasAccess by remember { mutableStateOf(StorageAccess.hasAccess(context)) }
    var scanning by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ScanResult?>(null) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }

    // Re-check "All files access" when returning from the settings screen.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) hasAccess = StorageAccess.hasAccess(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    DisposableEffect(Unit) {
        onDispose { scanner.cancel() }
    }

    fun startScan() {
        if (scanning || deleting) return
        if (!StorageAccess.hasAccess(context)) {
            StorageAccess.request(context)
            hasAccess = StorageAccess.hasAccess(context)
            return
        }
        hasAccess = true
        scanning = true
        result = null
        selected = emptySet()
        scanner.start(scope, DEFAULT_ROOT, appState.includeHidden, appState.allExclusions) { res ->
            scanning = false
            result = res
            selected = emptySet()
        }
    }

    fun deleteSelected() {
        val paths = selected.toList()
        if (paths.isEmpty() || deleting) return
        deleting = true
        FolderDeleter.delete(scope, paths, DEFAULT_ROOT, appState.allExclusions) { res ->
            deleting = false
            val message = if (res.failures.isEmpty()) {
                "Deleted ${formatCount(res.deleted.size)} empty " +
                    if (res.deleted.size == 1) "folder" else "folders"
            } else {
                "Deleted ${res.deleted.size}, ${res.failures.size} failed " +
                    "(${res.failures.values.first()})"
            }
            scope.launch { snackbarHostState.showSnackbar(message) }
            // Folders that just lost their last child show up on a fresh scan.
            startScan()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Empty Folder Eraser") },
                actions = {
                    if (result != null && !scanning) {
                        IconButton(onClick = { result = null; selected = emptySet() }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Discard results")
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!scanning && result != null && selected.isNotEmpty()) {
                DeleteBar(
                    count = selected.size,
                    deleting = deleting,
                    onDelete = { confirmDelete = true },
                )
            }
        },
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding)) {
            when {
                scanning -> ScanningView(
                    progress = progress,
                    onCancel = {
                        scanner.cancel()
                        scanning = false
                        result = null
                    },
                )
                result == null -> IdleView(
                    hasAccess = hasAccess,
                    onScan = ::startScan,
                    onGrant = {
                        StorageAccess.request(context)
                        hasAccess = StorageAccess.hasAccess(context)
                    },
                )
                else -> ResultsView(
                    res = result!!,
                    selected = selected,
                    onToggle = { path, checked ->
                        selected = if (checked) selected + path else selected - path
                    },
                    onSelectAll = { selected = result!!.emptyFolders.toSet() },
                    onClear = { selected = emptySet() },
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete empty folders?") },
            text = {
                Text(
                    "This permanently deletes ${formatCount(selected.size)} empty " +
                        "${if (selected.size == 1) "folder" else "folders"} from your storage. " +
                        "This cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        deleteSelected()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun IdleView(hasAccess: Boolean, onScan: () -> Unit, onGrant: () -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item { Spacer(Modifier.height(40.dp)) }
        item {
            Box(
                Modifier
                    .size(136.dp)
                    .clip(RoundedCornerShape(36.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                BroomIcon(96.dp, MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        item { Spacer(Modifier.height(28.dp)) }
        item {
            Text(
                "Sweep away empty folders",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Text(
                "Scans your storage for folders that hold nothing at all and " +
                    "removes them in one tap. Files are never touched.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        item { Spacer(Modifier.height(32.dp)) }
        if (!hasAccess) {
            item { AccessCard(onGrant) }
            item { Spacer(Modifier.height(16.dp)) }
        }
        item {
            Button(
                onClick = onScan,
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Scan for empty folders", fontSize = 16.sp)
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
        item {
            Card(Modifier.fillMaxWidth()) {
                ListItem(
                    leadingContent = {
                        Icon(Icons.Outlined.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    headlineContent = { Text("Primary storage") },
                    supportingContent = { Text(DEFAULT_ROOT) },
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AccessCard(onGrant: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.FolderOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    "Storage access is needed to scan your files",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onGrant, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.LockOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Grant access")
            }
        }
    }
}

@Composable
private fun ScanningView(progress: ScanProgress, onCancel: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(Modifier.size(72.dp), strokeWidth = 6.dp)
        Spacer(Modifier.height(32.dp))
        Text("Checking folders…", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            if (progress.scannedDirs == 0) {
                "Preparing scan…"
            } else {
                "${formatCount(progress.scannedDirs)} folders checked · " +
                    "${formatCount(progress.emptyFound)} empty found"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        TextButton(onClick = onCancel) {
            Icon(Icons.Outlined.Close, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Cancel")
        }
    }
}

@Composable
private fun ResultsView(
    res: ScanResult,
    selected: Set<String>,
    onToggle: (String, Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
) {
    if (res.emptyFolders.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                Icons.Outlined.FolderOff,
                contentDescription = null,
                Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(16.dp))
            Text("Nothing to sweep", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "No empty folders found — storage looks clean.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${formatCount(res.emptyFolders.size)} empty " +
                    "${if (res.emptyFolders.size == 1) "folder" else "folders"} · " +
                    "${formatCount(res.scannedDirs)} checked",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onSelectAll) { Text("Select all") }
            TextButton(onClick = onClear) { Text("Clear") }
        }
        if (res.unreadableDirs.isNotEmpty()) {
            Text(
                "${formatCount(res.unreadableDirs.size)} " +
                    "${if (res.unreadableDirs.size == 1) "folder was" else "folders were"} " +
                    "unreadable and skipped.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        LazyColumn(Modifier.weight(1f)) {
            items(res.emptyFolders, key = { it }) { path ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(path, path !in selected) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.FolderOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp),
                    )
                    Column(Modifier.weight(1f).padding(start = 16.dp, end = 8.dp)) {
                        Text(path.substringAfterLast('/'), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            path,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Checkbox(
                        checked = path in selected,
                        onCheckedChange = { onToggle(path, it) },
                    )
                }
                HorizontalDivider(
                    Modifier.padding(start = 56.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun DeleteBar(count: Int, deleting: Boolean, onDelete: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        if (deleting) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom = 12.dp))
        }
        Button(
            onClick = onDelete,
            enabled = !deleting,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
        ) {
            Icon(Icons.Outlined.Delete, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Delete ${formatCount(count)} ${if (count == 1) "folder" else "folders"}")
        }
    }
}
