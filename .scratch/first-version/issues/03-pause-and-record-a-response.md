# 03: Open a reminder, pause, and record a response

**What to build:** Tap a reminder to see the prompt and have a moment to notice what you’re doing before you can choose to keep going or do something else.

**Blocked by:** [01 · Receive a reminder on the Pixel](01-receive-a-reminder-on-the-pixel.md)

**Status:** resolved

- [x] Tapping the notification opens its prompt and records when it opened. The prompt appears with a short cue to notice what you’re doing.
- [x] After about three seconds, **Keep doing this** and **Do something else** appear together with equal visual emphasis. Neither choice can be made during the pause.
- [x] Either explicit choice clears the notification and records the choice and its time once, linked to the reminder. Leaving without answering creates no response.
- [x] **Keep doing this** closes the prompt. **Do something else** records the change decision and can finish with the activity unspecified.
- [x] Verify the delay, both choices, exiting without answering, and protection against duplicate responses through the reminder-open flow and local history.

### Pixel 10 verification · 2026-12-13

- [x] Tapping the notification opened the decision screen.
- [x] Both choices appeared together after a pause that gave the tester time to think.
- [x] **Keep doing this** closed the reminder.
- [x] Reminder history reflected the choices.

[First-version spec](../spec.md)

## Comments

`ResponseTest` passed for opening, the three-second pause, both responses, leaving unanswered and duplicate attempts. `HistoryTest` verified persisted outcomes. Code review confirmed that `ReminderActivity` reveals both buttons together with the same styling. See the [README walkthrough](../../../README.md#check-on-the-pixel) for the Android interaction.
