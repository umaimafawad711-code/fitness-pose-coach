# Fitness Pose Coach

Android app that watches your form through the camera, counts your reps, corrects wrong moves with short
voice cues and stores your progress. Pose estimation runs fully on the device (MoveNet Lightning, TensorFlow Lite).
No account, no internet permission, no video stored or uploaded.

## Features
- 7 exercises: Squat, Push-up, Lunge, High knees, Arm raises, Plank (timed), Jumping jacks
- Live skeleton overlay: green = good form, red = joints to fix
- Rep counting with a state machine (hysteresis and debounce against jitter)
- Voice coach: start line, rep count, short form corrections only (can be switched off)
- Daily targets: reps and plank seconds, with progress bars and a celebration on the summary screen
- History: bar chart (reps per day), line chart (form score), workout list
- Light, dark or system theme

## Requirements
- Android Studio (current stable), JDK 11+, Android SDK 37
- Device with Android 7.0 (API 24) or newer and a camera. A physical device is strongly recommended.

## Setup
1. Clone the repository and open it in Android Studio.
2. Download MoveNet SinglePose Lightning (TFLite, float16) from Kaggle Models (`google/movenet`),
   rename it `movenet_lightning.tflite` and put it in `app/src/main/assets/`.
3. Sync Gradle, select the `app` configuration and run on a device.
4. Optional: add exercise images to `res/drawable` (`img_squat`, `img_pushup`, `img_lunge`, `img_high_knees`,
   `img_arm_raises`, `img_plank`, `img_jumping_jack`) and GIFs to `res/raw` (`gif_<same names>`).

## Phone placement
- Squat, arm raises, jumping jacks: prop the phone 2 to 2.5 m away, front view, whole body in frame.
- Lunge, high knees: side view, 2 m away, hip height.
- Push-up, plank: phone on the floor leaning on a wall, 1.5 to 2 m to your side, back camera.
  After Start there is a 15 second countdown to get into position.

## Build
- Debug: `./gradlew assembleDebug`
- Release: create a keystore, add `keystore.properties` (see below), then `./gradlew assembleRelease` or `bundleRelease`.

keystore.properties (never commit it):
    storeFile=C:/dev/keys/fitness-pose-coach.jks
    storePassword=...
    keyAlias=fitnessposecoach
    keyPassword=...

## Tests
- `./gradlew test` runs the JVM unit tests (angles, state machine, form rules, voice script, motivation, day range).
- `./gradlew connectedDebugAndroidTest` runs the instrumented tests (Room DAO, preferences, model loading, navigation).
  They use the app's real storage, so prefer an emulator.

## Architecture
MVVM, single activity with Navigation component, bottom navigation (Home, History, Settings).
- `pose/` TFLite inference and keypoints
- `camera/` CameraX pipeline and the workout screen
- `overlay/` skeleton drawing
- `analysis/` pure Kotlin logic: angles, rep state machine, form rules, coach script
- `voice/` text-to-speech coach
- `data/` Room database, repository, SharedPreferences
- `ui/` screens and the shared ViewModel

## Troubleshooting
- Build fails with "Unresolved reference room": KSP version must be 2.3.6 or higher with AGP 9; re-sync Gradle.
- "Duplicate resources": an image exists twice (for example `img_squat.png` and `img_squat.xml`). Keep one.
- App crashes on opening the camera with a model error: `movenet_lightning.tflite` is missing, misnamed or the wrong model.
- Skeleton is missing or jumps: improve light, keep the whole body in frame, stand 2 m or more from the phone.
- No voice: check the Voice coach switch in Settings, the phone volume, and that a text-to-speech engine with English voice data is installed.
- Reps not counting: check the phone placement for that exercise; watch the angle in the top bar and tell the exact exercise and value if it never crosses the threshold.
- Release build installs but crashes while debug works: R8 removed a class; add a keep rule in `app/src/main/keepRules/`.
- `INSTALL_FAILED_UPDATE_INCOMPATIBLE`: uninstall the app signed with a different key first.

## Documentation
Design documents and test reports: Google Drive link https://drive.google.com/drive/folders/1l4mdHKdAqG6mVkzOgVA3fs1uxDu5w065?usp=drive_link
