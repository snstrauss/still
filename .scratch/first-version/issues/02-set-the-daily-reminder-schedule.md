# 02: Set and change the daily reminder schedule

**What to build:** Set the earliest and latest times and the daily reminder count. still chooses varied times within the window and applies changes to upcoming reminders.

**Blocked by:** [01 · Receive a reminder on the Pixel](01-receive-a-reminder-on-the-pixel.md)

**Status:** ready-for-agent

- [ ] The default window is 9 a.m. to 9 p.m. in local time, with a daily reminder count of three. The user can change both ends of the window and the count.
- [ ] Reminders are spread out at unpredictable times within the window. When fewer reminders can fit, the app prioritizes the window and reasonable spacing.
- [ ] The on/off switch controls upcoming reminders and preserves settings. Saving edits or resuming applies the current settings to the remaining window and counts reminders already posted that day toward the current daily count.
- [ ] Missed reminders are skipped. A new notification replaces the previous one.
- [ ] Posted reminders retain the schedule settings in effect when they were posted.
- [ ] Verify defaults, spacing, pause and resume, and same-day edits through the app’s normal settings flow with controlled time. Check recovery on the Pixel after the phone was unavailable.

[First-version spec](../spec.md)
