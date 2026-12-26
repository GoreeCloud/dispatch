package com.goreecloud.dispatch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun FileScreen(file: FileRoute, discover: (FileRoute) -> List<Handler>,
               open: (FileRoute, String) -> Unit, busy: Boolean, notice: String, cancel: () -> Unit) {
    var handlers by remember(file) { mutableStateOf(discover(file)) }
    var selected by remember(file) { mutableStateOf<String?>(null) }
    BackHandler { cancel() }
    LaunchedEffect(notice) {
        if (notice.isNotEmpty()) { handlers = discover(file); selected = null }
    }
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Open selected file", style = MaterialTheme.typography.headlineLarge)
                Text("Type: ${file.mime}")
                Text("Dispatch passes temporary read access to this selected file only. The recipient may retain a copy or already have other access. No saved file history.")
                if (handlers.isEmpty()) Text("No compatible application found, or file access expired.")
            }
            items(handlers, key = { it.id }) { handler ->
                OutlinedButton(enabled = !busy, onClick = { selected = handler.id }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(if (handler.id == selected) "Selected: ${handler.label}" else handler.label)
                        Text(handler.id.substringBefore('/'), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                if (notice.isNotEmpty()) Text(notice, color = MaterialTheme.colorScheme.error)
                if (busy) { CircularProgressIndicator(); Text("Checking file access") }
                Button(enabled = !busy && selected != null && handlers.any { it.id == selected }, onClick = {
                    val target = selected ?: return@Button
                    open(file, target)
                }, modifier = Modifier.fillMaxWidth()) { Text("Open file once") }
                TextButton(onClick = cancel) { Text("Cancel") }
            }
        }
    }
}
