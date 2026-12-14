package com.dalmia.anicca

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.dalmia.anicca.ui.nav.AppNavHost
import com.dalmia.anicca.ui.theme.AniccaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AniccaApp).container
        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { AppNavHost() }
            }
        }
    }
}
