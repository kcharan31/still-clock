package app.stillclock;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { Scheduler.restore(c,Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())); }
}
