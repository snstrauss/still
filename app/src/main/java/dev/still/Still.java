package dev.still;

import static dev.still.Data.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.*;
import java.util.*;

/** All calls run serially on the app's main thread. Times are epoch milliseconds. */
final class Still {
    interface Device {
        long now();

        ZoneId zone();

        void schedule(long when); // zero cancels

        boolean post(JSONObject event, long timeout);

        void clear();
    }

    interface Store {
        JSONObject settings();

        List<JSONObject> history(long since, int limit);

        JSONObject find(String id);

        void save(JSONObject config, JSONObject event);
    }

    static final long MINUTE = 60_000L, EXPIRY = 5 * MINUTE, PAUSE = 3000;
    static final String[] COURSES = {"Snack", "Main course", "Dessert"};
    private final Store store;
    private final Device device;
    private final Random random;
    private final JSONObject config;

    Still(Store store, Device device, Random random) {
        this.store = store;
        this.device = device;
        this.random = random;
        JSONObject saved = store.settings();
        config =
                saved != null
                        ? saved
                        : object(
                                "start",
                                540,
                                "end",
                                1260,
                                "count",
                                3,
                                "prompts",
                                new JSONArray()
                                        .put(
                                                object(
                                                        "id",
                                                        "first",
                                                        "text",
                                                        "Do I still want to be doing this?")),
                                "menu",
                                new JSONArray()
                                        .put(activity("Stretch your shoulders", 0))
                                        .put(activity("Step outside for fresh air", 0))
                                        .put(activity("Take a walk", 1))
                                        .put(activity("Read a chapter", 1))
                                        .put(activity("Play a favorite song", 2)));
    }

    private JSONObject activity(String name, int course) {
        return object("id", UUID.randomUUID().toString(), "text", name, "course", course);
    }

    boolean enabled() {
        return config.optBoolean("enabled");
    }

    int start() {
        return config.optInt("start");
    }

    int end() {
        return config.optInt("end");
    }

    int count() {
        return config.optInt("count");
    }

    List<JSONObject> prompts() {
        return items(config, "prompts");
    }

    List<JSONObject> menu() {
        return items(config, "menu");
    }

    void enable(boolean on) {
        update(config, "enabled", on);
        if (!on) {
            device.clear();
            config.remove("current");
        }
        replan();
    }

    private long at(LocalDate day, int minutes) {
        return day.atStartOfDay()
                .plusMinutes(minutes)
                .atZone(device.zone())
                .toInstant()
                .toEpochMilli();
    }

    private LocalDate day(long time) {
        return Instant.ofEpochMilli(time).atZone(device.zone()).toLocalDate();
    }

    // Stratify the remaining window. Keeping jitter away from slot edges guarantees
    // a gap even when two neighboring draws land as close together as possible.
    void replan() {
        plan(false);
    }

    private void plan(boolean tomorrow) {
        JSONArray times = new JSONArray();
        if (enabled()) {
            long now = device.now();
            LocalDate today = day(now);
            long gap = Math.max(10 * MINUTE, (end() - start()) * MINUTE / (2 * count()));
            List<JSONObject> recent =
                    store.history(Math.min(at(today, 0), now - gap), Integer.MAX_VALUE);
            long earliest = now + 1000;
            int posted = 0;
            for (JSONObject e : recent) {
                long t = e.optLong("posted");
                if (t > now) {
                    if (day(t).equals(today)) posted++;
                    continue;
                }
                earliest = Math.max(earliest, t + gap);
                if (day(t).equals(today)) posted++;
            }
            for (int offset = tomorrow ? 1 : 0; times.length() == 0 && offset < 4; offset++) {
                LocalDate date = today.plusDays(offset);
                long from = Math.max(earliest, at(date, start()));
                long remaining = at(date, end()) - from;
                if (remaining < 1000) continue;
                int target = count() - (offset == 0 ? posted : 0);
                int slots = Math.min(target, Math.max(1, (int) (remaining / (20 * MINUTE))));
                if (slots <= 0) continue;
                long width = remaining / slots;
                for (int i = 0; i < slots; i++)
                    times.put(
                            from + i * width + (long) (width * (0.25 + random.nextDouble() * 0.5)));
            }
        }
        update(config, "times", times);
        arm();
    }

    private long next() {
        JSONArray times = config.optJSONArray("times");
        return times == null ? 0 : times.optLong(0);
    }

    private void arm() {
        store.save(config, null);
        device.schedule(next());
    }

    void receive(long scheduled) {
        if (!enabled() || scheduled == 0 || scheduled != next()) return;
        long now = device.now();
        if (now < scheduled) {
            arm();
            return;
        }
        JSONArray times = config.optJSONArray("times");
        times.remove(0);
        int minute =
                Instant.ofEpochMilli(now).atZone(device.zone()).toLocalTime().toSecondOfDay() / 60;
        if (now - scheduled < EXPIRY && minute >= start() && minute < end()) {
            JSONArray oldBag = config.optJSONArray("bag");
            JSONObject prompt = draw();
            String id = UUID.randomUUID().toString();
            JSONObject event =
                    object(
                            "id",
                            id,
                            "posted",
                            now,
                            "scheduled",
                            scheduled,
                            "zone",
                            device.zone().getId(),
                            "start",
                            start(),
                            "end",
                            end(),
                            "count",
                            count(),
                            "text",
                            prompt.optString("text"),
                            "prompt",
                            prompt.optString("id"),
                            "image",
                            prompt.optString("image"));
            if (device.post(event, EXPIRY)) {
                update(config, "current", id, "last", prompt.optString("id"));
                store.save(config, event);
            } else {
                update(config, "bag", oldBag);
            }
        }
        while (times.length() > 0 && next() <= now) times.remove(0);
        if (next() == 0) plan(day(scheduled).equals(day(now)));
        else arm();
    }

