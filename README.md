# Car Quiet

A small Android app that stops your phone from playing music or podcasts by itself when it connects to your car.

When the car you picked connects over Bluetooth, or Android Auto starts soon after, Car Quiet pauses anything that plays for the next 20 seconds. After that, playback works normally.

> **Status: early.** Confirmed working by its owner on a Samsung Galaxy S24 with a 2024 Honda Accord. Other phones and cars are untested, so reports are welcome. It was written with AI (Claude).

## Privacy

- No internet permission, ads or analytics.
- No notification access.
- It keeps a short log on the phone, which leaves only if you copy it.

| Permission | Why |
| --- | --- |
| Bluetooth (Nearby devices) | To notice when your car connects |
| Foreground service, wake lock | To keep working for about two minutes after connecting |
| Ignore battery optimizations | So the phone doesn't put the app to sleep |

## Setup

Requires Android 8 or later.

1. Install the APK and open the app.
2. Complete the three steps: allow Bluetooth, pick your car, keep the app awake.
3. While parked, tap **Start test** and play something. It should pause within a second or two.

You can change the 20 seconds in the app. If it fails, tap **Copy log** and include the log in an issue. The log shows times and events, plus your phone model and your car's Bluetooth name.

## How it works

- `CarReceiver` is woken by Android when a Bluetooth device connects, and ignores all but your car.
- `Guard` checks several times a second whether audio is playing and sends a pause command. If audio continues, it briefly takes audio focus so the player stops.
- `GuardService` keeps the app alive for two minutes and watches for Android Auto.
- `GuardLogic` holds the timing rules, tested in `test/T.java`.

## Build

On Ubuntu 24.04:

```
sudo apt install default-jdk aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
bash build.sh
```

The first build creates your own signing key, `key.jks`. Keep it private and don't commit it. An APK signed with a different key can't update an existing install.

## License

MIT
