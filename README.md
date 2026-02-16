# Learnign (com.example.learnign)

## One-line summary

Learnign is an Android demo app that records and plays audio recordings using AndroidX Media3 (ExoPlayer + media3-session). It demonstrates a background media service architecture with a client-side controller, basic recording, Cloudinary integration, and Firebase usage.

## What this project does

- Records audio locally using `MediaRecorder` and stores recordings in the app's external files directory.
- Uploads/manages media assets with Cloudinary (initialized in `MyApplication`).
- Plays back audio through a background service (`AudioService`) using ExoPlayer and exposes a `MediaSession` so UI clients can connect with a `MediaController`.
- Intends to show a media-style foreground notification during playback (notification code is present but commented out in the current `AudioService.kt`).
- Uses modern Android components: ViewModels, LiveData/StateFlow, and the Media3 library (media3-exoplayer + media3-session).

## High-level architecture

- UI layer (Activities, Fragments, ViewModels)
  - Presents recordings, controls, and triggers playback or recording actions.
  - Example: `AudioFragmentViewModel` holds an `AudioController` instance to start/stop playback.

- Controller/Client layer (`AudioController` - Java class)
  - Runs in the UI process. Creates a `SessionToken` to the `AudioService` component and builds a `MediaController` asynchronously with `MediaController.Builder(...).buildAsync()`.
  - Exposes convenience methods: `connect(onConnected)`, `play(title, url)`, `pause()`, `stop()`, `seekTo(pos)`, `getCurrentPosition()`, `getDuration()`, `release()`.

- Service layer (`AudioService` - Kotlin `MediaSessionService`)
  - Owns the `ExoPlayer` instance and `MediaSession` bound to that player.
  - Implements `onGetSession(controllerInfo)` to return the session to connected clients.
  - Intended to build and show a media-style foreground notification when playback starts (this logic is present but commented out in the current source).

- Data layer
  - Local repository code for recordings and optional Firebase/Cloudinary integration for remote storage and metadata.

## Key files and where to find them

- `app/src/main/AndroidManifest.xml` — app manifest and service declaration
- `app/src/main/java/com/example/learnign/service/AudioService.kt` — MediaSessionService + ExoPlayer
- `app/src/main/java/com/example/learnign/audio/AudioController/AudioController.java` — client-side controller that connects to the service
- `app/src/main/java/com/example/learnign/audio/AudioRecorder/AudioRecorder.kt` — wrapper around `MediaRecorder`
- `app/src/main/java/com/example/learnign/viewmodel/AudioFragmentViewModel.kt` — ViewModel used by the audio UI
- `app/src/main/java/com/example/learnign/MyApplication.kt` — initializes Cloudinary
- `app/src/main/res/drawable/` — icons/art used by notifications and UI

## Important APIs and libraries used

- androidx.media3: media3-exoplayer, media3-session, media3-ui
  - ExoPlayer (androidx.media3.exoplayer.ExoPlayer) — the player implementation
  - MediaSession (androidx.media3.session.MediaSession) and MediaSessionService — service-side session hosting
  - MediaController (androidx.media3.session.MediaController) — client-side controller
  - SessionToken (androidx.media3.session.SessionToken) — token used to identify the service component
  - MediaItem, MediaMetadata — represent playable items and metadata (title, artwork)
- AndroidX lifecycle, ViewModel — for UI state
- Firebase (Auth, Firestore, Analytics) — configured via BOM in `app/build.gradle.kts`
- Cloudinary — `MediaManager.init(this)` in `MyApplication`

## Playback flow (detailed)

1. App UI constructs or retrieves an `AudioController` instance (in `AudioFragmentViewModel` it creates `exo = AudioController(context)` and calls `exo.connect(null)`).
2. `AudioController.connect()`:
   - Builds a `SessionToken` with a `ComponentName(context, AudioService.class)`.
   - Calls `new MediaController.Builder(context, sessionToken).buildAsync()`, stores a future, and registers a listener to get the `MediaController` when available.
