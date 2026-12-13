# still

A personal Android app for pausing to ask “Do I still want to be doing this?”

## Build and install

Use Bash, JDK 21 and the Android SDK. Set `ANDROID_HOME` to an SDK containing
`platforms;android-36`, `build-tools;36.0.0` and `platform-tools`.
Both commands work offline once those tools are installed.

```sh
./test
./build
"$ANDROID_HOME/platform-tools/adb" install -r out/still.apk
```

The first command runs the JVM scenarios with assertions enabled, a controlled
clock, a stand-in for Android alarms and notifications, and real local files.
The build generates a signed debug APK for Android 15 or later and verifies its
signature. Keep `out/debug.keystore` for updates on the same phone, or set
`STILL_DEBUG_KEY` to reuse one debug keystore across checkouts.

## Check on the Pixel

Open still and turn on Reminders. Allow notifications and grant **Alarms &
reminders** access when prompted. Android controls sound, banners and lock
screen visibility through the Reminders notification channel and device modes.

- With the phone unlocked, check the banner text and sound.
- Disconnect from the network, swipe still out of Recents, lock the phone
  and let it go idle. Check delivery, sound and lock screen presentation.
  Force stop in Android settings cancels alarms and is a separate case.
- Leave a notification untouched for five minutes and check that it disappears.
- Tap a reminder. Check that its prompt appears immediately, then both
  choices appear together after about three seconds. Try Back or Close
  before answering. Reopen it and check that either choice clears the
  notification.

These are device checks. Passing the local JVM tests and APK verification
does not establish delivery behavior under Android power management.
