# 04: Create and rotate prompts

**What to build:** Edit the starting prompt and add more over time. still rotates through the user’s prompts and shows the same selected text and optional image in the notification and the opened reminder.

**Blocked by:** [03 · Open a reminder, pause, and record a response](03-pause-and-record-a-response.md)

**Status:** ready-for-human

- [x] The starting prompt is editable. One text-only prompt is enough to use the app, and additional prompts can be added individually.
- [x] A prompt can store a local image.
- [ ] Choose an image with the system photo picker on the Pixel and verify that the banner text is readable.
- [x] still shuffles available prompts and avoids consecutive repeats when another prompt is available.
- [x] The opened reminder and its local history refer to the prompt that was actually posted.
- [x] Verify the one-prompt and multiple-prompt flows from editing through delivery and opening.
- [ ] Check that the compact notification can show a thumbnail and the expanded notification shows the full image below the text on the Pixel.

### Pixel 10 verification · 2026-12-13

- [x] A new prompt was added.
- [ ] See the new prompt rotate into a notification and confirm it opens with the same text and image.

[First-version spec](../spec.md)

## Comments

Implementation complete. `PromptTest` passed for editing, rotation after edits and reopening the original text and image from local files. The [Pixel 10 checks](../../../README.md#check-on-the-pixel) cover photo selection and notification presentation.
