# தமிழ் AI Voice Reminder | Tamil AI Voice Reminder

<div align="center">

🔔 **An intelligent reminder app that speaks to you in natural Tamil**

</div>

## ✨ Features

- 🗣️ **Tamil Text-to-Speech** - Reminders are spoken aloud in natural Tamil
- ⏰ **Flexible Scheduling** - Set reminders with custom offsets (5 min, 1 hour, 1 day before)
- 🔁 **Recurring Reminders** - Daily, weekly, or monthly repeat options
- 📱 **Lock Screen Alerts** - Full-screen alerts even when phone is locked
- 🔊 **Alarm-like Notifications** - Loud, attention-grabbing alerts
- 🌙 **Works Offline** - Uses Android's built-in TTS (ta-IN)
- 👤 **Personalized Messages** - Add your name for customized greetings
- 💯 **100% Free** - No ads, no paid APIs

## 📱 Screenshots

*Coming soon*

## 🛠️ Technical Stack

- **Language**: Kotlin
- **Database**: Room Database
- **Architecture**: MVVM with Repository Pattern
- **Alarm**: AlarmManager with exact alarms
- **TTS**: Android Text-to-Speech (Tamil - ta-IN)

## 📋 Requirements

- Android 7.0 (API 24) or higher
- Tamil TTS voice pack installed (Google's is recommended)
- Alarm permission (for exact timing)
- Notification permission (Android 13+)

## 🚀 Building the Project

### Prerequisites
1. Android Studio Hedgehog (2023.1.1) or newer
2. Java 17 JDK
3. Android SDK with API 34

### Build Steps

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd appreminder
   ```

2. **Open in Android Studio**
   - Open Android Studio
   - Select "Open an existing project"
   - Navigate to the project folder and select it
   - Android Studio will automatically download the Gradle wrapper

3. **Build the project**
   ```bash
   ./gradlew assembleDebug
   ```
   Or use Android Studio's "Build > Make Project"

4. **Run on device/emulator**
   - Connect your Android device or start an emulator
   - Click "Run" in Android Studio

## 📂 Project Structure

```
appreminder/
├── app/
│   ├── src/main/
│   │   ├── java/com/tamilreminder/app/
│   │   │   ├── data/           # Database (Room), entities, DAO
│   │   │   ├── receiver/       # Alarm & Boot receivers
│   │   │   ├── service/        # Foreground alarm service
│   │   │   ├── ui/             # Activities, Adapter, ViewModel
│   │   │   ├── util/           # TTS, Alarm scheduler, Text formatter
│   │   │   └── TamilReminderApp.kt
│   │   ├── res/
│   │   │   ├── drawable/       # Icons and backgrounds
│   │   │   ├── layout/         # Activity layouts
│   │   │   └── values/         # Colors, strings (Tamil), themes
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── gradle/
├── build.gradle.kts
└── settings.gradle.kts
```

## 🎯 Key Components

### Data Layer
- `Reminder.kt` - Entity with all reminder fields
- `ReminderDao.kt` - Database queries
- `ReminderDatabase.kt` - Room database with type converters
- `ReminderRepository.kt` - Single source of truth

### UI Layer
- `MainActivity.kt` - Main reminder list
- `AddReminderActivity.kt` - Create/edit reminders
- `ReminderAlertActivity.kt` - Full-screen alarm display
- `ReminderViewModel.kt` - Business logic

### Service Layer
- `ReminderAlarmService.kt` - Foreground service for alarm playback
- `AlarmReceiver.kt` - Receives alarm broadcasts
- `BootReceiver.kt` - Reschedules alarms after device reboot

### Utilities
- `TamilTTSHelper.kt` - Tamil Text-to-Speech wrapper
- `TamilTextFormatter.kt` - Converts reminders to natural Tamil sentences
- `AlarmScheduler.kt` - Schedules exact alarms

## 🌐 Tamil Voice Support

The app uses Android's built-in TTS engine for Tamil (locale: `ta-IN`). For best results:

1. Go to **Settings > Language & Input > Text-to-Speech**
2. Select **Google Text-to-Speech** as the preferred engine
3. Tap the **Settings** icon next to it
4. Download the **Tamil** voice pack

## 📝 Example Tamil Messages

When a reminder triggers, the app speaks in natural Tamil:

> "விஷால், இது உங்கள் நினைவூட்டல். இன்று காலை 9 மணிக்கு உங்கள் meeting உள்ளது. தயவுசெய்து தயாராக இருங்கள்."

Translation: "Vishal, this is your reminder. Today at 9 AM you have a meeting. Please be ready."

## 🔐 Permissions Used

| Permission | Purpose |
|------------|---------|
| `RECEIVE_BOOT_COMPLETED` | Reschedule alarms after device reboot |
| `WAKE_LOCK` | Keep CPU awake during alarm |
| `VIBRATE` | Vibrate during alarm |
| `FOREGROUND_SERVICE` | Run alarm service in foreground |
| `POST_NOTIFICATIONS` | Show notification alerts |
| `SCHEDULE_EXACT_ALARM` | Set precise alarm times |
| `USE_FULL_SCREEN_INTENT` | Show full-screen alert on lock screen |

## 📄 License

This project is free to use for personal and educational purposes.

---

<div align="center">
<b>Made with ❤️ for Tamil speakers</b>
</div>
