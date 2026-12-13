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
import com.example.data.FirestoreDataSource
import com.example.data.LocalDataSource
import com.example.data.firebase.ProntiqRepository
import com.example.data.local.FocusTimerStore
import com.example.data.local.LocalProntiqStore
import com.example.ui.MainAppScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.theme.ProntiqTheme
import com.example.ui.viewmodel.ProntiqViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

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
    val localStore = remember(context) { LocalProntiqStore(context.applicationContext) }
    val useLocalMode by localStore.useLocalMode.collectAsStateWithLifecycle(initialValue = false)
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    when {
        currentUser != null -> {
            val user = currentUser!!
            val uid = user.uid
            key("cloud_$uid") {
                val vm: ProntiqViewModel = viewModel(
                    key = "cloud_$uid",
                    factory = viewModelFactory {
                        initializer {
                            ProntiqViewModel(
                                uid = uid,
                                defaultDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Você",
                                repository = FirestoreDataSource(ProntiqRepository(context.applicationContext)),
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

        useLocalMode -> {
            key("local_mode") {
                val vm: ProntiqViewModel = viewModel(
                    key = "local_mode",
                    factory = viewModelFactory {
                        initializer {
                            ProntiqViewModel(
                                uid = "local",
                                defaultDisplayName = "Você",
                                repository = LocalDataSource(localStore),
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
                        userEmail = "Modo local (salvo neste aparelho)",
                        onSignOut = {
                            scope.launch { localStore.setUseLocalMode(false) }
                        }
                    )
                }
            }
        }

        else -> {
            ProntiqTheme(darkTheme = false, accentKey = "LAVENDER", fontScale = 1f) {
                AuthScreen(
                    onAuthSuccess = {
                        scope.launch { localStore.setUseLocalMode(false) }
                        currentUser = Firebase.auth.currentUser
                    },
                    onContinueLocal = {
                        scope.launch { localStore.setUseLocalMode(true) }
                    }
                )
            }
        }
    }
}
