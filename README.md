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

## Set a daily schedule

Use **Edit schedule** to choose a same-day window and daily count. The default
is three reminders between 9 a.m. and 9 p.m. local time. Reminders start off.
Turning them off keeps the schedule. Turning them back on or saving a change
uses the remaining window and counts reminders already posted today.

Still leaves at least 15 minutes between reminders. A short window may fit
fewer than requested. An alarm can arrive up to one minute late within the
window. Later alarms are skipped.

## Choose an activity

Open **Dopamine menu** and tap **Add activity**. Choose Snack, Main course,
or Dessert. Tap a saved activity to change its name or course.

**Do something else** records your response immediately. Pick a suggestion,
choose **Enter my own activity**, or leave the activity unspecified. The last
two options also work with an empty menu. To keep a new activity for future
suggestions, check **Save to dopamine menu** and pick a course.

## Edit prompts

Tap **Edit prompts** and select a prompt or **Add prompt**. Keep the text
short for the banner. **Choose image** uses the system photo picker. Saving
keeps a private copy up to 960 pixels on the longest side for offline use.
Changing a photo leaves earlier reminders and their images in local history.

## Read reminder history

Open **Reminder history** to see the newest posts first. A row distinguishes
unopened reminders from those opened without answering and from each explicit
response. Tap a row to see the original prompt, photo if present, schedule,
event times, suggestions and chosen activity. Times use the current time zone.
Reading a past reminder leaves its open and response records unchanged.

## Check on the Pixel

### Verified on Pixel 10 · 2026-12-13

- [x] A reminder appeared while the phone was in use, with the notification icon visible.
- [x] Schedule preferences persisted after closing and reopening the app.
- [x] Tapping the notification opened the decision screen.
- [x] Both choices appeared together after a pause that gave the tester time to think.
- [x] **Keep doing this** closed the reminder.
- [x] Reminder history reflected the choices.
- [x] A new prompt was added.
- [x] **Do something else** showed suggestions.
- [x] The dopamine menu persisted after closing and reopening the app.

### Still to verify

- [ ] Sound and lock-screen delivery with the app closed, idle and offline.
- [ ] Five-minute expiration and replacement by a newer reminder.
- [ ] Switch taps and drags, pause and resume, and same-day count changes.
- [ ] Recovery after a phone reboot without replaying missed reminders.
- [ ] New prompt rotation, photo selection, compact and expanded images, and the matching opened prompt.

### How to repeat the checks

Open still and turn on Reminders. Allow notifications and grant **Alarms &
reminders** access when prompted. Android controls sound, banners and lock
screen visibility through the Reminders notification channel and device modes.

- Drag the switch off by its thumb. Reopen still and check it stays off,
  keeps the schedule and delivers nothing in the next window. Drag it on
  again and check that it stays on after reopening. Repeat with taps.
- For a short delivery check, set a window starting a minute from now and
  ending a few minutes later. Set the count above today's posts by one.
- To check recovery, set a 34-minute window starting two minutes from now
  and choose three more reminders than have posted today. Power off before
  the window starts. Restart and unlock ten minutes into the window.
  Check that the missed reminder stays skipped and the next one arrives
  without opening still.
- Edit the starting text and check the unlocked banner and sound. Add a
  second prompt with a portrait photo. Check that the prompts alternate,
  that the compact notification shows a thumbnail when space allows, and
  that expanding it shows the whole photo below the text. Edit the prompt
  again before tapping the notification and check that the original text
  and image still open together.
- Disconnect from the network, swipe still out of Recents, lock the phone
  and let it go idle. Check delivery, sound and lock screen presentation.
  Force stop in Android settings cancels alarms and is a separate case.
- Leave a notification untouched for five minutes and check that it disappears.
- A normal five-minute notification expires before the next reminder can
  arrive (at least 15 minutes apart). To check replacement, temporarily
  change `Delivery.EXPIRY` to 30 minutes in a local test build. Install it
  with the same signing key. Use two distinct prompts and an 18-minute
  window starting a minute from now. Set the count to two above today's
  posts. Leave the first notification untouched. When the second arrives,
  verify that just one remains and tapping it opens the second prompt.
  Restore the five-minute timeout, rebuild and reinstall after the check.
- Tap a reminder. Check that its prompt appears immediately, then both
  choices appear together after about three seconds. Try Back or Close
  before answering. Reopen it and check that either choice clears the
  notification.
- Open **Reminder history** after ignoring one reminder, leaving another
  unanswered and trying both responses. Check that all four outcomes are
  distinct. Tap an entry after editing prompts, schedule or menu items and
  verify that it still shows the original details.

These are device checks. Passing the local JVM tests and APK verification
does not establish delivery behavior under Android power management.
