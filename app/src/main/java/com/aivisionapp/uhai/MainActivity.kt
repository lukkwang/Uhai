package com.aivisionapp.uhai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aivisionapp.uhai.ui.UhaiViewModel
import com.aivisionapp.uhai.ui.theme.UhaiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        //installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UhaiTheme {
                UhaiApp(viewModel(factory = UhaiViewModel.Factory))
            }
        }
    }
}
