# 01: Receive a reminder on the Pixel

**What to build:** Open still on the Pixel, turn reminders on, and receive the built-in prompt as a scheduled Android notification, including while the phone is idle and offline.

**Blocked by:** None (can start immediately).

**Status:** ready-for-human

- [x] The native Android app starts with reminders off and includes the built-in prompt “Do I still want to be doing this?”
- [x] Turning reminders on requests an alarm. The app records when the notification was posted and which prompt it showed.
- [ ] With the appropriate Android notification settings enabled, the text appears in a brief banner while the phone is in use and the reminder can sound and appear on the lock screen.
- [x] The app requests a five-minute notification timeout.
- [ ] On the Pixel, an unattended notification clears after five minutes, including when there is no subsequent reminder.
- [ ] Verify scheduled delivery with the app closed on the Pixel 10, including while the device is locked and idle and while offline. Check sound, presentation, and expiration on the device.

[First-version spec](../spec.md)

## Comments

Implementation complete. `RemindersTest` passed for startup, scheduling, posted history and five-minute expiration using a simulated notification service. Actual delivery, presentation and expiration await the [Pixel 10 checks](../../../README.md#check-on-the-pixel).
