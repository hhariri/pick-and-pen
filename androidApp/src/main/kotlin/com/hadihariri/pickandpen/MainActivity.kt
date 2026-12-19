package com.hadihariri.pickandpen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.hadihariri.pickandpen.ui.App

/** Android's entry point. All it does is draw edge to edge and hand over to the shared App(). */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val storage = (application as PickAndPenApplication).storage
        setContent { App(storage) }
    }
}
