package dev.still;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class Data {
    private Data() {}

    static JSONObject parse(String json) {
        try {
            return new JSONObject(json);
        } catch (JSONException e) {
            throw new IllegalStateException("Invalid local data", e);
        }
    }

    static JSONObject object(Object... fields) {
        return update(new JSONObject(), fields);
    }

    static JSONObject update(JSONObject item, Object... fields) {
        try {
            for (int i = 0; i < fields.length; i += 2) item.put((String) fields[i], fields[i + 1]);
            return item;
        } catch (JSONException e) {
            throw new IllegalArgumentException(e);
        }
    }

    static List<JSONObject> items(JSONObject data, String key) {
        JSONArray array = data.optJSONArray(key);
        List<JSONObject> result = new ArrayList<>();
        if (array != null)
            for (int i = 0; i < array.length(); i++) result.add(array.optJSONObject(i));
        return result;
    }
}
