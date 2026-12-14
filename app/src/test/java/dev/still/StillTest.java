package dev.still;

import static org.junit.Assert.*;

import org.json.JSONObject;
import org.junit.Test;

import java.time.*;
import java.util.*;

public class StillTest implements Still.Device, Still.Store {
    long now = Instant.parse("2026-03-15T08:00:00Z").toEpochMilli();
    long alarm, expires;
    String visible;
    JSONObject settings;
    List<JSONObject> events = new ArrayList<>();
    ZoneId zone = ZoneOffset.UTC;
    Still app = new Still(this, this, new Random(31));

    public long now() {
        return now;
    }

    public ZoneId zone() {
        return zone;
    }

    public void schedule(long when) {
        alarm = when;
    }

    public boolean post(JSONObject event, long timeout) {
        visible = event.optString("id");
        expires = now + timeout;
        return true;
    }

    public void clear() {
        visible = null;
    }

    public JSONObject settings() {
        return settings;
    }

    public List<JSONObject> history(long since, int limit) {
        return events.stream().filter(e -> e.optLong("posted") >= since).limit(limit).toList();
    }

    public JSONObject find(String id) {
        return events.stream().filter(e -> e.optString("id").equals(id)).findFirst().orElse(null);
    }

    public void save(JSONObject config, JSONObject event) {
        settings = Data.parse(config.toString());
        if (event != null) {
            events.remove(find(event.optString("id")));
            events.add(Data.parse(event.toString()));
            events.sort(Comparator.comparingLong(e -> -e.optLong("posted")));
        }
    }

    void fire() {
        now = alarm;
        app.receive(alarm);
    }

    @Test
    public void startsOffWithOnePromptAndThreeSpacedRemindersOnOptIn() {
        assertFalse(app.enabled());
        assertEquals(540, app.start());
        assertEquals(1260, app.end());
        assertEquals(3, app.count());
        assertEquals(1, app.prompts().size());
        app.enable(true);
        long morning = now + 3600000;
        long last = 0;
        for (int i = 0; i < 3; i++) {
            assertTrue(alarm >= morning && alarm < morning + 12 * 3600000);
            assertTrue(alarm - last >= 60 * 60000);
            last = alarm;
            fire();
            assertEquals("Do I still want to be doing this?", find(visible).optString("text"));
        }
        assertTrue(alarm >= morning + 24 * 3600000);
    }

    @Test
    public void lateAlarmsAreSkippedAndLastSlotDoesNotCauseCatchUp() {
        app.enable(true);
        long first = alarm;
        now = first + 5 * 60000;
        app.receive(first);
        assertNull(visible);
        assertTrue(alarm > now);
        fire();
        long last = alarm;
        now = last + 5 * 60000;
        app.receive(last);
        assertEquals(1, events.size());
        assertTrue(alarm >= Instant.parse("2026-03-16T09:00:00Z").toEpochMilli());
    }

    @Test
    public void changingScheduleAndResumingRespectTodaysPosts() {
        app.enable(true);
        fire();
        long old = alarm;
        app.enable(false);
        assertNull(visible);
        assertEquals(0, alarm);
        app.receive(old);
        assertEquals(1, events.size());
        app.hours(600, 1380, 2);
        app.enable(true);
        assertTrue(alarm > now);
        fire();
        assertEquals(2, events.size());
        assertEquals(3, events.get(1).optInt("count"));
        assertEquals(2, events.get(0).optInt("count"));
        app.hours(600, 1380, 1);
        assertTrue(alarm >= Instant.parse("2026-03-16T10:00:00Z").toEpochMilli());
        assertThrows(IllegalArgumentException.class, () -> app.hours(1200, 600, 1));
    }

    @Test
    public void shuffleSurvivesRestartAndReplacingAPostInvalidatesTheOldTap() {
        app.enable(true);
        fire();
        String first = visible;
        assertEquals(now + 300000, expires);
        app.editPrompt(null, "What do I want?", "lake.jpg");
        app = new Still(this, this, new Random(9));
        app.restore();
        fire();
        assertNotEquals(first, visible);
        assertNull(app.open(first));
        assertEquals("lake.jpg", find(visible).optString("image"));
        fire();
        assertEquals("first", find(visible).optString("prompt"));
        now = expires;
        assertNull(app.open(visible));
    }

