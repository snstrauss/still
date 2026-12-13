# 01: Receive a reminder on the Pixel

**What to build:** Open still on the Pixel, turn reminders on, and receive the built-in prompt as a scheduled Android notification, including while the phone is idle and offline.

**Blocked by:** None (can start immediately).

**Status:** ready-for-human

- [x] The native Android app starts with reminders off and includes the built-in prompt “Do I still want to be doing this?”
- [x] Turning reminders on requests an alarm. The app records when the notification was posted and which prompt it showed.
- [ ] Check sound and lock-screen presentation with the appropriate Android settings enabled.
- [x] The app requests a five-minute notification timeout.
- [ ] On the Pixel, an unattended notification clears after five minutes, including when there is no subsequent reminder.
- [ ] Verify scheduled delivery with the app closed on the Pixel 10, including while the device is locked and idle and while offline. Check sound, presentation, and expiration on the device.

### Pixel 10 verification · 2026-12-13

- [x] A reminder appeared while the phone was in use, with the notification icon visible.

[First-version spec](../spec.md)

## Comments

Implementation complete. `RemindersTest` passed for startup, scheduling, posted history and five-minute expiration using a simulated notification service. Background delivery, sound, lock-screen presentation and expiration await the [Pixel 10 checks](../../../README.md#check-on-the-pixel).
