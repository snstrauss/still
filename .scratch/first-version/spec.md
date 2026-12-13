# still first version

Status: ready-for-human

## Problem Statement

I can get absorbed in an activity and only realize later that I would have preferred to spend that time differently. Regular notifications can fade into the background, and a familiar button can become something I tap without thinking. I want an occasional interruption that helps me notice what I’m doing and decide whether to continue. That decision can be about anything I’m doing, including an activity away from my phone.

## Solution

still is a small native Android app for my Pixel 10. I set a daily reminder window, a daily reminder count, and the prompts I want to see. still picks unpredictable times within the window and spaces the reminders out. A reminder works like an alarm for a particular moment and expires when it has served its purpose.

If I open the reminder, I see the prompt on its own for about three seconds before I can choose to keep doing what I’m doing or do something else. If I choose a change, still offers a few activities from my dopamine menu. It keeps my responses and enough local history to help me decide later whether to change the schedule or prompts.

## User Stories

1. As the person using still, I want the app on my Pixel, so that it can reach me whether I’m using my phone or doing something away from it.
2. As the person using still, I want a ready-to-use setup, so that I can try the app before writing prompts or designing a menu.
3. As the person using still, I want to switch reminders on when I’m ready, so that I decide when they start.
4. As the person using still, I want to set the earliest allowed reminder time, so that reminders arrive after the start of my chosen window.
5. As the person using still, I want to set the latest allowed reminder time, so that reminders stop when I want them to.
6. As the person using still, I want to set a daily reminder count, so that I can choose how often I’m interrupted.
7. As the person using still, I want reminders at unpredictable times, so that they can still catch my attention after repeated use.
8. As the person using still, I want the app to space reminders out for me, so that each feels like a separate event and I only have to set the hours and count.
9. As the person using still, I want a single on/off switch that keeps my settings, so that I can pause reminders whenever I want and resume easily.
10. As the person using still, I want edits to apply to upcoming reminders as soon as I save, so that I can change my plans during the day.
11. As the person using still, I want today’s posted reminders to count toward a new daily limit, so that adjusting the count halfway through the day doesn’t restart it.
12. As the person using still, I want to write my own short prompt, so that the reminder can ask something that gets my attention.
13. As the person using still, I want to pair a photo or image with a prompt, so that the reminder can catch my eye as well as ask a question.
14. As the person using still, I want to start with one text-only prompt and add prompts gradually, so that setting up variety is optional work I can do over time.
15. As the person using still, I want the app to shuffle my prompts and avoid consecutive repeats when possible, so that the content stays noticeable.
16. As the person using still, I want to read the prompt in a brief banner while using my phone, so that the reminder can help even when I leave it unopened.
17. As the person using still, I want a thumbnail in the compact notification and the full image below the text when expanded, so that I can recognize the image at a glance and see more when I choose.
18. As the person using still, I want a reminder to sound and appear when my phone is locked or idle and Android settings allow it, so that I can notice it while doing something away from the phone.
19. As the person using still, I want reminders to work offline, so that losing connectivity doesn’t interrupt my schedule.
20. As the person using still, I want missed reminders to be skipped, so that coming back to my phone never means catching up on interruptions from earlier moments.
21. As the person using still, I want a new reminder to replace the previous one, so that I only see the one that applies to the current moment.
22. As the person using still, I want an unopened reminder to disappear after five minutes, so that it clears on its own even when no other reminder arrives.
23. As the person using still, I want tapping the notification to open its prompt, so that I can make an explicit choice when I want to engage.
24. As the person using still, I want a brief pause before the choices appear, so that a reflexive tap can’t answer the question immediately.
25. As the person using still, I want both choices to appear together with equal emphasis, so that I can make either choice deliberately.
26. As the person using still, I want to be able to leave the prompt at any point, so that answering is my choice.
27. As the person using still, I want **Keep doing this** to close the reminder and record my choice, so that I can carry on with what I was doing.
28. As the person using still, I want **Do something else** to record my decision and show suggestions, so that I have a few next steps ready to consider.
29. As the person using still, I want a dopamine menu of activities I can add to and edit over time, so that suggestions reflect things I like doing.
30. As the person using still, I want to group activities into Snack, Main course, or Dessert, so that I can see the role each one plays and choose what fits this moment.
31. As the person using still, I want to put something like “Scroll for five minutes” in the course that makes sense to me, so that the course reflects how I intend to use it.
32. As the person using still, I want to see up to three suggestions drawn from different courses where possible, so that I can choose quickly from a few distinct options.
33. As the person using still, I want to choose a suggestion from my dopamine menu, so that I can decide on a specific activity and go do it.
34. As the person using still, I want to record an activity that wasn’t suggested, so that I can keep a record of what I chose in that moment.
35. As the person using still, I want to be able to save a new activity to my dopamine menu as I choose it, so that I can grow the collection as ideas occur to me.
36. As the person using still, I want to leave the next activity unspecified, so that I can decide to change what I’m doing without stopping to name it.
37. As the person using still, I want a local record of posted reminders and both explicit responses, so that I can later see how often I opened a reminder, answered it, and chose a change.
38. As the person using still, I want the history to preserve the schedule, prompt, and suggestions involved, so that I can later look for patterns and decide what to adjust.

## Implementation Decisions

### Setup and scheduling

