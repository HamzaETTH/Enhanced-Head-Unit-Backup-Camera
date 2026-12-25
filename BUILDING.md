# Building the Android library

Use JDK 17, Gradle 8.9, Android SDK Platform 34 and Build Tools 34.0.0. Set `ANDROID_HOME` to your SDK and set `JAVA_HOME` to a full JDK. The first build needs Google Maven and Maven Central.

```sh
gradle testDebugUnitTest assembleRelease
```

Find the Android library under `build/outputs/aar/`. Release v1.0.0 uses the filename `backup-camera-1.0.0.aar`. The build runs without a vehicle or a copy of the factory APK.

## Verification

The six Robolectric tests cover a single successful switch, both pair positions and unsupported targets, an already-selected rear view, invalid or stale controls, the wrong window and timeout, and cancellation during a change in vehicle state. The tests use simulated controls and an API 34 runtime.

The original integration was exercised on an Android 13 Eonon QCM6125 while parked. Both Backup cam and Waze + F-Cam opened the front input and switched once to rear. The front-only mirror control disappeared. Waze remained behind the full-screen preview. Closing F-Cam stopped the rear preview. No automatic reverse event was simulated or tested.

## Source map

| File | Responsibility |
| --- | --- |
| [CameraShortcut.java](src/CameraShortcut.java) | Explicit manual launch and optional Waze pair |
| [ManualRear.java](src/ManualRear.java) | System app checks, short time window and one guarded switch |
| [ManualRearTest.java](tests/ManualRearTest.java) | Android unit tests |
| [AndroidManifest.xml](AndroidManifest.xml) | Package visibility for the two launch targets |

The host supplies the current reverse state. Do not guess that reverse is inactive when the signal is missing. See [integration and removal](INSTALL.md).