    void hours(int start, int end, int count) {
        if (start < 0 || end >= 1440 || start >= end || count < 1 || count > 24)
            throw new IllegalArgumentException("Choose a later end time and 1–24 reminders.");
        update(config, "start", start, "end", end, "count", count);
        replan();
    }

    // A reboot drops alarms. Reuse surviving slots, discarding any elapsed ones.
    void restore() {
        if (!enabled()) return;
        JSONArray times = config.optJSONArray("times");
        long first = next();
        while (next() != 0 && next() <= device.now()) times.remove(0);
        if (next() == 0) plan(day(first).equals(day(device.now())));
        else arm();
    }

    private JSONObject draw() {
        List<JSONObject> bag = items(config, "bag");
        if (bag.isEmpty()) {
            bag = prompts();
            Collections.shuffle(bag, random);
            if (bag.size() > 1 && bag.get(0).optString("id").equals(config.optString("last")))
                Collections.swap(bag, 0, 1);
        }
        JSONObject prompt = bag.remove(0);
        update(config, "bag", new JSONArray(bag));
        return prompt;
    }

    void editPrompt(String id, String text, String image) {
        edit("prompts", id, object("text", text.trim(), "image", image));
    }

    void editActivity(String id, String name, int course) {
        edit("menu", id, activity(name.trim(), course));
    }

    void remove(String key, String id) {
        edit(key, id, null);
    }

    private void edit(String key, String id, JSONObject entry) {
        applyEdit(key, id, entry);
        store.save(config, null);
    }

    private void applyEdit(String key, String id, JSONObject entry) {
        List<JSONObject> list = items(config, key);
        list.removeIf(item -> item.optString("id").equals(id));
        if (entry != null) {
            String name = entry.optString("text");
            if (name.isBlank()) throw new IllegalArgumentException("Enter some text first.");
            if (list.stream().anyMatch(i -> name.equalsIgnoreCase(i.optString("text"))))
                throw new IllegalArgumentException("That’s already on your list.");
            list.add(update(entry, "id", id == null ? UUID.randomUUID().toString() : id));
        }
        if (key.equals("prompts")) {
            if (list.isEmpty()) throw new IllegalArgumentException("Keep at least one prompt.");
            config.remove("bag");
        }
        update(config, key, new JSONArray(list));
    }

    JSONObject open(String id) {
        if (!config.optString("current").equals(id)) return null;
        JSONObject event = store.find(id);
        if (event == null || device.now() - event.optLong("posted") >= EXPIRY) return null;
        if (!event.has("opened")) {
            update(event, "opened", device.now());
            store.save(config, event);
        }
        return event;
    }

    boolean respond(String id, boolean change) {
        JSONObject e = store.find(id);
        if (e == null
                || !e.has("opened")
                || e.has("response")
                || device.now() - e.optLong("opened") < PAUSE) return false;
        update(e, "response", change ? "change" : "keep", "answered", device.now());
        if (change) update(e, "suggestions", suggest());
        if (id.equals(config.optString("current"))) {
            device.clear();
            config.remove("current");
        }
        store.save(config, e);
        return true;
    }

    private JSONArray suggest() {
        List<JSONObject> pool = menu();
        Collections.shuffle(pool, random);
        JSONArray picks = new JSONArray();
        for (int course : new int[] {0, 1}) {
            for (Iterator<JSONObject> it = pool.iterator(); it.hasNext(); ) {
                JSONObject item = it.next();
                if (item.optInt("course") == course) {
                    picks.put(item);
                    it.remove();
                    break;
                }
            }
        }
        // Give dessert a chance, but keep everyday activities in rotation too.
        if (random.nextInt(3) == 0)
            pool.sort(Comparator.comparingInt(i -> i.optInt("course") == 2 ? 0 : 1));
        for (JSONObject item : pool) {
            if (picks.length() == 3) break;
            picks.put(item);
        }
        return picks;
    }

    void choose(String id, String name, int saveCourse) {
        JSONObject e = store.find(id);
        if (e == null || !"change".equals(e.optString("response")) || e.has("activity")) return;
        if (name.trim().isEmpty()) throw new IllegalArgumentException("Enter an activity.");
        if (saveCourse >= 0) applyEdit("menu", null, activity(name.trim(), saveCourse));
        update(e, "activity", name.trim(), "chosen", device.now());
        store.save(config, e);
    }

    List<JSONObject> history(int limit) {
        return store.history(0, limit);
    }

    JSONObject event(String id) {
        return store.find(id);
    }
}
