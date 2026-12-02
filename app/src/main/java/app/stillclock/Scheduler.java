package app.stillclock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;
import org.json.JSONArray;
import org.json.JSONObject;

public final class Scheduler {
    static int flags() { return PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE; }
    static AlarmManager manager(Context c) { return (AlarmManager)c.getSystemService(Context.ALARM_SERVICE); }
    static PendingIntent pending(Context c, int request, String kind, int id, String label) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction("app.stillclock.RING." + request);
        i.putExtra("kind", kind).putExtra("id", id).putExtra("label", label);
        return PendingIntent.getBroadcast(c, request, i, flags());
    }
    static int timerCode(String kind) { return "focus".equals(kind) ? 300002 : 300001; }
    static void cancel(Context c, int request) {
        PendingIntent pi = pending(c, request, "", 0, ""); manager(c).cancel(pi); pi.cancel();
    }
    static void setClock(Context c, int request, String kind, int id, String label, long when) {
        PendingIntent show = PendingIntent.getActivity(c, request, new Intent(c, MainActivity.class), flags());
        manager(c).setAlarmClock(new AlarmManager.AlarmClockInfo(when, show), pending(c, request, kind, id, label));
    }
    static synchronized String saveAlarms(Context c, String json) {
        try {
            JSONArray list = new JSONArray(json);
            if (list.length() > 100) return "Please keep fewer than 100 alarms.";
            for (int i = 0; i < list.length(); i++) {
                JSONObject a = list.getJSONObject(i);
                if (a.getInt("id") < 1 || a.getInt("id") > 90000) return "Invalid alarm identifier.";
                AlarmPolicy.next(a.getInt("hour"), a.getInt("minute"), a.optInt("days"), System.currentTimeMillis(), a.optLong("skipUntil"));
            }
            JSONArray old = ClockStore.alarms(c);
            for(int n=0;n<old.length();n++){int id=old.getJSONObject(n).getInt("id");boolean enabled=false,found=false;for(int k=0;k<list.length();k++)if(list.getJSONObject(k).optInt("id")==id){found=true;enabled=list.getJSONObject(k).optBoolean("enabled");}if(!found||(old.getJSONObject(n).optBoolean("enabled")&&!enabled))RingState.cancelDeferred(c,id);}
            for (int i = 0; i < old.length(); i++) { int id=old.getJSONObject(i).getInt("id"); cancel(c, 1000+id); cancel(c, 200000+id); }
            String error = "";
            for (int i = 0; i < list.length(); i++) {
                JSONObject a=list.getJSONObject(i);
                if (a.optBoolean("enabled")) {
                    try { scheduleOne(c, a); }
                    catch (Exception e) { a.put("enabled", false); error="Alarm could not be scheduled. Allow alarms in Android settings: "+e.getMessage(); }
                }
            }
            if (!ClockStore.prefs(c).edit().putString("alarms", list.toString()).commit()) return "Unable to save alarms.";
            return error;
        } catch (Exception e) { return "Unable to save alarm: "+e.getMessage(); }
    }
    static void scheduleOne(Context c, JSONObject a) throws Exception {
        long when=AlarmPolicy.next(a.getInt("hour"), a.getInt("minute"), a.optInt("days"), System.currentTimeMillis(), a.optLong("skipUntil"));
        setClock(c, 1000+a.getInt("id"), "alarm", a.getInt("id"), a.optString("label","Alarm"), when);
    }
    static synchronized void afterAlarm(Context c, int id) {
        JSONArray list=ClockStore.alarms(c);
        try {
            for(int i=0;i<list.length();i++) {
                JSONObject a=list.getJSONObject(i);
                if(a.getInt("id")==id) {
                    if(a.optInt("days")==0) a.put("enabled", false); else scheduleOne(c,a);
                }
            }
            ClockStore.prefs(c).edit().putString("alarms",list.toString()).commit();
        } catch(Exception ignored) { }
    }
    static String countdown(Context c, String kind, long deadline, String label) {
        if(!"timer".equals(kind) && !"focus".equals(kind)) return "Unknown timer.";
        int code=timerCode(kind);
        cancel(c,code);
        if(deadline<=0) { ClockStore.prefs(c).edit().remove(kind+"Deadline").remove(kind+"Label").commit(); return ""; }
        try {
            long delay=Math.max(100,deadline-System.currentTimeMillis());
            manager(c).setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime()+delay,
                pending(c,code,kind,0,label));
            ClockStore.prefs(c).edit().putLong(kind+"Deadline",deadline).putString(kind+"Label",label).commit();
            return "";
        } catch(Exception e) { return "Could not schedule timer: "+e.getMessage(); }
    }
    static void restore(Context c, boolean boot) {
        RingState.restore(c);
        JSONArray alarms=ClockStore.alarms(c);
        for(int i=0;i<alarms.length();i++) {
            try { JSONObject a=alarms.getJSONObject(i); if(a.optBoolean("enabled")) scheduleOne(c,a); } catch(Exception ignored) { }
        }
        if(boot) for(String kind:new String[]{"focus","timer"}) {
            long deadline=ClockStore.prefs(c).getLong(kind+"Deadline",0);
            if(deadline>System.currentTimeMillis()) countdown(c,kind,deadline,ClockStore.prefs(c).getString(kind+"Label","Timer finished"));
            else if(deadline>0) { ClockStore.addEvent(c,kind,"Finished while phone was off"); ClockStore.prefs(c).edit().remove(kind+"Deadline").commit(); }
        }
    }
    private Scheduler() { }
}
