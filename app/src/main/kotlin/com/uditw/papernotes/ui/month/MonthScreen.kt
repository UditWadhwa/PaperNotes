package com.uditw.papernotes.ui.month

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthScreen(yearMonth: String, onOpenDay: (String) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val factory = remember { ViewModelFactory(ctx) }
    val vm: MonthViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsState()

    val ym = remember(yearMonth) { runCatching { YearMonth.parse(yearMonth) }.getOrNull() }

    LaunchedEffect(ym) { ym?.let(vm::load) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ym?.format(DateTimeFormatter.ofPattern("MMMM yyyy")) ?: "Month") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            LazyColumn {
                items(state.notes) { note ->
                    val preview = note.body.replace('\n', ' ').take(60)
                    Column(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenDay(note.noteDate.toString()) }.padding(16.dp)
                    ) {
                        Text(
                            note.noteDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(preview, style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
