package com.goreecloud.dispatch

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun FileScreen(file: FileRoute, discover: (FileRoute) -> List<Handler>,
               open: (FileRoute, String) -> Boolean, cancel: () -> Unit) {
    var handlers by remember(file) { mutableStateOf(discover(file)) }
    var selected by remember(file) { mutableStateOf<String?>(null) }
    var error by remember(file) { mutableStateOf("") }
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Open selected file", style = MaterialTheme.typography.headlineLarge)
                Text("Type: ${file.mime}")
                Text("Dispatch passes temporary read access to this selected file only. The recipient may retain a copy or already have other access. No saved file history.")
                if (handlers.isEmpty()) Text("No compatible application found, or file access expired.")
            }
            items(handlers, key = { it.id }) { handler ->
                OutlinedButton(onClick = { selected = handler.id; error = "" }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(if (handler.id == selected) "Selected: ${handler.label}" else handler.label)
                        Text(handler.id.substringBefore('/'), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                Button(enabled = selected != null && handlers.any { it.id == selected }, onClick = {
                    val target = selected ?: return@Button
                    if (!open(file, target)) { handlers = discover(file); selected = null; error = "File access or application is no longer available." }
                }, modifier = Modifier.fillMaxWidth()) { Text("Open file once") }
                TextButton(onClick = cancel) { Text("Cancel") }
            }
        }
    }
}
