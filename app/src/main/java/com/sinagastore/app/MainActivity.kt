package com.sinagastore.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.sinagastore.app.navigation.SinagaNavigation
import com.sinagastore.app.ui.theme.SinagaStoreTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            val systemDarkMode = isSystemInDarkTheme()

            var isDarkMode by rememberSaveable {
                mutableStateOf(systemDarkMode)
            }

            SinagaStoreTheme(
                darkTheme = isDarkMode
            ) {
                SinagaNavigation(
                    isDarkMode = isDarkMode,
                    onDarkModeChange = {
                        isDarkMode = it
                    }
                )
            }
        }
    }
}