package android.content;
public interface SharedPreferences {
    boolean contains(String key);
    long getLong(String key, long fallback);
    int getInt(String key, int fallback);
    boolean getBoolean(String key, boolean fallback);
    String getString(String key, String fallback);
}
