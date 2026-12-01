package app.stillclock;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.Vibrator;
import org.json.JSONObject;

public class RingService extends Service {
    MediaPlayer player; Vibrator vibrator; PowerManager.WakeLock wake; Handler handler=new Handler();
    @Override public int onStartCommand(Intent in,int flags,int startId){
        if(in==null){stopSelf();return START_NOT_STICKY;}
        if("STOP".equals(in.getAction())||"SNOOZE".equals(in.getAction())) {
            if("SNOOZE".equals(in.getAction())) {
                int minutes=ClockStore.settings(this).optInt("snooze",5);int id=in.getIntExtra("id",0);
                try{Scheduler.setClock(this,200000+id,"snooze",id,in.getStringExtra("label"),System.currentTimeMillis()+minutes*60000L);}catch(Exception ignored){}
            }
            sendBroadcast(new Intent("app.stillclock.RING_CLOSED").setPackage(getPackageName()));stopSelf();return START_NOT_STICKY;
        }
        stopSound();
        String label=in.getStringExtra("label");if(label==null||label.isEmpty())label="Time is yours";
        String kind=in.getStringExtra("kind");int id=in.getIntExtra("id",0);
        Intent screen=new Intent(this,RingActivity.class).putExtra("label",label).putExtra("kind",kind).putExtra("id",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent display=PendingIntent.getActivity(this,800001,screen,Scheduler.flags());
        Intent stop=new Intent(this,RingService.class).setAction("STOP");PendingIntent dismiss=PendingIntent.getService(this,800002,stop,Scheduler.flags());
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26){NotificationChannel ch=new NotificationChannel("ringing","Clock alarms",NotificationManager.IMPORTANCE_HIGH);ch.setSound(null,null);nm.createNotificationChannel(ch);}
        Notification.Builder n=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"ringing"):new Notification.Builder(this);
        n.setSmallIcon(R.drawable.ic_clock).setContentTitle(label).setContentText("Still Clock · tap to dismiss").setContentIntent(display).setFullScreenIntent(display,true).setCategory(Notification.CATEGORY_ALARM).setPriority(Notification.PRIORITY_MAX).setOngoing(true).addAction(0,"Dismiss",dismiss);
        startForeground(71,n.build());
        PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);wake=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"StillClock:ring");wake.acquire(10*60*1000L);
        try {
            String stored=ClockStore.prefs(this).getString("ringtone",null);
            Uri uri=stored==null||stored.isEmpty()?RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM):Uri.parse(stored);
            if(uri==null)uri=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            player=new MediaPlayer();player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            player.setDataSource(this,uri);player.setLooping(true);player.prepare();player.start();
        }catch(Exception e){try{player=MediaPlayer.create(this,RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION));if(player!=null){player.setLooping(true);player.start();}}catch(Exception ignored){}}
        if(ClockStore.settings(this).optBoolean("vibrate",true)){vibrator=(Vibrator)getSystemService(VIBRATOR_SERVICE);if(vibrator!=null)vibrator.vibrate(new long[]{0,400,400,400,900},0);}
        if(Build.VERSION.SDK_INT<29)startActivity(screen);
        handler.postDelayed(()->{sendBroadcast(new Intent("app.stillclock.RING_CLOSED").setPackage(getPackageName()));stopSelf();},"test".equals(kind)?7000:10*60*1000L);
        return START_NOT_STICKY;
    }
    void stopSound(){handler.removeCallbacksAndMessages(null);if(player!=null){try{player.stop();}catch(Exception ignored){}player.release();player=null;}if(vibrator!=null){vibrator.cancel();vibrator=null;}if(wake!=null&&wake.isHeld())wake.release();wake=null;}
    @Override public void onDestroy(){stopSound();stopForeground(true);super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
