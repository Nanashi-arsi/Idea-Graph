package com.example.ideagraph

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.example.ideagraph.ui.IdeaGraphApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFB9D67C),
                    onPrimary = Color(0xFF243400),
                    primaryContainer = Color(0xFF354B11),
                    secondary = Color(0xFFC6CDB4),
                    background = Color(0xFF101410),
                    surface = Color(0xFF151A15),
                    surfaceVariant = Color(0xFF292F27),
                    outline = Color(0xFF89917E),
                ),
            ) {
                IdeaGraphApp()
            }
        }
    }
}
