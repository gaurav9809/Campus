package com.example

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.AuthScreen
import com.example.ui.MainAppHost
import com.example.ui.theme.CampusCircleTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val firebaseReady = ensureFirebaseInitialized(this)
        setContent {
            CampusCircleTheme {
                AppContent(initialFirebaseReady = firebaseReady)
            }
        }
    }
}

private fun ensureFirebaseInitialized(context: Context): Boolean {
    return try {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            true
        } else {
            val app = FirebaseApp.initializeApp(context)
            app != null || FirebaseApp.getApps(context).isNotEmpty()
        }
    } catch (e: Exception) {
        Log.e("MainActivity", "Firebase initialization failed", e)
        false
    }
}

@Composable
private fun AppContent(initialFirebaseReady: Boolean) {
    val context = LocalContext.current
    var isFirebaseReady by remember { mutableStateOf(initialFirebaseReady) }

    if (!isFirebaseReady) {
        FirebaseUnavailableScreen(
            onRetry = { isFirebaseReady = ensureFirebaseInitialized(context) }
        )
        return
    }

    val firebaseAuth = remember {
        try {
            Firebase.auth
        } catch (e: Exception) {
            Log.e("MainActivity", "Firebase.auth unavailable", e)
            null
        }
    }

    if (firebaseAuth == null) {
        FirebaseUnavailableScreen(
            onRetry = { isFirebaseReady = ensureFirebaseInitialized(context) }
        )
        return
    }

    var currentUser by remember(firebaseAuth) { mutableStateOf(firebaseAuth.currentUser) }

    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = firebaseAuth.currentUser })
    } else {
        val uid = user.uid
        val displayName = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Friend"
        key(uid) {
            MainAppHost(
                currentUserId = uid,
                displayName = displayName,
            )
        }
    }
}

@Composable
private fun FirebaseUnavailableScreen(onRetry: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Could not connect to Firebase",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Make sure the latest APK was exported with Firebase config (google-services.json) and Google Play services is available on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(0.6f),
            ) {
                Text("Retry")
            }
        }
    }
}
