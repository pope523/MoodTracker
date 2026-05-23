package com.moodtracker.app.ui.screens

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.moodtracker.app.MoodTrackerApp
import com.moodtracker.app.util.PreferencesManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// -- ViewModel --

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = PreferencesManager(application)

    val intervalMinutes = prefs.promptIntervalMinutes
    val quietStart = prefs.quietStartHour
    val quietEnd = prefs.quietEndHour

    fun setInterval(minutes: Int) {
        viewModelScope.launch {
            prefs.setPromptInterval(minutes)
            (getApplication<MoodTrackerApp>()).rescheduleReminder(minutes)
        }
    }

    fun setQuietStart(hour: Int) {
        viewModelScope.launch {
            val end = prefs.quietEndHour.first()
            prefs.setQuietHours(hour, end)
        }
    }

    fun setQuietEnd(hour: Int) {
        viewModelScope.launch {
            val start = prefs.quietStartHour.first()
            prefs.setQuietHours(start, hour)
        }
    }
}

// -- Screen --

@Composable
fun SettingsScreen(vm: SettingsViewModel = viewModel()) {
    val interval by vm.intervalMinutes.collectAsState(initial = PreferencesManager.DEFAULT_INTERVAL)
    val quietStart by vm.quietStart.collectAsState(initial = PreferencesManager.DEFAULT_QUIET_START)
    val quietEnd by vm.quietEnd.collectAsState(initial = PreferencesManager.DEFAULT_QUIET_END)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        // -- Prompt interval --
        Text(text = "Check-in every", style = MaterialTheme.typography.bodySmall)
        StepperRow(
            label = "$interval min",
            onMinus = { if (interval > 15) vm.setInterval(interval - 15) },
            onPlus = { if (interval < 120) vm.setInterval(interval + 15) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // -- Quiet hours --
        Text(text = "Quiet hours", style = MaterialTheme.typography.bodySmall)

        Text(text = "Start", style = MaterialTheme.typography.bodySmall)
        StepperRow(
            label = "${quietStart}:00",
            onMinus = { if (quietStart > 0) vm.setQuietStart(quietStart - 1) },
            onPlus = { if (quietStart < 23) vm.setQuietStart(quietStart + 1) }
        )

        Text(text = "End", style = MaterialTheme.typography.bodySmall)
        StepperRow(
            label = "${quietEnd}:00",
            onMinus = { if (quietEnd > 0) vm.setQuietEnd(quietEnd - 1) },
            onPlus = { if (quietEnd < 23) vm.setQuietEnd(quietEnd + 1) }
        )
    }
}

@Composable
private fun StepperRow(label: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        FilledIconButton(onClick = onMinus, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.Remove, contentDescription = "Decrease")
        }
        Text(text = label, style = MaterialTheme.typography.titleMedium)
        FilledIconButton(onClick = onPlus, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.Add, contentDescription = "Increase")
        }
    }
}