- Build a native Android app for a single user, with the Pixel 10 as the first device. Schedule reminders on the device and keep settings, prompts, menu activities, and history locally. See the [native Android decision](../../docs/adr/0001-native-android.md).
- Start with reminders switched off, a daily reminder count of three, a window of 9 a.m. to 9 p.m., and one editable prompt reading “Do I still want to be doing this?”
- Use one daily reminder window in local time. The daily reminder count is a target. Generate varied times across the window and keep reasonable spacing between reminders. Spacing is the app’s responsibility and has no user-facing controls.
- When settings change or reminders resume, apply the current settings to future reminders in the remaining window. Count reminders already posted that day toward the current daily reminder count. If three have already posted and the count is lowered to two, the next reminders are on the following day. Skip missed moments and favor spacing and the allowed window if fewer reminders can fit.
- Reminders are scheduled to arrive while the screen is off or the phone is idle, including offline. Use Android notification settings for permission, sound, interruption, and lock-screen visibility. Confirm the scheduling mechanism and delivery behavior on the Pixel before relying on it.

### Prompt and response

- A prompt contains text and, optionally, an image the user chooses. Shuffle the available prompts and avoid showing the same prompt twice in a row if there is another available.
- Use a standard Android notification. Put the prompt text in the banner, show a thumbnail when the image fits the compact notification, and show the full image below the text in the expanded notification. Keep one current notification and expire it after five minutes if it has not already been cleared or replaced.
- A tap opens the prompt. Show the prompt alone for about three seconds, with a short cue to notice what the user is doing. Then reveal both choices together with equal emphasis. Back or close can exit without recording a response.
- Both explicit choices clear the notification. **Keep doing this** records the response and closes the prompt. **Do something else** records the response immediately and opens suggestions. The recorded choice stands even if the user leaves without specifying an activity.

### Dopamine menu and history

- Let the user build a collection of named activities over time and assign each a course. Begin with Snack, Main course, and Dessert. The user decides what belongs in each course.
- Show up to three distinct suggestions when the user chooses to change. Include a Snack and a Main course when available. Vary the remaining pick and include a Dessert occasionally. Offer fewer suggestions when the menu is small. The user can still enter an activity or leave it unspecified when the menu is empty.
- The user can choose a suggestion, record a one-off activity, optionally save that activity to the dopamine menu, or leave the activity unspecified. The response and the activity choice are separate pieces of history.
- Keep a local record of each notification posted and when it was opened, the prompt shown, and the schedule settings in effect. Associate an explicit response and its time with that reminder, along with suggestions offered and any activity the user chose. This supports comparisons by time of day, prompt, or schedule and preserves the distinction between an unanswered reminder and either explicit choice.

## Testing Decisions

- Use the app’s normal entry points as the primary automated test seam. Drive changes through the settings, reminder-open flow, and dopamine menu. Use a controlled clock and Android notification boundary where needed so a test can observe what would be scheduled, posted, or cleared without waiting through a real day. Check persisted history through the app’s data boundary.
- Exercise the scheduling, prompt selection, response, menu selection, and history together. Cover the default setup, pause and resume, same-day changes, reminders already posted, spread within the window, missed reminders, expiration and replacement, and rotation starting from one prompt. Assert observable behavior without tying tests to a particular schedule or shuffle algorithm.
- Exercise both responses and leaving without answering. Verify the delay before either choice is available, one recorded response per reminder, and the suggestions flow with a mixed, small, or empty menu. Verify that a one-off activity can be recorded without adding it to the menu, and that an unspecified activity still preserves the response.
- Verify on the Pixel 10 with the app closed, the screen locked and idle, and the phone offline. Check sound under the device’s active settings, the unlocked banner, the compact and expanded image, notification expiration and replacement, and recovery after the phone was unavailable. Use this check to establish actual delivery behavior under Android’s background and power controls.
- The repo is currently documentation-only. There are no existing app tests or test conventions to reuse.

## Out of Scope

- iOS, cross-device sync, a PWA, and hosted infrastructure.
- Full-screen notification takeovers, blocking apps, and detecting what the user is currently doing.
- Gesture-based responses, moving controls, or additional experiments to disrupt habitual taps.
- Detailed dopamine-menu design beyond the three courses, gradual editing, and the first suggestion rules.
- An analytics dashboard, automated changes to the schedule from history, and verifying whether the user carried out a chosen activity.

## Further Notes

- The three-second pause is the first design to try. Its success is whether it helps the user notice what they are doing and choose deliberately, including when the choice is to continue.
- Use the [glossary](../../GLOSSARY.md) for product terminology.

## Comments

Implementation complete on `first-version` at `f59c3e9`. All six JVM suites passed with `./test`. The signed debug APK passed `./build` and `zipalign -c 4 out/still.apk`.

Tickets 03 and 05 are resolved. Tickets 01, 02 and 04 await the [Pixel 10 checks](../../README.md#check-on-the-pixel) for delivery while closed, locked, idle and offline, sound and presentation, image framing, expiration, replacement, the reminders switch and recovery.

2026-12-13 — Ready for first use. The [Pixel 10 results](../../README.md#check-on-the-pixel) confirm the unlocked reminder flow. The pause gave the tester a moment to decide to keep going. UI and UX review is deferred, including [image cropping](../ui-ux/issues/01-crop-prompt-images.md).
