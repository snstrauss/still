# 05: Choose an activity from the dopamine menu

**What to build:** Build a personal dopamine menu over time and get a short set of options after choosing **Do something else**. Pick a suggestion, record your own activity, or leave the choice unspecified.

**Blocked by:** [03 · Open a reminder, pause, and record a response](03-pause-and-record-a-response.md)

**Status:** resolved

- [x] The user can add and edit activities and assign each to Snack, Main course, or Dessert.
- [x] **Do something else** records the response immediately and presents up to three distinct suggestions. Include a Snack and a Main course when available, vary the remaining pick, and include a Dessert occasionally.
- [x] The user can choose a suggestion, record a one-off activity, optionally save that activity to the menu, or finish with the activity unspecified. Entering a one-off activity and leaving it unspecified work with an empty menu.
- [x] Store the suggestions offered and any activity chosen with the reminder. The response is retained if the user leaves without choosing an activity.
- [x] Verify the flow through **Do something else** with a mixed, small, and empty menu. Check that one-off activities reach history and are added to the menu only when the user chooses to save them.

### Pixel 10 verification · 2026-12-13

- [x] **Do something else** showed suggestions.
- [x] The dopamine menu persisted after closing and reopening the app.

[First-version spec](../spec.md)

## Comments

`MenuTest` passed for editing, mixed, small and empty menus, choosing suggestions and saving one-off activities only on request. `HistoryTest` confirmed that earlier suggestions and the chosen activity survive edits. See [Choose an activity](../../../README.md#choose-an-activity).
