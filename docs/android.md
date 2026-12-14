# still on Android

![Android test renders of the schedule, reminder and dopamine menu](screens.png)

## Run on a Pixel

Install the APK, open **still**, check the hours and daily count, then turn on **Reminders**. Allow notifications. If **Allow precise timing** appears, tap it to open Android’s Alarms & reminders settings. Without this access, Android may defer alarms long enough for still to skip them. Use **Notification settings** for banner, sound, vibration and lock-screen preferences. Do Not Disturb and device settings still apply.

For a quick trial, pick a window starting now and ending in about ten minutes, with one reminder. Enable precise timing and close the app normally. Restore your preferred schedule after the trial. The test reminder counts toward today’s total.

## Build and test

Use a JDK (17 or 21), Android SDK platform 35 and build tools 35.0.0. Set ANDROID_HOME or set sdk.dir in local.properties. From the repository root run

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The initial build and Robolectric tests download dependencies. The installed app works offline and has no internet permission. Debug keys vary by build machine. Android requires the same signing key for in-place updates. Uninstalling to change keys erases local history and settings.

## How reminders work

- The daily target ranges from 1 to 24. Each window starts and ends within one local day. still draws a time inside each of several evenly distributed slots and stores the plan. Short windows may fit fewer reminders. Only the next slot is armed.
- A wakeup alarm can run while idle. With special access, an exact alarm is backed by an inexact one in case access is revoked. Both refer to the same slot. Only the current slot may post. The next scheduling operation replaces both pending intents.
- Delivery five or more minutes late, or outside the window, is skipped. A posted reminder has a separate five-minute notification timeout. Reboot and app updates restore future slots. Clock and timezone changes regenerate the plan. Android force-stop suspends the app until it is opened again.
- The system photo picker supplies an image. still stores a resized copy in private storage. SQLite records the text and image reference with each post, along with local scheduling context, response, suggestions and activity. Library edits leave past entries intact. Clearing app storage erases this data.

## Pixel 10 verification

These checks require hardware. Automated tests simulate Android and cannot establish delivery under the Pixel’s power policy.

1. Enable notifications and precise timing. Check a text prompt with the phone unlocked. Verify the banner, channel sound, and timeout after five minutes without a tap.
2. Pair a portrait photo with the prompt. Check compact and expanded views and confirm the tap opens the same image and text. Repeat with a landscape photo.
3. Close the app normally, go offline and lock the screen. Allow enough time for the device to idle. Check delivery, sound and privacy under the current lock-screen settings. Compare the posted time in History with the configured window.
4. Open a reminder and leave without answering. On later reminders try both responses, a suggested activity, and a one-off activity. Check History after relaunching. A change must survive leaving suggestions without an activity.
5. Turn the phone off through a scheduled window. After boot and unlock, verify there is no catch-up and the next window still works. Repeat after pausing, editing the count and resuming.
6. Normal spacing exceeds the notification timeout. The Android notification test exercises replacement by posting twice in immediate succession. For a hardware check, use the debugger to call StillApp.post twice with different test IDs and verify only the second notification remains.
