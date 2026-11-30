package com.example.androidnotifications

import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.example.androidnotifications.notifications.NotificationHelper
import com.example.androidnotifications.ui.theme.AndroidNotificationsTheme
import kotlinx.coroutines.delay

/**
 * The screen a full-screen intent opens: shown over the lock screen and turns the screen
 * on. Opened either by the system (ringing) or by the notification's Answer button.
 */
class IncomingCallActivity : ComponentActivity() {

    private var answered by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        enableEdgeToEdge()
        answered = intent.getBooleanExtra(EXTRA_ANSWERED, false)
        if (answered) stopRinging()
        setContent {
            AndroidNotificationsTheme {
                CallScreen(
                    caller = intent.getStringExtra(EXTRA_CALLER) ?: "Unknown",
                    answered = answered,
                    onAnswer = { answered = true; stopRinging() },
                    onHangUp = { stopRinging(); finish() },
                )
            }
        }
    }

    /** Answer tapped in the notification while this screen is already open. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Keep the latest intent so onCreate() reads EXTRA_ANSWERED = true if the
        // activity is recreated (e.g. on rotation) after the call was answered.
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_ANSWERED, false)) {
            answered = true
            stopRinging()
        }
    }

    /** Cancelling the notification also stops its ringtone. */
    private fun stopRinging() = NotificationManagerCompat.from(this).cancel(NotificationHelper.ID_CALL)

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            getSystemService(KeyguardManager::class.java).requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
    }

    companion object {
        const val EXTRA_CALLER = "caller"
        const val EXTRA_ANSWERED = "answered"
    }
}

@Composable
private fun CallScreen(caller: String, answered: Boolean, onAnswer: () -> Unit, onHangUp: () -> Unit) {
    var seconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(answered) {
        while (answered) {
            delay(1_000)
            seconds++
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A237E), Color(0xFF000000))))
            .padding(32.dp),
    ) {
        Column(
            Modifier.align(Alignment.TopCenter).padding(top = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(120.dp).background(Color(0xFF43A047), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(caller.take(1), color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
            Text(caller, color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                if (answered) "%02d:%02d".format(seconds / 60, seconds % 60) else "Incoming call…",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.titleMedium,
            )
        }

        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(48.dp),
        ) {
            CallButton(if (answered) "Hang up" else "Decline", Color(0xFFD32F2F), onHangUp)
            if (!answered) CallButton("Answer", Color(0xFF43A047), onAnswer)
        }
    }
}

@Composable
private fun CallButton(label: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        modifier = Modifier.size(width = 120.dp, height = 56.dp),
    ) { Text(label, fontWeight = FontWeight.SemiBold) }
}
