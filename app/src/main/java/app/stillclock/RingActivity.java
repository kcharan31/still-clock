package app.stillclock;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class RingActivity extends Activity {
    BroadcastReceiver closed=new BroadcastReceiver(){public void onReceive(Context c,Intent i){finish();}};
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true);}
        if(Build.VERSION.SDK_INT>=33)registerReceiver(closed,new IntentFilter("app.stillclock.RING_CLOSED"),Context.RECEIVER_NOT_EXPORTED);else registerReceiver(closed,new IntentFilter("app.stillclock.RING_CLOSED"));
        render();
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);render();}
    void render(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setGravity(Gravity.CENTER);box.setPadding(32,40,32,40);box.setBackgroundColor(Color.rgb(17,21,16));
        String label=getIntent().getStringExtra("label");String kind=getIntent().getStringExtra("kind");
        addText(box,"S T I L L   /   TIME IS YOURS",13,0xffa9b29c);
        addText(box,new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date()),80,0xffd9e6a5);
        addText(box,label==null?"Alarm":label,25,0xfff0f2e9);
        addText(box,"Take a breath. A new moment.",15,0xffa9b29c);
        Button dismiss=new Button(this);dismiss.setText("Dismiss");dismiss.setTextSize(18);dismiss.setTextColor(0xff172011);GradientDrawable bg=new GradientDrawable();bg.setColor(0xffd9e6a5);bg.setCornerRadius(28);dismiss.setBackground(bg);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,64);lp.topMargin=40;lp.bottomMargin=16;box.addView(dismiss,lp);dismiss.setOnClickListener(v->finishRing(false));
        if("alarm".equals(kind)||"snooze".equals(kind)) {Button snooze=new Button(this);snooze.setText("Snooze · "+ClockStore.settings(this).optInt("snooze",5)+" minutes");box.addView(snooze,new LinearLayout.LayoutParams(-1,64));snooze.setOnClickListener(v->finishRing(true));}
        setContentView(box);
    }
    void addText(LinearLayout box,String text,int size,int color){TextView view=new TextView(this);view.setText(text);view.setTextSize(size);view.setTextColor(color);view.setGravity(Gravity.CENTER);view.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=15;box.addView(view,lp);}
    void finishRing(boolean snooze){Intent i=new Intent(this,RingService.class).setAction(snooze?"SNOOZE":"STOP");i.putExtras(getIntent());startService(i);finish();}
    @Override public void onBackPressed(){finishRing(false);}
    @Override protected void onDestroy(){try{unregisterReceiver(closed);}catch(Exception ignored){}super.onDestroy();}
}
