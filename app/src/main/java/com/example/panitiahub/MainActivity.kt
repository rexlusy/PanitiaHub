 package com.example.panitiahub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.panitiahub.ui.navigation.PanitiaHubApp
import com.example.panitiahub.ui.theme.PanitiaHubTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PanitiaHubTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PanitiaHubApp()
                }
            }
        }
    }
}
