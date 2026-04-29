package com.uditw.papernotes.ui.capture

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.uditw.papernotes.ui.ViewModelFactory
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureScreen(source: String, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val factory = remember { ViewModelFactory(ctx) }
    val vm: CaptureViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsState()

    val gallery = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? -> if (uri != null) vm.runOcr(uri) }

    val camera = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        // The take-picture contract writes to a Uri we pre-allocated; for the v0
        // we just nudge the user to the gallery if camera capture succeeded but the
        // file URI flow is not yet wired. The Capture screen still works via gallery.
        if (ok) onDone()
    }

    LaunchedEffect(source) {
        if (source == "gallery") {
            gallery.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        // Camera capture is left as a follow-up — see README §Known follow-ups.
    }

    LaunchedEffect(state.saved) { if (state.saved) onDone() }

    Scaffold(topBar = { TopAppBar(title = { Text("Reviewing capture") }) }) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.running) {
                Row { CircularProgressIndicator(); Spacer(Modifier.height(0.dp)); Text(" Running OCR…") }
            }
            state.error?.let { Text("Error: $it") }

            val dateLabel = state.date?.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")) ?: "(date not detected)"
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Detected date: $dateLabel")
                OutlinedButton(onClick = {
                    val today = state.date ?: LocalDate.now()
                    DatePickerDialog(
                        ctx,
                        { _, year, month, day -> vm.setDate(LocalDate.of(year, month + 1, day)) },
                        today.year, today.monthValue - 1, today.dayOfMonth
                    ).show()
                }) { Text("Pick date") }
            }

            OutlinedTextField(
                value = state.bodyText,
                onValueChange = vm::setBody,
                label = { Text("Body") },
                modifier = Modifier.fillMaxWidth().height(240.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = vm::save, modifier = Modifier.weight(1f), enabled = state.date != null && state.bodyText.isNotBlank()) {
                    Text("Save")
                }
                OutlinedButton(onClick = onDone, modifier = Modifier.weight(1f)) { Text("Discard") }
            }
        }
    }
}
