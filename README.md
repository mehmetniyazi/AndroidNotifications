# 🔔 Android Notification Playground

A hands-on Android app that shows **every major kind of notification** in one place. Each button on the screen fires a different notification, and the code behind it is small and commented, so the project doubles as a reference for building notifications with Jetpack Compose and `NotificationCompat`.

Built with **Kotlin**, **Jetpack Compose (Material 3)**, **AndroidX Core** and **WorkManager**. Runs on Android 7.0 (API 24) and up and targets the latest SDK.

---

## ✨ What's inside

### 🎛️ Channel switches
Every notification belongs to a channel. The **Channels** card at the top of the screen has an on/off switch for each one:

- Switching a channel off stops the app from posting to it, and a toast tells you why nothing showed up.
- If you block a channel in Android's system settings, its row says so. Tapping the row opens that channel's settings page.
- The screen re-reads permission and channel state whenever you come back to the app.

### 🔊 Sound & feel
| Demo | What it shows |
|---|---|
| 🔔 Simple | Plain title and text with the default sound |
| 📳 Buzzing | A custom vibration pattern and LED colour |
| 🤫 Silent | Lands quietly in the notification shade |
| 🚨 Urgent heads-up | Alarm sound; pops over whatever is on screen |

### 🖼️ Rich content
| Demo | What it shows |
|---|---|
| 🖼️ Big picture | `BigPictureStyle` with an image drawn in code |
| 📄 Big text | `BigTextStyle` that expands to show long text |
| 📬 Inbox | `InboxStyle`: several lines, like an email list |
| 💬 Chat + reply | `MessagingStyle` with an **inline reply** (`RemoteInput`) |
| 🎨 Custom layout | Your own XML layout via `RemoteViews` |

### 👆 Interactive
| Demo | What it shows |
|---|---|
| 👆 Action buttons | "Mark done" and "Snooze" buttons handled by a `BroadcastReceiver` |
| ⬇️ Progress | A simulated download with a live progress bar and a Cancel button |
| ⏳ Countdown | A chronometer counting down 30 seconds, then a buzz |

### 🗂️ Behaviour
| Demo | What it shows |
|---|---|
| 🗂️ Grouped | Three messages bundled under one summary |
| 📌 Ongoing | Can't be swiped away; only its Stop button removes it |
| ⏰ Delayed | Arrives 5 seconds after you tap |

### ⏱️ Scheduling
| Demo | What it shows |
|---|---|
| ⏱️ Scheduled reminder | Pick a time; **AlarmManager** fires it even if the app is closed, and it is set again after a reboot |
| 🛠️ Background job | A one-off **WorkManager** job that notifies about 10 seconds later, whether or not the app is open |
| 🔁 Every 15 minutes | A periodic WorkManager check-in, stopped from the notification itself |

### ☁️ Services
| Demo | What it shows |
|---|---|
| ☁️ Foreground sync | A **foreground service** with progress and Pause / Resume / Stop buttons that keeps running after you close the app |
| 📞 Incoming call | A **full-screen intent** with `CallStyle`: lock your phone, wait 5 seconds, and a ringing call screen appears over the lock screen |

---

## 🚀 Getting started

1. Clone the repo:
   ```bash
   git clone https://github.com/mehmetniyazi/AndroidNotifications.git
   ```
2. Open it in **Android Studio** and let Gradle sync.
3. Run the `app` configuration on a device or emulator.
4. Allow notifications when asked, then start tapping buttons.

From the command line:
```bash
./gradlew :app:installDebug
```

> 💡 A real phone is best. Vibration, LED colour and the lock-screen call are hard to see on an emulator.

---

## 🔐 Permissions

| Permission | Why |
|---|---|
| `POST_NOTIFICATIONS` | Needed to show any notification on Android 13+. The app asks on first launch. |
| `VIBRATE` | Custom vibration patterns |
| `SCHEDULE_EXACT_ALARM` | On-the-minute reminders. Without it, reminders may arrive a little late. |
| `RECEIVE_BOOT_COMPLETED` | Sets a pending reminder again after the phone restarts |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | The foreground sync service |
| `USE_FULL_SCREEN_INTENT` | The full-screen incoming call. On Android 14+ the app sends you to the setting if it's off. |

---

## 🗺️ Project structure

```
app/src/main/java/com/example/androidnotifications/
├── MainActivity.kt                  # Compose screen: channel switches + demo buttons
├── IncomingCallActivity.kt          # Full-screen call UI shown over the lock screen
└── notifications/
    ├── NotificationChannels.kt      # Creates every channel (sound, vibration, importance)
    ├── ChannelSettings.kt           # Per-channel switches + system block state
    ├── NotificationHelper.kt        # Builds and posts every notification
    ├── NotificationActionReceiver.kt# Handles reply, mark read, snooze, stop, decline
    ├── ReminderScheduler.kt         # AlarmManager scheduling
    ├── ReminderReceiver.kt          # Fires the reminder; reschedules after reboot
    ├── BackgroundJobs.kt            # WorkManager one-off and periodic jobs
    └── SyncService.kt               # Foreground service with pause/resume/stop
```

---

## 📚 Things worth knowing

- **Channels are fixed once created.** After a channel exists, only the user can change its sound, vibration or importance. That's why each "feel" has its own channel, and why the in-app switch is a gate on posting rather than a real system toggle.
- **Inline reply needs a mutable `PendingIntent`**, so the system can attach the typed text. Every other intent in the app is immutable.
- **Alarms don't survive a reboot.** The reminder time is saved and set again when `BOOT_COMPLETED` arrives.
- **WorkManager's shortest repeat is 15 minutes.** For anything more frequent, use a foreground service.
- **Full-screen intents open the activity directly only when the screen is off or locked.** While the phone is in use, they show as a heads-up notification instead.
