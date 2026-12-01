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
        ClockStore.addEvent(c,kind,in.getStringExtra("label"));
        Intent ring=new Intent(c,RingService.class); ring.putExtras(in);
        if(Build.VERSION.SDK_INT>=26) c.startForegroundService(ring); else c.startService(ring);
    }
}
