package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppPreferences
import com.example.core.LocalAppLanguage
import com.example.ui.AppRoot
import com.example.ui.theme.ManobotarSebaTheme
import com.google.firebase.FirebaseApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AppPreferences.init(applicationContext)
        com.example.data.media.AppImageLoader.init(applicationContext)
        com.example.data.media.AppMediaContextHolder.init(applicationContext)
        if (FirebaseApp.getApps(applicationContext).isEmpty()) {
            runCatching { FirebaseApp.initializeApp(applicationContext) }
        }
        setContent {
            val isDark by AppPreferences.isDarkMode.collectAsStateWithLifecycle()
            val language by AppPreferences.language.collectAsStateWithLifecycle()

            LaunchedEffect(isDark) {
                if (isDark) {
                    val darkBg = android.graphics.Color.parseColor("#0B1120")
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(darkBg),
                        navigationBarStyle = SystemBarStyle.dark(darkBg)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.WHITE,
                            android.graphics.Color.WHITE
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.WHITE,
                            android.graphics.Color.WHITE
                        )
                    )
                }
            }

            CompositionLocalProvider(LocalAppLanguage provides language) {
                ManobotarSebaTheme(darkTheme = isDark) {
                    AppRoot()
                }
            }
        }
    }
}
