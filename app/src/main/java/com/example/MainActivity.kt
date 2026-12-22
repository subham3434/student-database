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
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CampusRepository
import com.example.data.LocalPreferences
import com.example.data.PreferencesManager
import com.example.ui.CampusSmsApp
import com.example.ui.CampusViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.CampusSmsTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefsManager = remember(context) { PreferencesManager(context.applicationContext) }
            val localPrefs by prefsManager.preferences.collectAsStateWithLifecycle(initialValue = LocalPreferences())

            CampusSmsTheme(darkTheme = localPrefs.darkMode) {
                AppContent(
                    prefsManager = prefsManager,
                    localPrefs = localPrefs
                )
            }
        }
    }
}

@Composable
private fun AppContent(
    prefsManager: PreferencesManager,
    localPrefs: LocalPreferences
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val email = user.email.orEmpty()
        val displayName = user.displayName.orEmpty()
        key(uid) {
            val vm: CampusViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        CampusViewModel(
                            repository = CampusRepository(db),
                            currentUserId = uid,
                            userEmail = email,
                            userDisplayName = displayName
                        )
                    }
                }
            )
            CampusSmsApp(
                viewModel = vm,
                prefsManager = prefsManager,
                localPrefs = localPrefs
            )
        }
    }
}
