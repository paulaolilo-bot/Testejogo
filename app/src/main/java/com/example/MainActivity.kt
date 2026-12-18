package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreProgressionStore
import com.example.data.GameRepository
import com.example.data.LocalProgressionStore
import com.example.ui.AuthScreen
import com.example.ui.GameScreen
import com.example.ui.theme.ShadowRiftTheme
import com.example.viewmodel.ProgressionViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShadowRiftTheme {
                ShadowRiftApp()
            }
        }
    }
}

@Composable
private fun ShadowRiftApp() {
    val progressionViewModel: ProgressionViewModel = viewModel(
        key = "local_guest",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                ProgressionViewModel(
                    store = LocalProgressionStore(app),
                    initialDisplayName = "Caçador Local"
                )
            }
        }
    )
    GameScreen(
        viewModel = progressionViewModel,
        userEmail = null,
        isGuestMode = true
    )
}
