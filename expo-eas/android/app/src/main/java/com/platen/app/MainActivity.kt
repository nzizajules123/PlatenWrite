package com.platen.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.platen.app.ui.PlatenScreen
import com.platen.app.ui.PlatenViewModel
import com.platen.app.ui.theme.PlatenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PlatenTheme {
                val vm: PlatenViewModel = viewModel()
                PlatenScreen(viewModel = vm)
            }
        }
    }
}
