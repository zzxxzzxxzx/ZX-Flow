package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppThemeMode
import com.example.ui.StudioScreen
import com.example.ui.WallpaperViewModel
import com.example.ui.theme.PrismDriftTheme

class MainActivity : ComponentActivity() {

    private val viewModel: WallpaperViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isAmoled = uiState.config.appThemeMode == AppThemeMode.AMOLED
            val darkTheme = when (uiState.config.appThemeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.DARK -> true
                AppThemeMode.AMOLED -> true
            }

            PrismDriftTheme(
                darkTheme = darkTheme,
                amoledMode = isAmoled
            ) {
                StudioScreen(viewModel = viewModel)
            }
        }
    }
}
