package org.json;
import java.util.*;
public class JSONArray {
    private final List<Object> items = new ArrayList<>();
    public JSONArray() {}
    public JSONArray(Collection<?> items) { this.items.addAll(items); }
    public JSONArray put(Object value) { items.add(value); return this; }
    public int length() { return items.size(); }
    public Object opt(int index) { return index >= 0 && index < items.size() ? items.get(index) : null; }
}
