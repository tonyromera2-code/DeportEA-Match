package com.example.deporteamatchfrontend

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.deporteamatchfrontend.navigation.NavigationWrapper
import com.example.deporteamatchfrontend.ui.theme.DeportEAMatchFrontendTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DeportEAMatchFrontendTheme {
                NavigationWrapper()
            }
        }
    }
}