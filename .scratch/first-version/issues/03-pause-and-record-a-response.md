# 03: Open a reminder, pause, and record a response

**What to build:** Tap a reminder to see the prompt and have a moment to notice what you’re doing before you can choose to keep going or do something else.

**Blocked by:** [01 · Receive a reminder on the Pixel](01-receive-a-reminder-on-the-pixel.md)

**Status:** ready-for-agent

- [ ] Tapping the notification opens its prompt and records when it opened. The prompt appears with a short cue to notice what you’re doing.
- [ ] After about three seconds, **Keep doing this** and **Do something else** appear together with equal visual emphasis. Neither choice can be made during the pause.
- [ ] Either explicit choice clears the notification and records the choice and its time once, linked to the reminder. Leaving without answering creates no response.
- [ ] **Keep doing this** closes the prompt. **Do something else** records the change decision and can finish with the activity unspecified.
- [ ] Verify the delay, both choices, exiting without answering, and protection against duplicate responses through the reminder-open flow and local history.

[First-version spec](../spec.md)
