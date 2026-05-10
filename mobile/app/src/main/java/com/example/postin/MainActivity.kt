package com.example.postin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.postin.core.designsystem.theme.PostInTheme
import com.example.postin.features.main.PostInApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PostInTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    PostInApp(
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}