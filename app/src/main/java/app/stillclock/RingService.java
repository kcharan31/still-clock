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
    String playing; MediaPlayer player; Vibrator vibrator; PowerManager.WakeLock wake; Handler handler=new Handler();
    @Override public int onStartCommand(Intent in,int flags,int startId){
        if(in!=null&&("STOP".equals(in.getAction())||"SNOOZE".equals(in.getAction()))) {
            JSONObject row=RingState.head(this);if(row==null||!row.optString("token").equals(in.getStringExtra("token")))return START_STICKY;
            JSONObject options=row.optJSONObject("options");if(options==null)options=new JSONObject();String error="";
            boolean snooze="SNOOZE".equals(in.getAction());
            if(snooze){if(!AlarmPolicy.canSnooze(row.optInt("count"),options.optInt("snoozeLimit",3)))return START_STICKY;
                error=RingState.defer(this,row,"snooze",AlarmPolicy.bounded(options.optInt("snooze",5),1,30),row.optInt("count")+1);
            }else if(!in.getBooleanExtra("emergency",false)&&("alarm".equals(row.optString("kind"))||"snooze".equals(row.optString("kind")))&&options.optInt("wakeCheck")>0)error=RingState.defer(this,row,"check",AlarmPolicy.bounded(options.optInt("wakeCheck"),1,15),0);
            if(!error.isEmpty()){android.widget.Toast.makeText(this,error,1).show();return START_STICKY;}
            ClockStore.addEvent(this,snooze?"snoozed":"dismissed",row.optString("label"));RingState.pop(this);stopSound();
            sendBroadcast(new Intent("app.stillclock.RING_CLOSED").setPackage(getPackageName()));
        }else if(in!=null&&!"RESTORE".equals(in.getAction()))RingState.enqueue(this,in);
        JSONObject row=RingState.head(this);if(row==null){stopForeground(true);stopSelf();return START_NOT_STICKY;}
        String token=row.optString("token");if(token.equals(playing))return START_STICKY;
        JSONObject options=row.optJSONObject("options");if(options==null)options=new JSONObject();
        in=new Intent().putExtra("kind",row.optString("kind")).putExtra("id",row.optInt("id")).putExtra("label",row.optString("label")).putExtra("token",token);
        stopSound();playing=token;
        String label=in.getStringExtra("label");if(label==null||label.isEmpty())label="Time is yours";
        String kind=in.getStringExtra("kind");int id=in.getIntExtra("id",0);
        Intent screen=new Intent(this,RingActivity.class).putExtra("label",label).putExtra("kind",kind).putExtra("id",id).putExtra("token",token).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent display=PendingIntent.getActivity(this,800001,screen,Scheduler.flags());
        Intent stop=new Intent(this,RingActivity.class).putExtra("token",token);PendingIntent dismiss=PendingIntent.getActivity(this,800002,stop,Scheduler.flags());
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26){NotificationChannel ch=new NotificationChannel("ringing","Clock alarms",NotificationManager.IMPORTANCE_HIGH);ch.setSound(null,null);nm.createNotificationChannel(ch);}
        Notification.Builder n=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"ringing"):new Notification.Builder(this);
        n.setSmallIcon(R.drawable.ic_clock).setContentTitle(label).setContentText("Still Clock · tap for alarm controls").setContentIntent(display).setFullScreenIntent(display,true).setCategory(Notification.CATEGORY_ALARM).setPriority(Notification.PRIORITY_MAX).setOngoing(true).addAction(0,"Open alarm",dismiss);
        startForeground(71,n.build());
        PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);wake=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"StillClock:ring");wake.acquire(61*60*1000L);
        final float volume=AlarmPolicy.bounded(options.optInt("volume",100),10,100)/100f; final int ramp=AlarmPolicy.bounded(options.optInt("ramp",0),0,60);
        try {
            String stored=options.optString("tone","");if(stored.isEmpty())stored=ClockStore.prefs(this).getString("ringtone",null);
            Uri uri=stored==null||stored.isEmpty()?RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM):Uri.parse(stored);
            if(uri==null)uri=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            player=new MediaPlayer();player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            player.setDataSource(this,uri);player.setLooping(true);player.prepare();player.setVolume(ramp>0?.02f:volume,ramp>0?.02f:volume);player.start();
        }catch(Exception e){try{if(player!=null)player.release();player=MediaPlayer.create(this,RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION));if(player!=null){player.setLooping(true);player.setVolume(ramp>0?.02f:volume,ramp>0?.02f:volume);player.start();}}catch(Exception ignored){}}
        
        if(player!=null){player.setVolume(ramp>0?.02f:volume,ramp>0?.02f:volume);if(ramp>0){final long start=android.os.SystemClock.elapsedRealtime();handler.post(new Runnable(){public void run(){float gain=volume*Math.min(1f,(android.os.SystemClock.elapsedRealtime()-start)/(ramp*1000f));if(player!=null)player.setVolume(Math.max(.02f,gain),Math.max(.02f,gain));if(gain<volume)handler.postDelayed(this,250);}});}}
        if(options.optBoolean("vibrate",ClockStore.settings(this).optBoolean("vibrate",true))){vibrator=(Vibrator)getSystemService(VIBRATOR_SERVICE);if(vibrator!=null)vibrator.vibrate(new long[]{0,400,400,400,900},0);}
        if(Build.VERSION.SDK_INT<29)startActivity(screen);
        long duration="test".equals(kind)?7000:AlarmPolicy.bounded(options.optInt("timeout",10),1,60)*60000L;
        handler.postDelayed(()->{ClockStore.addEvent(this,"test".equals(kind)?"preview":"missed",row.optString("label")+" · ring duration ended");RingState.pop(this);stopSound();sendBroadcast(new Intent("app.stillclock.RING_CLOSED").setPackage(getPackageName()));if(RingState.head(this)!=null)RingState.start(this);else{stopForeground(true);stopSelf();}},Math.max(1000,row.optLong("at")+duration-System.currentTimeMillis()));
        return START_STICKY;
    }
    void stopSound(){playing=null;handler.removeCallbacksAndMessages(null);if(player!=null){try{player.stop();}catch(Exception ignored){}player.release();player=null;}if(vibrator!=null){vibrator.cancel();vibrator=null;}if(wake!=null&&wake.isHeld())wake.release();wake=null;}
    @Override public void onDestroy(){stopSound();stopForeground(true);super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
