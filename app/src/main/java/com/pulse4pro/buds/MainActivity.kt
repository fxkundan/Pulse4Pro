package com.pulse4pro.buds

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulse4pro.buds.ui.BudsViewModel
import com.pulse4pro.buds.ui.Pulse4ProRoot
import com.pulse4pro.buds.ui.theme.Pulse4ProTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            Pulse4ProTheme {
                val vm: BudsViewModel = viewModel()
                Pulse4ProRoot(viewModel = vm)
            }
        }
    }
}
