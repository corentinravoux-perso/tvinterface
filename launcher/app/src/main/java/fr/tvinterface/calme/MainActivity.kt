package fr.tvinterface.calme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import fr.tvinterface.calme.ui.Home

class MainActivity : ComponentActivity() {
    private var installed by mutableStateOf(emptyList<InstalledApp>())
    private var resumes by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // On the TV, Calme is only a door to the Freebox Pop, which runs the real one.
        if (isFireTv(this)) {
            showCalme(this)
            finish()
            return
        }
        enableEdgeToEdge()
        // Home is the bottom of the stack: Back has nowhere to go.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })
        setContent {
            Home(installed, resumes) { entry -> open(this, entry, installed) }
        }
    }

    override fun onResume() {
        super.onResume()
        installed = installedApps(this)
        resumes++
    }
}
