package com.example.lezzet_izi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lezzet_izi.ui.screens.AuthScreen
import com.example.lezzet_izi.ui.screens.MainScreen
import com.example.lezzet_izi.ui.theme.Lezzet_iziTheme
import com.example.lezzet_izi.viewmodel.AuthViewModel
import com.example.lezzet_izi.viewmodel.PlaceViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            Lezzet_iziTheme {
                val authViewModel: AuthViewModel = viewModel()
                val placeViewModel: PlaceViewModel = viewModel()
                val isLoggedIn by authViewModel.isLoggedIn.collectAsState()

                if (isLoggedIn) {
                    MainScreen(
                        placeViewModel = placeViewModel,
                        authViewModel = authViewModel
                    )
                } else {
                    AuthScreen(authViewModel = authViewModel)
                }
            }
        }
    }
}