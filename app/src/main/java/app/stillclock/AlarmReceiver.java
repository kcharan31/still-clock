package app.stillclock;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        String kind=in.getStringExtra("kind"); if(kind==null) return;
        if("alarm".equals(kind)) Scheduler.afterAlarm(c,in.getIntExtra("id",0));
        if("timer".equals(kind)||"focus".equals(kind)) ClockStore.prefs(c).edit().remove(kind+"Deadline").commit();
        String token=in.getStringExtra("token");
        org.json.JSONArray deferred=RingState.deferred(c);
        for(int n=0;n<deferred.length();n++)if(deferred.optJSONObject(n).optString("token").equals(token))in.putExtra("options",deferred.optJSONObject(n).optJSONObject("options").toString());
        RingState.enqueue(c,in);
        RingState.consumed(c,token);
        ClockStore.addEvent(c,kind,in.getStringExtra("label"));
        Intent ring=new Intent(c,RingService.class).setAction("RESTORE");
        if(Build.VERSION.SDK_INT>=26) c.startForegroundService(ring); else c.startService(ring);
    }
}
