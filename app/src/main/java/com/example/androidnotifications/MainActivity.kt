package com.example.androidnotifications

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.androidnotifications.notifications.NotificationChannels
import com.example.androidnotifications.notifications.NotificationHelper
import com.example.androidnotifications.ui.theme.AndroidNotificationsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationChannels.createAll(this)
        enableEdgeToEdge()
        setContent {
            AndroidNotificationsTheme {
                NotificationDemoScreen(NotificationHelper(this))
            }
        }
    }
}

/** One button on the demo screen. */
private data class Demo(
    val emoji: String,
    val title: String,
    val description: String,
    val color: Color,
    val trigger: () -> Unit,
)

private data class Section(val title: String, val demos: List<Demo>)

private fun sections(helper: NotificationHelper) = listOf(
    Section(
        "Sound & feel",
        listOf(
            Demo("🔔", "Simple", "Plain title and text, default sound", Color(0xFF5C6BC0), helper::showSimple),
            Demo("📳", "Buzzing", "Strong custom vibration pattern", Color(0xFFFF5722), helper::showBuzzing),
            Demo("🤫", "Silent", "No sound, no vibration", Color(0xFF78909C), helper::showSilent),
            Demo("🚨", "Urgent heads-up", "Alarm sound, pops over the screen", Color(0xFFD32F2F), helper::showUrgent),
        ),
    ),
    Section(
        "Rich content",
        listOf(
            Demo("🖼️", "Big picture", "Rich notification with an image", Color(0xFFE91E63), helper::showBigPicture),
            Demo("📄", "Big text", "Expands to show long text", Color(0xFF26A69A), helper::showBigText),
            Demo("📬", "Inbox", "Several lines, like an email list", Color(0xFF8D6E63), helper::showInbox),
            Demo("💬", "Chat + reply", "Messaging style with inline reply", Color(0xFF43A047), helper::showMessaging),
            Demo("🎨", "Custom layout", "Your own XML design (RemoteViews)", Color(0xFF7E57C2), helper::showCustomLayout),
        ),
    ),
    Section(
        "Interactive",
        listOf(
            Demo("👆", "Action buttons", "Mark done or snooze from the shade", Color(0xFF1E88E5), helper::showWithActions),
            Demo("⬇️", "Progress", "Simulated download with a progress bar", Color(0xFF00897B), helper::showProgress),
            Demo("⏳", "Countdown", "30s timer, buzzes when done", Color(0xFFFFA000), helper::showCountdown),
        ),
    ),
    Section(
        "Behaviour",
        listOf(
            Demo("🗂️", "Grouped", "Three messages bundled together", Color(0xFF6D4C41), helper::showGrouped),
            Demo("📌", "Ongoing", "Can't be swiped away", Color(0xFF546E7A), helper::showOngoing),
            Demo("⏰", "Delayed", "Arrives 5 seconds later", Color(0xFF3949AB)) { helper.showDelayed() },
        ),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationDemoScreen(helper: NotificationHelper) {
    val context = LocalContext.current

    fun isGranted() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(isGranted()) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (ok) pending?.invoke()
        pending = null
    }

    LaunchedEffect(Unit) {
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Run the demo, or ask for permission first and run it once granted.
    val fire: (Demo) -> Unit = { demo ->
        if (granted || isGranted()) {
            granted = true
            demo.trigger()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pending = demo.trigger
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text("Notification Playground") }) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!granted) {
                item { PermissionCard(onOpenSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(Uri.fromParts("package", context.packageName, null))
                    )
                }) }
            }
            sections(helper).forEach { section ->
                item {
                    Text(
                        section.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                    )
                }
                items(section.demos, key = { it.title }) { demo -> DemoButton(demo) { fire(demo) } }
            }
            item {
                OutlinedButton(
                    onClick = helper::cancelAll,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                ) { Text("Clear all notifications") }
            }
        }
    }
}

@Composable
private fun DemoButton(demo: Demo, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = demo.color, contentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(demo.emoji, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(demo.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                Text(demo.description, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun PermissionCard(onOpenSettings: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Column(Modifier.padding(16.dp)) {
            Text("Notifications are off", fontWeight = FontWeight.Bold)
            Text("Tap any button to allow them, or turn them on in Settings.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.padding(top = 8.dp)) {
                Text("Open settings")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DemoButtonPreview() {
    AndroidNotificationsTheme {
        DemoButton(Demo("📳", "Buzzing", "Strong custom vibration pattern", Color(0xFFFF5722)) {}) {}
    }
}
