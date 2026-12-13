# 02: Set and change the daily reminder schedule

**What to build:** Set the earliest and latest times and the daily reminder count. still chooses varied times within the window and applies changes to upcoming reminders.

**Blocked by:** [01 · Receive a reminder on the Pixel](01-receive-a-reminder-on-the-pixel.md)

**Status:** ready-for-human

- [x] The default window is 9 a.m. to 9 p.m. in local time, with a daily reminder count of three. The user can change both ends of the window and the count.
- [x] Reminders are spread out at unpredictable times within the window. When fewer reminders can fit, the app prioritizes the window and reasonable spacing.
- [x] The on/off setting controls upcoming reminders and preserves settings. Saving edits or resuming applies the current settings to the remaining window and counts reminders already posted that day toward the current daily count.
- [x] Missed reminders are skipped. The app reuses the same notification slot.
- [ ] Verify on the Pixel that a new notification replaces the previous one.
- [x] Posted reminders retain the schedule settings in effect when they were posted.
- [x] Verify defaults, spacing, pause and resume, and same-day edits through the app’s normal settings flow with controlled time.
- [ ] Verify the switch with taps and drags on the Pixel. Check recovery after the phone was unavailable.

### Pixel 10 verification · 2026-12-13

- [x] Schedule preferences persisted after closing and reopening the app.

[First-version spec](../spec.md)

## Comments

Implementation complete. `ScheduleTest` passed with controlled time, including short windows, edits, missed alarms and recovery. `RemindersTest` verified replacement with a simulated notification service. Use the [Pixel 10 checks](../../../README.md#check-on-the-pixel) to verify the switch, replacement and recovery on Android.
