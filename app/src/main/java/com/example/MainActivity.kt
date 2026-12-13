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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.ProntiqRepository
import com.example.data.local.FocusTimerStore
import com.example.ui.MainAppScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.theme.ProntiqTheme
import com.example.ui.viewmodel.ProntiqViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ProntiqAppRoot()
        }
    }
}

@Composable
private fun ProntiqAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        ProntiqTheme(darkTheme = false, accentKey = "LAVENDER", fontScale = 1f) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val user = currentUser!!
        val uid = user.uid
        key(uid) {
            val vm: ProntiqViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        ProntiqViewModel(
                            uid = uid,
                            defaultDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Você",
                            repository = ProntiqRepository(context.applicationContext),
                            timerStore = FocusTimerStore(context.applicationContext)
                        )
                    }
                }
            )
            val state by vm.dataState.collectAsStateWithLifecycle()
            ProntiqTheme(
                darkTheme = state.profile.darkMode,
                accentKey = state.profile.accentKey,
                fontScale = state.profile.fontScale.toFloat()
            ) {
                MainAppScreen(
                    viewModel = vm,
                    userEmail = user.email,
                    onSignOut = {
                        signOutUser(context = context, scope = scope) {
                            currentUser = null
                        }
                    }
                )
            }
        }
    }
}
