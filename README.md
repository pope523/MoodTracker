# MoodTracker for Galaxy Watch 5

A Wear OS app that periodically prompts you to record how you're feeling via voice, then logs the transcribed entries to a Home Assistant backend for later analysis.

## Features

- **Voice-first mood logging** — tap the mic, speak freely, and submit
- **Periodic reminders** — configurable interval (15–120 min, default 30 min) via WorkManager
- **DND & quiet hours aware** — respects system Do Not Disturb mode and user-defined quiet hours (default 10 PM – 7 AM)
- **Offline-first** — entries are saved to a local Room database immediately; synced to Home Assistant when connectivity is available
- **Home Assistant webhook backend** — mood entries are POSTed as JSON to an HA webhook, logged to a JSONL file via pyscript for later analysis
- **Settings screen** — adjust prompt interval and quiet hours directly on the watch

## Architecture

```
┌─────────────────────┐       POST JSON        ┌─────────────────────┐
│   Galaxy Watch 5    │ ───────────────────────▶│   Home Assistant    │
│                     │                         │   (moneo)           │
│  Voice → Transcript │                         │                     │
│  Room DB (offline)  │                         │  Webhook automation │
│  WorkManager timer  │                         │  → pyscript service │
│  Settings (DataStore│                         │  → mood_log.jsonl   │
└─────────────────────┘                         └─────────────────────┘
```

## Data Model

Each mood entry is a JSON line in `/config/mood_tracker/mood_log.jsonl`:

```json
{"timestamp": "2026-05-23T01:00:00Z", "voice_transcript": "Feeling good after a productive meeting"}
```

## Watch App Structure

```
app/src/main/java/com/moodtracker/app/
├── MoodTrackerApp.kt              # Application — registers WorkManager periodic task
├── MainActivity.kt                # Entry point — navigation, notification permission
├── ui/
│   ├── screens/
│   │   ├── MoodEntryScreen.kt     # Voice input UI + ViewModel
│   │   └── SettingsScreen.kt      # Interval & quiet hours config + ViewModel
│   └── theme/Theme.kt             # Wear Material 3 theme
├── worker/
│   └── MoodReminderWorker.kt      # Periodic notification (DND/quiet-aware)
├── data/
│   ├── MoodRepository.kt          # Coordinates local DB + remote sync
│   ├── local/
│   │   ├── MoodEntry.kt           # Room entity
│   │   ├── MoodEntryDao.kt        # Room DAO
│   │   └── MoodDatabase.kt        # Room database singleton
│   └── remote/
│       └── MoodApiService.kt      # OkHttp POST to HA webhook
└── util/
    └── PreferencesManager.kt      # DataStore preferences (interval, quiet hours, webhook URL)
```

## Home Assistant Backend

### Components

| File | Purpose |
|------|---------|
| `/config/pyscript/mood_tracker.py` | Pyscript service that appends JSONL entries to the log file |
| `/config/mood_tracker/mood_log.jsonl` | Mood entry log (one JSON object per line) |
| Automation `mood_tracker_webhook_log` | Webhook trigger → calls pyscript service |

### Webhook URL

```
http://<HA_IP>:8123/api/webhook/mood_tracker_entry
```

### Test with curl

```bash
curl -X POST -H "Content-Type: application/json" \
  -d '{"timestamp":"2026-05-23T12:00:00Z","voice_transcript":"Feeling great"}' \
  http://192.168.1.225:8123/api/webhook/mood_tracker_entry
```

## Prerequisites

- **Watch**: Galaxy Watch 5 (or any Wear OS 3+ device)
- **Backend**: Home Assistant with [pyscript](https://github.com/custom-components/pyscript) integration
- **Build**: JDK 21, Android SDK 35, Gradle 8.9

## Building

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew assembleDebug
```

The APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## Installing on Watch

1. Enable Developer Options on the watch (Settings → About Watch → Software Information → tap Software version 7 times)
2. Enable ADB debugging and Wireless debugging (Settings → Developer Options)
3. Pair and connect:
   ```bash
   adb pair <watch-ip>:<pairing-port>    # enter the code shown on watch
   adb connect <watch-ip>:<connect-port>
   ```
4. Install:
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```
5. **Open the app once** to grant notification permission and register the periodic reminder

## Configuration

Default settings (changeable on the watch Settings screen):

| Setting | Default | Range |
|---------|---------|-------|
| Prompt interval | 30 min | 15–120 min |
| Quiet hours start | 10 PM | 0–23 |
| Quiet hours end | 7 AM | 0–23 |
| Webhook URL | `http://192.168.1.225:8123/api/webhook/mood_tracker_entry` | (in DataStore) |

## Tech Stack

- **Language**: Kotlin 2.0.21
- **UI**: Jetpack Compose for Wear OS (Material 3)
- **Navigation**: Wear Compose Navigation (SwipeDismissableNavHost)
- **Background**: WorkManager (periodic tasks)
- **Database**: Room (offline cache)
- **Preferences**: DataStore
- **HTTP**: OkHttp 4
- **Backend**: Home Assistant + pyscript

## Future Plans

- Emoji/mood category quick-select buttons (in addition to voice)
- 1–5 numeric mood rating slider
- On-watch history screen (last 24h entries)
- HA dashboard with mood timeline and transcript log
- Backend sentiment analysis / pattern detection on transcripts
- Grafana visualization

## License

MIT
