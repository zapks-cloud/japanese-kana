package android.content;
import java.util.HashMap;
import java.util.Map;
public interface SharedPreferences {
    boolean contains(String k);
    String getString(String k, String def);
    int getInt(String k, int def);
    boolean getBoolean(String k, boolean def);
    long getLong(String k, long def);
    Map<String, ?> getAll();
    Editor edit();
    interface Editor {
        Editor putString(String k, String v);
        Editor putInt(String k, int v);
        Editor putBoolean(String k, boolean v);
        Editor putLong(String k, long v);
        Editor remove(String k);
        Editor clear();
        void apply();
    }
    class Mem implements SharedPreferences {
        public final Map<String, Object> m = new HashMap<String, Object>();
        public boolean contains(String k) { return m.containsKey(k); }
        public String getString(String k, String d) { Object o = m.get(k); return o == null ? d : (String) o; }
        public int getInt(String k, int d) { Object o = m.get(k); return o == null ? d : (Integer) o; }
        public boolean getBoolean(String k, boolean d) { Object o = m.get(k); return o == null ? d : (Boolean) o; }
        public long getLong(String k, long d) { Object o = m.get(k); return o == null ? d : (Long) o; }
        public Map<String, Object> getAll() { return new HashMap<String, Object>(m); }
        public Editor edit() {
            return new Editor() {
                public Editor putString(String k, String v) { m.put(k, v); return this; }
                public Editor putInt(String k, int v) { m.put(k, v); return this; }
                public Editor putBoolean(String k, boolean v) { m.put(k, v); return this; }
                public Editor putLong(String k, long v) { m.put(k, v); return this; }
                public Editor remove(String k) { m.remove(k); return this; }
                public Editor clear() { m.clear(); return this; }
                public void apply() { }
            };
        }
    }
}
