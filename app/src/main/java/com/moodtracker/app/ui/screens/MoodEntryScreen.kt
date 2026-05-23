package com.moodtracker.app.ui.screens

import android.app.Application
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.moodtracker.app.data.MoodRepository
import com.moodtracker.app.data.local.MoodDatabase
import com.moodtracker.app.data.remote.MoodApiService
import com.moodtracker.app.util.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// -- ViewModel --

class MoodEntryViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = PreferencesManager(application)
    private var repository: MoodRepository? = null

    private val _uiState = MutableStateFlow<MoodUiState>(MoodUiState.Idle)
    val uiState: StateFlow<MoodUiState> = _uiState

    private val _transcript = MutableStateFlow("")
    val transcript: StateFlow<String> = _transcript

    private fun getRepository() = viewModelScope.launch {
        if (repository == null) {
            val url = prefs.webhookUrl.first()
            val db = MoodDatabase.getInstance(getApplication())
            repository = MoodRepository(db, MoodApiService(url))
        }
    }

    fun setTranscript(text: String) {
        _transcript.value = text
        _uiState.value = MoodUiState.HasTranscript
    }

    fun clearTranscript() {
        _transcript.value = ""
        _uiState.value = MoodUiState.Idle
    }

    fun submit() {
        val text = _transcript.value
        if (text.isBlank()) return

        _uiState.value = MoodUiState.Submitting
        viewModelScope.launch {
            getRepository().join()
            try {
                repository?.saveMoodEntry(text)
                _uiState.value = MoodUiState.Submitted
            } catch (e: Exception) {
                // Entry is saved locally even if sync fails
                _uiState.value = MoodUiState.Submitted
            }
        }
    }
}

sealed class MoodUiState {
    data object Idle : MoodUiState()
    data object HasTranscript : MoodUiState()
    data object Submitting : MoodUiState()
    data object Submitted : MoodUiState()
}

// -- Screen --

@Composable
fun MoodEntryScreen(
    onNavigateToSettings: () -> Unit,
    vm: MoodEntryViewModel = viewModel()
) {
    val uiState by vm.uiState.collectAsState()
    val transcript by vm.transcript.collectAsState()

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        result.data?.let { data ->
            val results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = results?.firstOrNull() ?: ""
            if (spoken.isNotBlank()) {
                vm.setTranscript(spoken)
            }
        }
    }

    val voiceIntent = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PROMPT, "How are you feeling?")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (uiState) {
            is MoodUiState.Idle -> {
                Text(
                    text = "How are you\nfeeling?",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Big mic button
                FilledIconButton(
                    onClick = { voiceLauncher.launch(voiceIntent) },
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Speak",
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Settings button
                IconButton(onClick = onNavigateToSettings) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings"
                    )
                }
            }

            is MoodUiState.HasTranscript -> {
                Text(
                    text = transcript,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Submit
                Button(
                    onClick = { vm.submit() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Text(" Save")
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Re-record
                Button(
                    onClick = {
                        vm.clearTranscript()
                        voiceLauncher.launch(voiceIntent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Text(" Redo")
                }
            }

            is MoodUiState.Submitting -> {
                Text(
                    text = "Saving...",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }

            is MoodUiState.Submitted -> {
                Text(
                    text = "✓ Saved",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = { vm.clearTranscript() }) {
                    Icon(Icons.Filled.Mic, contentDescription = null)
                    Text(" New entry")
                }
            }
        }
    }
}
