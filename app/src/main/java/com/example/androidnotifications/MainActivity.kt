package com.example.androidnotifications

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.androidnotifications.notifications.BackgroundJobs
import com.example.androidnotifications.notifications.ChannelSettings
import com.example.androidnotifications.notifications.NotificationChannels
import com.example.androidnotifications.notifications.NotificationHelper
import com.example.androidnotifications.notifications.ReminderScheduler
import com.example.androidnotifications.notifications.SyncService
import java.util.Calendar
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

private fun sections(context: Context, helper: NotificationHelper) = listOf(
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
    Section(
        "Scheduling",
        listOf(
            Demo("⏱️", "Scheduled reminder", "Pick a time; fires even if the app is closed", Color(0xFF00838F)) {
                pickReminderTime(context)
            },
            Demo("🛠️", "Background job", "WorkManager job; notifies ~10s later, app open or not", Color(0xFF5D4037)) {
                BackgroundJobs.runOnce(context)
                Toast.makeText(context, "Job queued. Feel free to close the app.", Toast.LENGTH_SHORT).show()
            },
            Demo("🔁", "Every 15 minutes", "Periodic check-in until you tap Stop", Color(0xFF455A64)) {
                BackgroundJobs.startPeriodic(context)
                Toast.makeText(context, "Check-ins started. First one arrives shortly.", Toast.LENGTH_SHORT).show()
            },
        ),
    ),
    Section(
        "Services",
        listOf(
            Demo("☁️", "Foreground sync", "Service with pause/stop; keeps running if you close the app", Color(0xFF0277BD)) {
                if (!SyncService.start(context)) {
                    Toast.makeText(context, "\"Sync service\" channel is switched off", Toast.LENGTH_SHORT).show()
                }
            },
            Demo("📞", "Incoming call", "Full-screen call in 5s. Lock your phone to see it", Color(0xFF2E7D32)) {
                startIncomingCall(context, helper)
            },
        ),
    ),
)

/** Android 14+ lets users revoke full-screen intents; send them to the toggle if it's off. */
private fun startIncomingCall(context: Context, helper: NotificationHelper) {
    if (!helper.canUseFullScreenIntent() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        Toast.makeText(context, "Allow full-screen notifications, then try again", Toast.LENGTH_LONG).show()
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                .setData(Uri.fromParts("package", context.packageName, null))
        )
        return
    }
    helper.showIncomingCall()
    Toast.makeText(context, "Calling in 5 seconds. Lock the screen now!", Toast.LENGTH_SHORT).show()
}

/** Lets the user pick a time of day and schedules the reminder for its next occurrence. */
private fun pickReminderTime(context: Context) {
    val now = Calendar.getInstance()
    val suggested = (now.clone() as Calendar).apply { add(Calendar.MINUTE, 1) }
    TimePickerDialog(
        context,
        { _, hour, minute ->
            val at = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
            }
            val exact = ReminderScheduler(context).schedule(at.timeInMillis)
            val time = DateFormat.getTimeFormat(context).format(at.time)
            val message = if (exact) "Reminder set for $time"
            else "Reminder set for about $time (allow exact alarms in Settings for on-the-dot timing)"
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        },
        suggested.get(Calendar.HOUR_OF_DAY),
        suggested.get(Calendar.MINUTE),
        DateFormat.is24HourFormat(context),
    ).show()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationDemoScreen(helper: NotificationHelper) {
    val context = LocalContext.current

    fun isGranted() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(isGranted()) }
    val channelSettings = remember { ChannelSettings(context) }
    fun loadChannels() = NotificationChannels.ALL.map { info ->
        ChannelState(info, channelSettings.isEnabled(info.id), channelSettings.isBlockedBySystem(info.id))
    }
    var channels by remember { mutableStateOf(loadChannels()) }

    // The user may change permission or channel settings in system settings; re-read on return.
    LifecycleResumeEffect(Unit) {
        granted = isGranted()
        channels = loadChannels()
        onPauseOrDispose { }
    }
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
            item { SectionTitle("Channels") }
            item {
                ChannelsCard(
                    channels = channels,
                    onToggle = { id, on ->
                        channelSettings.setEnabled(id, on)
                        channels = loadChannels()
                    },
                    onOpenSystemSettings = { id -> context.startActivity(channelSettings.systemSettingsIntent(id)) },
                )
            }
            sections(context, helper).forEach { section ->
                item { SectionTitle(section.title) }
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

private data class ChannelState(
    val info: NotificationChannels.Info,
    val enabled: Boolean,
    val blockedBySystem: Boolean,
)

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
    )
}

/** One switch per channel. A channel blocked in system settings can only be re-enabled there. */
@Composable
private fun ChannelsCard(
    channels: List<ChannelState>,
    onToggle: (String, Boolean) -> Unit,
    onOpenSystemSettings: (String) -> Unit,
) {
    Card {
        Column(Modifier.padding(vertical = 4.dp)) {
            channels.forEachIndexed { index, channel ->
                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                ChannelRow(channel, onToggle, onOpenSystemSettings)
            }
        }
    }
}

@Composable
private fun ChannelRow(
    channel: ChannelState,
    onToggle: (String, Boolean) -> Unit,
    onOpenSystemSettings: (String) -> Unit,
) {
    val id = channel.info.id
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (channel.blockedBySystem) onOpenSystemSettings(id) else onToggle(id, !channel.enabled)
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(channel.info.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
            if (channel.blockedBySystem) {
                Text(
                    "Blocked in system settings. Tap to open them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Text(
                    channel.info.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = channel.enabled && !channel.blockedBySystem,
            onCheckedChange = { on -> onToggle(id, on) },
            enabled = !channel.blockedBySystem,
        )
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
