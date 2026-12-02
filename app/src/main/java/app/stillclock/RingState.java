package app.stillclock;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;

/** Durable FIFO: concurrent alarms never replace the alarm currently on screen. */
final class RingState {
    static JSONArray queue(Context c){try{return new JSONArray(ClockStore.prefs(c).getString("ringQueue","[]"));}catch(Exception e){return new JSONArray();}}
    static synchronized void save(Context c,JSONArray q){ClockStore.prefs(c).edit().putString("ringQueue",q.toString()).commit();}
    static JSONObject head(Context c){return queue(c).optJSONObject(0);}
    static JSONObject alarm(Context c,int id){JSONArray all=ClockStore.alarms(c);for(int i=0;i<all.length();i++)if(all.optJSONObject(i).optInt("id")==id)return all.optJSONObject(i);return new JSONObject();}
    static synchronized void enqueue(Context c,Intent in){
        try{JSONArray q=queue(c);String token=in.getStringExtra("token");if(token==null)token=java.util.UUID.randomUUID().toString();
            for(int i=0;i<q.length();i++)if(token.equals(q.getJSONObject(i).optString("token")))return;
            JSONObject a=in.hasExtra("options")?new JSONObject(in.getStringExtra("options")):alarm(c,in.getIntExtra("id",0));JSONObject row=new JSONObject();
            row.put("token",token).put("id",in.getIntExtra("id",0)).put("kind",in.getStringExtra("kind")).put("label",in.getStringExtra("label")).put("count",in.getIntExtra("count",0)).put("at",System.currentTimeMillis()).put("options",a);
            q.put(row);save(c,q);
        }catch(Exception e){ClockStore.addEvent(c,"error","Could not persist ringing alarm");}
    }
    static synchronized void pop(Context c){JSONArray q=queue(c);q.remove(0);save(c,q);}
    static void start(Context c){Intent i=new Intent(c,RingService.class).setAction("RESTORE");if(Build.VERSION.SDK_INT>=26)c.startForegroundService(i);else c.startService(i);}
    static synchronized String defer(Context c,JSONObject row,String kind,int minutes,int count){
        try{JSONObject d=new JSONObject(row.toString());d.put("kind",kind).put("count",count).put("when",System.currentTimeMillis()+minutes*60000L).put("token",java.util.UUID.randomUUID().toString());
            JSONArray list=deferred(c);list.put(d);ClockStore.prefs(c).edit().putString("deferredRings",list.toString()).commit();try{schedule(c,d);}catch(Exception e){consumed(c,d.optString("token"));throw e;}return "";
        }catch(Exception e){return "Could not schedule "+kind+". Alarm remains ringing.";}
    }
    static JSONArray deferred(Context c){try{return new JSONArray(ClockStore.prefs(c).getString("deferredRings","[]"));}catch(Exception e){return new JSONArray();}}
    static synchronized void cancelDeferred(Context c,int id){
        JSONArray list=deferred(c),keep=new JSONArray();
        for(int n=0;n<list.length();n++){JSONObject d=list.optJSONObject(n);if(d.optInt("id")!=id){keep.put(d);continue;}
            Intent in=new Intent(c,AlarmReceiver.class).setAction("app.stillclock.DEFERRED."+d.optString("token"));
            android.app.PendingIntent pi=android.app.PendingIntent.getBroadcast(c,0,in,Scheduler.flags());Scheduler.manager(c).cancel(pi);pi.cancel();
        }
        ClockStore.prefs(c).edit().putString("deferredRings",keep.toString()).commit();
    }
    static void schedule(Context c,JSONObject d)throws Exception{
        String token=d.getString("token");Intent in=new Intent(c,AlarmReceiver.class).setAction("app.stillclock.DEFERRED."+token).putExtra("token",token).putExtra("kind",d.getString("kind")).putExtra("id",d.optInt("id")).putExtra("label",d.optString("label")).putExtra("count",d.optInt("count"));
        android.app.PendingIntent pi=android.app.PendingIntent.getBroadcast(c,0,in,Scheduler.flags());
        android.app.PendingIntent show=android.app.PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),Scheduler.flags());
        Scheduler.manager(c).setAlarmClock(new android.app.AlarmManager.AlarmClockInfo(Math.max(System.currentTimeMillis()+1000,d.getLong("when")),show),pi);
    }
    static synchronized void consumed(Context c,String token){if(token==null)return;JSONArray list=deferred(c),keep=new JSONArray();for(int i=0;i<list.length();i++)if(!token.equals(list.optJSONObject(i).optString("token")))keep.put(list.optJSONObject(i));ClockStore.prefs(c).edit().putString("deferredRings",keep.toString()).commit();}
    static synchronized void restore(Context c){
        JSONArray list=deferred(c);for(int i=0;i<list.length();i++)try{schedule(c,list.getJSONObject(i));}catch(Exception e){ClockStore.addEvent(c,"error","Snooze/wake check could not be restored");}
        if(head(c)!=null)start(c);
    }
}
