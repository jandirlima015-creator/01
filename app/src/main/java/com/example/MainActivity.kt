package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.BarberViewModel
import com.example.ui.screens.BarberUiScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Instantiate the ViewModel using our custom Factory
        val viewModel: BarberViewModel by viewModels {
            BarberViewModel.Factory(applicationContext)
        }
        
        setContent {
            MyApplicationTheme {
                BarberUiScreen(viewModel = viewModel)
            }
        }
    }
}