3. When the controller is ready, UI can call methods such as `play(title, url)`.
4. `AudioController.play(title, url)` constructs `MediaMetadata` (title, artwork byte array) and a `MediaItem` with the URL, then calls `controller.setMediaItem(mediaItem)`, `controller.prepare()`, and `controller.play()`.
5. On the service side, `AudioService`'s `onGetSession()` returns the `MediaSession` that wraps the `ExoPlayer` instance so the `MediaController` controls player playback.
6. Ideally, when playback starts, `AudioService` should show a media-style notification and call `startForeground()` so the OS keeps the service alive during playback.

## Notification flow and why custom notification might not appear

- `AudioService.kt` contains code to create a `NotificationChannel`, build a `NotificationCompat` media-style notification, and call `startForeground(NOTIFICATION_ID, notification)` in response to playback state changes inside a `Player.Listener`.
- In the current repository, the notification code is commented out. If that code remains commented the service won't call `startForeground()` with your custom notification and you will either see no notification or a default system notification (if any other foreground work is active).

To get the custom notification to appear:
1. Implement / un-comment `createNotificationChannel()` and `buildNotification()` in `AudioService.kt`.
2. Add a `Player.Listener` to `player` in `onCreate()` that watches `onIsPlayingChanged(isPlaying)` or `onPlaybackStateChanged(state)` and calls `startForeground(NOTIFICATION_ID, buildNotification())` when playing, and `stopForeground(false)` when paused or stopped as appropriate.
3. Ensure a valid small icon via `setSmallIcon()` and use the correct notification channel ID.
4. On Android 13+ request `POST_NOTIFICATIONS` runtime permission before attempting to show notifications.
5. Ensure `android:foregroundServiceType="mediaPlayback"` is present in the manifest for the service (it is in this project).

## Common runtime error: "Failed to resolve SessionToken ... Manifest doesn't declare one of either MediaSessionService..."

This error occurs when the platform cannot find, in the pasted/merged manifest, a service declaration that matches a supported media service type for the provided component.

Checklist to resolve it:
- Confirm `AudioService` is declared in `app/src/main/AndroidManifest.xml` with the correct fully-qualified `android:name`:
  - In this project the manifest contains:
    ```xml
    <service
      android:name="com.example.learnign.service.AudioService"
      android:exported="true"
      android:foregroundServiceType="mediaPlayback">
      <intent-filter>
        <action android:name="androidx.media3.session.MediaSessionService"/>
      </intent-filter>
    </service>
    ```
- Ensure the action is exactly `androidx.media3.session.MediaSessionService` for Media3-based `MediaSessionService`.
- On Android 12+ (`targetSdkVersion >= 31`) you must declare `android:exported` on components that have intent-filters; ensure `android:exported="true"` or `false` as appropriate.
- Confirm that `applicationId` (in Gradle) and package names do not cause the actual runtime component name to differ — check the merged manifest in Android Studio if unsure.
- If you changed package names or moved the service class, update the manifest to reference the correct class name.
- Use `adb logcat` filtered by `MediaController`/`AudioController`/`AudioService` to get more info when the error happens.
- `adb shell dumpsys media_session` can help inspect registered sessions and services.

## Permissions required

- RECORD_AUDIO — for recording
- FOREGROUND_SERVICE and foreground service type `mediaPlayback` — for running the service in the foreground when playing
- POST_NOTIFICATIONS (Android 13+) — request at runtime before posting notifications
- FILE_PROVIDER usage if storing/sharing files (already declared in manifest)

## Build and run (quick)

Prerequisites:
- Android Studio (recommended) or use the Gradle wrapper in a terminal
- A device or emulator running API 26+ (notification channels) and preferably API 33 for POST_NOTIFICATIONS testing

From the project root (PowerShell):

```powershell
# build
.\gradlew assembleDebug
# install on connected device
.\gradlew installDebug
```