    @Test
    public void openingIsOptionalAndResponsesAreDelayedAndFinal() {
        app.enable(true);
        fire();
        String id = visible;
        app.open(id);
        assertTrue(find(id).has("opened"));
        assertFalse(find(id).has("response"));
        fire();
        id = visible;
        app.open(id);
        now += 2999;
        assertFalse(app.respond(id, true));
        assertFalse(app.respond(id, false));
        now++;
        assertTrue(app.respond(id, false));
        assertNull(visible);
        assertFalse(app.respond(id, true));
        assertEquals("keep", find(id).optString("response"));
        assertEquals(now, find(id).optLong("answered"));
    }

    private String change() {
        app.enable(true);
        fire();
        String id = visible;
        app.open(id);
        now += 3000;
        app.respond(id, true);
        return id;
    }

    @Test
    public void changingIsRecordedImmediatelyEvenWithoutAnActivity() {
        String id = change();
        JSONObject e = find(id);
        assertEquals("change", e.optString("response"));
        assertFalse(e.has("activity"));
        List<JSONObject> picks = Data.items(e, "suggestions");
        assertEquals(3, picks.size());
        assertEquals(3, picks.stream().map(p -> p.optString("text")).distinct().count());
        assertTrue(picks.stream().anyMatch(p -> p.optInt("course") == 0));
        assertTrue(picks.stream().anyMatch(p -> p.optInt("course") == 1));
        JSONObject pick = picks.get(0);
        app.choose(id, pick.optString("text"), -1);
        app.remove("menu", pick.optString("id"));
        assertEquals(pick.optString("text"), find(id).optString("activity"));
        assertEquals(3, find(id).optJSONArray("suggestions").length());
    }

    @Test
    public void smallAndEmptyMenusAllowOneOffOrSavedIdeas() {
        for (JSONObject item : app.menu()) app.remove("menu", item.optString("id"));
        String id = change();
        assertEquals(0, find(id).optJSONArray("suggestions").length());
        app.choose(id, "Call home", -1);
        assertEquals("Call home", find(id).optString("activity"));
        assertTrue(app.menu().isEmpty());
        app.choose(change(), "Sketch", 1);
        assertEquals(1, app.menu().size());
        assertEquals(1, find(change()).optJSONArray("suggestions").length());
    }

    @Test
    public void offlineRecoverySkipsElapsedSlotsAndStaleAlarmTokens() {
        app.enable(true);
        long stale = alarm;
        now = stale + 10 * 60000;
        app = new Still(this, this, new Random(44));
        app.restore();
        assertTrue(alarm > now);
        app.receive(stale);
        assertTrue(events.isEmpty());
        fire();
        assertEquals(1, events.size());
        assertFalse(find(visible).has("opened"));
    }

    @Test
    public void narrowWindowAndDaylightSavingStayInLocalHours() {
        zone = ZoneId.of("America/New_York");
        now = Instant.parse("2026-03-08T05:00:00Z").toEpochMilli();
        app.hours(540, 545, 24);
        app.enable(true);
        for (int i = 0; i < 3; i++) {
            ZonedDateTime alarmTime = Instant.ofEpochMilli(alarm).atZone(zone);
            assertEquals(8 + i, alarmTime.getDayOfMonth());
            assertEquals(9, alarmTime.getHour());
            assertTrue(alarmTime.getMinute() < 5);
            fire();
        }
    }

    @Test
    public void editsPreserveOldSnapshotsAndPreventDeletingLastPrompt() {
        app.enable(true);
        fire();
        String id = visible;
        app.editPrompt("first", "Still enjoying this?", "path.jpg");
        assertThrows(IllegalArgumentException.class, () -> app.remove("prompts", "first"));
        fire();
        assertEquals("Still enjoying this?", find(visible).optString("text"));
        assertEquals("Do I still want to be doing this?", find(id).optString("text"));
        assertEquals("", find(id).optString("image"));
    }
}
