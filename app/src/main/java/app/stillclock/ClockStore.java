package app.stillclock;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ClockStore {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("still", Context.MODE_PRIVATE); }
    static JSONArray alarms(Context c) {
        try { return new JSONArray(prefs(c).getString("alarms", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }
    static JSONObject settings(Context c) {
        try { return new JSONObject(prefs(c).getString("settings", "{}")); }
        catch (Exception e) { return new JSONObject(); }
    }
    static synchronized void addEvent(Context c, String kind, String label) {
        try {
            JSONArray events = new JSONArray(prefs(c).getString("events", "[]"));
            events.put(new JSONObject().put("kind", kind).put("label", label).put("at", System.currentTimeMillis()));
            while(events.length()>100)events.remove(0);
            JSONArray history=new JSONArray(prefs(c).getString("alarmHistory","[]"));history.put(new JSONObject().put("kind",kind).put("label",label).put("at",System.currentTimeMillis()));while(history.length()>100)history.remove(0);
            prefs(c).edit().putString("events", events.toString()).putString("alarmHistory",history.toString()).commit();
        } catch (Exception ignored) { }
    }
    private ClockStore() { }
}
