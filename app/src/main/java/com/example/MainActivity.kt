package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HearthsteadDatabase
import com.example.data.local.HouseholdPreferencesStore
import com.example.data.repository.HomeLedgerRepository
import com.example.ui.HearthsteadApp
import com.example.ui.theme.HearthsteadTheme
import com.example.ui.viewmodel.HomeLedgerViewModel
import com.example.widget.HearthsteadWidgetUpdater

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = HearthsteadDatabase.getInstance(applicationContext)
        val preferencesStore = HouseholdPreferencesStore(applicationContext)
        val repository = HomeLedgerRepository(database, preferencesStore)
        val viewModel = ViewModelProvider(
            this,
            HomeLedgerViewModel.Factory(
                repository = repository,
                onWidgetDataChanged = { HearthsteadWidgetUpdater.refreshAllAsync(applicationContext) }
            )
        )[HomeLedgerViewModel::class.java]

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            HearthsteadTheme(themeMode = uiState.preferences.themeMode) {
                HearthsteadApp(viewModel = viewModel)
            }
        }
    }
}
