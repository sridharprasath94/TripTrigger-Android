package com.flash.triptrigger.app

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.flash.triptrigger.app.navigation.NavGraph
import com.flash.triptrigger.core.common.ui.theme.TripTriggerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        try {
            setContent {
                TripTriggerTheme {
                    NavGraph()
                }
            }
        } catch (e: Exception){
            Log.e("MainActivity", "Exception $e")
        }

    }
}