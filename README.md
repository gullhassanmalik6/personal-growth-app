# Personal Growth

Android app for organizing daily tasks, setting goals, and tracking fitness, nutrition, and habits. Optional AI features help with coaching and food photo recognition.

## Features

- To-do lists with priorities, reminders, and completed tasks
- Goals and a weekly timetable
- Fitness hub with workouts, habits, mood, and step tracking
- Nutrition search and meal logging
- AI food photo recognition
- Water intake reminders
- AI coach for general wellness suggestions
- Daily quotes and background photos

AI suggestions are general wellness information, not medical advice.

## Requirements

- Android Studio with Android SDK
- JDK 11
- `minSdk` 24, `compileSdk` / `targetSdk` 36
- Gradle 8.9 (the wrapper is included)

## Setup

1. Clone the repository and open the `PersonalGrowth` project in Android Studio.
2. Copy `local.properties.example` to `local.properties`.
3. Set `sdk.dir` to your Android SDK path.
4. Add the API keys you want to use:

| Key | Used for |
| --- | --- |
| `OPENAI_API_KEY` | AI coach and food photo recognition (dev) |
| `EDAMAM_APP_ID` and `EDAMAM_APP_KEY` | Food and nutrition search (dev) |
| `AI_PROXY_BASE_URL` | Optional backend base URL that owns secrets |
| `PRIVACY_POLICY_URL` | In-app privacy policy link |

For production releases, set `AI_PROXY_BASE_URL` to your backend and leave client API keys blank.

The app still builds if a key is left blank. That feature shows an unavailable message until the key is set.

Do not commit `local.properties`. It is listed in `.gitignore`.

Release signing is optional. Copy `keystore.properties.example` to `keystore.properties` and point it at your keystore. Both the properties file and `*.jks` files are ignored by git.

## Build

From the project root:

```bash
./gradlew assembleDebug
```

On Windows:

```bat
gradlew.bat assembleDebug
```

Or use **Run** in Android Studio. A release build is `assembleRelease`. It is signed only when `keystore.properties` is present.

## Privacy policy

The GitHub Pages privacy policy lives in `docs/`.

## License

This project is licensed under the [MIT License](LICENSE).
