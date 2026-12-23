package de.jamdevlab.sensorium.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    private var requested by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // After a restart by the system the app stays where the user was.
        if (savedInstanceState == null) requested = requestedTool(intent)
        enableEdgeToEdge()
        setContent { App(requested) { requested = null } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        requested = requestedTool(intent) ?: requested
    }
}
