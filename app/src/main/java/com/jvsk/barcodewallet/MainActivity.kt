package com.example.barcodewallet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.navigation.compose.rememberNavController
import com.example.barcodewallet.navigation.NavGraph
import com.example.barcodewallet.ui.theme.BarcodeWalletTheme
import com.example.barcodewallet.viewmodel.CodeViewModel
import com.example.barcodewallet.viewmodel.CodeViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: CodeViewModel by viewModels {
        CodeViewModelFactory((application as BarcodeWalletApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BarcodeWalletTheme {
                val navController = rememberNavController()
                NavGraph(
                    navController = navController,
                    viewModel = viewModel
                )
            }
        }
    }
}
