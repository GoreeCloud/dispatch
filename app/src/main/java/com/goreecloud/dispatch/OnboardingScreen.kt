package com.goreecloud.dispatch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(complete: (GuideState) -> Boolean) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var error by remember { mutableStateOf(false) }
    val step = IntroStep.entries[index.coerceIn(0, IntroStep.entries.lastIndex)]
    fun finish(state: GuideState) { error = !complete(state) }
    BackHandler { if (index > 0) index-- else finish(GuideState.DISMISSED) }
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Text("GOREECLOUD / DISPATCH", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            LinearProgressIndicator(progress = { (step.ordinal + 1f) / IntroStep.entries.size }, modifier = Modifier.fillMaxWidth())
            Text("Step ${step.ordinal + 1} of ${IntroStep.entries.size}", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(24.dp))
            Text(step.heading, style = MaterialTheme.typography.displaySmall)
            Text(step.description, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(24.dp))
            if (error) Text("Guide preference could not be saved. You can retry.", color = MaterialTheme.colorScheme.error)
            Button(onClick = { if (step.next() == null) finish(GuideState.FINISHED) else index++ }, modifier = Modifier.fillMaxWidth()) {
                Text(if (step.next() == null) "Start using Dispatch" else "Continue")
            }
            if (step.previous() != null) OutlinedButton(onClick = { index-- }, modifier = Modifier.fillMaxWidth()) { Text("Back") }
            TextButton(onClick = { finish(GuideState.DISMISSED) }, modifier = Modifier.fillMaxWidth()) { Text("Skip guide") }
        }
    }
}
