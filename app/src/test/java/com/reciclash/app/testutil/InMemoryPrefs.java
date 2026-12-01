package com.reciclash.app.testutil;

import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** SharedPreferences en memoria para pruebas unitarias (sin Android). */
public class InMemoryPrefs implements SharedPreferences {

    private final Map<String, Object> values = new HashMap<>();

    @Override public Map<String, ?> getAll() { return new HashMap<>(values); }
    @Nullable @Override public String getString(String key, @Nullable String def) {
        return values.containsKey(key) ? (String) values.get(key) : def;
    }
    @Nullable @Override @SuppressWarnings("unchecked")
    public Set<String> getStringSet(String key, @Nullable Set<String> def) {
        return values.containsKey(key) ? (Set<String>) values.get(key) : def;
    }
    @Override public int getInt(String key, int def) { return values.containsKey(key) ? (int) values.get(key) : def; }
    @Override public long getLong(String key, long def) { return values.containsKey(key) ? (long) values.get(key) : def; }
    @Override public float getFloat(String key, float def) { return values.containsKey(key) ? (float) values.get(key) : def; }
    @Override public boolean getBoolean(String key, boolean def) { return values.containsKey(key) ? (boolean) values.get(key) : def; }
    @Override public boolean contains(String key) { return values.containsKey(key); }
    @Override public Editor edit() { return new EditorImpl(); }
    @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) { }
    @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) { }

    private class EditorImpl implements Editor {
        private final Map<String, Object> pending = new HashMap<>();
        private boolean clear;

        @Override public Editor putString(String k, @Nullable String v) { pending.put(k, v); return this; }
        @Override public Editor putStringSet(String k, @Nullable Set<String> v) { pending.put(k, v); return this; }
        @Override public Editor putInt(String k, int v) { pending.put(k, v); return this; }
        @Override public Editor putLong(String k, long v) { pending.put(k, v); return this; }
        @Override public Editor putFloat(String k, float v) { pending.put(k, v); return this; }
        @Override public Editor putBoolean(String k, boolean v) { pending.put(k, v); return this; }
        @Override public Editor remove(String k) { pending.put(k, null); return this; }
        @Override public Editor clear() { clear = true; return this; }
        @Override public boolean commit() { apply(); return true; }
        @Override public void apply() {
            if (clear) values.clear();
            for (Map.Entry<String, Object> e : pending.entrySet()) {
                if (e.getValue() == null) values.remove(e.getKey()); else values.put(e.getKey(), e.getValue());
            }
        }
    }
}
