# Building the Android library

Use JDK 17, Gradle 8.9, Android SDK Platform 34 and Build Tools 34.0.0. Set `ANDROID_HOME` to your SDK and set `JAVA_HOME` to a full JDK. The first build needs Google Maven and Maven Central.

```sh
gradle testDebugUnitTest assembleRelease
```

Find the Android library under `build/outputs/aar/`. Release v1.0.0 uses the filename `backup-camera-1.0.0.aar`. The build runs without a vehicle or a copy of the factory APK.

## Verification

The six Robolectric tests cover a single successful switch, both pair positions and unsupported targets, an already-selected rear view, invalid or stale controls, the wrong window and timeout, and cancellation during a change in vehicle state. The tests use simulated controls and an API 34 runtime.

**Rear selection on launch.** During the parked Android 13 Eonon QCM6125 test, both **Backup cam** and **Waze + F-Cam** switched from front to rear once. The front-only mirror control disappeared. Closing F-Cam stopped the rear preview. Automatic reverse was outside this test.

**Split screen.** The owner confirmed Waze and the rear camera working side by side on the Eonon. An earlier launch test showed F-Cam full screen with Waze behind it. The library requests adjacent windows, and the launcher and firmware determine their placement. To verify both features on another unit, check that Waze stays visible and F-Cam selects the rear input without a second tap.

## Source map

| File | Responsibility |
| --- | --- |
| [CameraShortcut.java](src/CameraShortcut.java) | Launch F-Cam alone or in split screen with Waze and arm automatic rear selection |
| [ManualRear.java](src/ManualRear.java) | System app checks, short time window and one guarded switch |
| [ManualRearTest.java](tests/ManualRearTest.java) | Android unit tests |
| [AndroidManifest.xml](AndroidManifest.xml) | Package visibility for the two launch targets |

The host supplies the current reverse state. Do not guess that reverse is inactive when the signal is missing. See [integration and removal](INSTALL.md).
