package org.json;
import java.util.*;
public class JSONObject {
    private final Map<String,Object> fields = new HashMap<>();
    public JSONObject put(String key, Object value) { fields.put(key, value); return this; }
    public Object opt(String key) { return fields.get(key); }
    public JSONArray optJSONArray(String key) { Object value = fields.get(key); return value instanceof JSONArray ? (JSONArray)value : null; }
    public int optInt(String key) { Object value = fields.get(key); return value instanceof Number ? ((Number)value).intValue() : 0; }
}
