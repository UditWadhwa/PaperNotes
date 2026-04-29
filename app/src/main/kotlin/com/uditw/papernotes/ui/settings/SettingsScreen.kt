package com.uditw.papernotes.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.uditw.papernotes.ui.ViewModelFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val factory = remember { ViewModelFactory(ctx) }
    val vm: SettingsViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(value = state.remoteUrl, onValueChange = vm::setRemoteUrl, label = { Text("Remote URL") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = state.branch, onValueChange = vm::setBranch, label = { Text("Branch") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = state.authorName, onValueChange = vm::setAuthorName, label = { Text("Author name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = state.authorEmail, onValueChange = vm::setAuthorEmail, label = { Text("Author email") }, modifier = Modifier.fillMaxWidth())

            HorizontalDivider()
            Text("SSH key", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = vm::generateKey) { Text(if (state.publicKey == null) "Generate SSH key" else "Regenerate") }
                OutlinedButton(onClick = vm::copyPublicKey, enabled = state.publicKey != null) { Text("Copy public key") }
            }
            state.publicKey?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

            HorizontalDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = vm::save) { Text("Save") }
                OutlinedButton(onClick = vm::testConnection) { Text("Test connection") }
            }
            state.testResult?.let { Text(it) }
        }
    }
}
