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
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutFromFirebase
import com.example.data.BusinessRepository
import com.example.data.DemoDataStore
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainAppScaffold
import com.example.ui.theme.MaishaTheme
import com.example.viewmodel.BusinessViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaishaTheme {
                MaishaAppRoot()
            }
        }
    }
}

@Composable
fun MaishaAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isDemoMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    when {
        isDemoMode -> {
            key(DemoDataStore.DEMO_USER_ID) {
                val vm: BusinessViewModel = viewModel(
                    key = DemoDataStore.DEMO_USER_ID,
                    factory = viewModelFactory {
                        initializer {
                            BusinessViewModel(
                                repository = null,
                                userId = DemoDataStore.DEMO_USER_ID,
                                displayName = "MAISHA-ADMIN (Demo)",
                                email = "demo@maishatyre.bd",
                                isDemoMode = true
                            )
                        }
                    }
                )
                MainAppScaffold(
                    viewModel = vm,
                    onSignOutOrExit = { isDemoMode = false }
                )
            }
        }
        currentUser == null -> {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onEnterDemoMode = { isDemoMode = true }
            )
        }
        else -> {
            val user = currentUser!!
            val uid = user.uid
            key(uid) {
                val vm: BusinessViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            BusinessViewModel(
                                repository = BusinessRepository(db, Firebase.auth),
                                userId = uid,
                                displayName = user.displayName ?: "MAISHA-ADMIN",
                                email = user.email.orEmpty(),
                                isDemoMode = false
                            )
                        }
                    }
                )
                MainAppScaffold(
                    viewModel = vm,
                    onSignOutOrExit = {
                        signOutFromFirebase(credentialManager, scope) {
                            currentUser = null
                        }
                    }
                )
            }
        }
    }
}
