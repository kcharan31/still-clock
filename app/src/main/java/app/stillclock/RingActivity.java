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
    org.json.JSONObject row,options;String activeToken="",answer="",question="";int completed=0;boolean emergency=false;long revealUntil=0;
    android.os.Handler revealHandler=new android.os.Handler();
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putString("token",activeToken);out.putString("answer",answer);out.putString("question",question);out.putInt("completed",completed);out.putLong("revealUntil",revealUntil);}

    BroadcastReceiver closed=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(RingState.head(c)==null)finish();else render();}};
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true);}
        if(Build.VERSION.SDK_INT>=33)registerReceiver(closed,new IntentFilter("app.stillclock.RING_CLOSED"),Context.RECEIVER_NOT_EXPORTED);else registerReceiver(closed,new IntentFilter("app.stillclock.RING_CLOSED"));
        if(state!=null){activeToken=state.getString("token","");answer=state.getString("answer","");question=state.getString("question","");completed=state.getInt("completed");revealUntil=state.getLong("revealUntil");}
        render();
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);render();}
    void render(){
        row=RingState.head(this);if(row==null){finish();return;}if(!row.optString("token").equals(activeToken)){activeToken=row.optString("token");completed=0;answer="";question="";}options=row.optJSONObject("options");if(options==null)options=new org.json.JSONObject();
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setGravity(Gravity.CENTER);box.setPadding(32,40,32,40);box.setBackgroundColor(Color.rgb(17,21,16));
        String label=row.optString("label","Alarm");String kind=row.optString("kind");
        addText(box,"S T I L L   /   TIME IS YOURS",13,0xffa9b29c);
        addText(box,new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date()),80,0xffd9e6a5);
        addText(box,label==null?"Alarm":label,25,0xfff0f2e9);
        addText(box,"check".equals(kind)?"Are you awake? Confirm below.":"Complete your wake-up routine.",15,0xffa9b29c);
        Button dismiss=new Button(this);dismiss.setText("Dismiss");dismiss.setTextSize(18);dismiss.setTextColor(0xff172011);GradientDrawable bg=new GradientDrawable();bg.setColor(0xffd9e6a5);bg.setCornerRadius(28);dismiss.setBackground(bg);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,64);lp.topMargin=40;lp.bottomMargin=16;box.addView(dismiss,lp);dismiss.setOnClickListener(v->challenge());
        if(("alarm".equals(kind)||"snooze".equals(kind))&&AlarmPolicy.canSnooze(row.optInt("count"),options.optInt("snoozeLimit",3))) {Button snooze=new Button(this);snooze.setText("Snooze · "+options.optInt("snooze",5)+" minutes");box.addView(snooze,new LinearLayout.LayoutParams(-1,64));snooze.setOnClickListener(v->finishRing(true));}
        Button exit=new Button(this);exit.setText("Emergency stop");box.addView(exit);exit.setOnClickListener(v->new android.app.AlertDialog.Builder(this).setTitle("Stop this alarm?").setMessage("This skips the challenge and wake-up check.").setNegativeButton("Keep ringing",null).setPositiveButton("Stop alarm",(d,w)->{emergency=true;finishRing(false);}).show());
        android.widget.ScrollView scroll=new android.widget.ScrollView(this);scroll.setFillViewport(true);scroll.addView(box);setContentView(scroll);
    }
    void addText(LinearLayout box,String text,int size,int color){TextView view=new TextView(this);view.setText(text);view.setTextSize(size);view.setTextColor(color);view.setGravity(Gravity.CENTER);view.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=15;box.addView(view,lp);}
    void challenge(){
        String mission=AlarmPolicy.mission(options.optString("mission"));if("none".equals(mission)||"check".equals(row.optString("kind"))){finishRing(false);return;}
        int rounds=AlarmPolicy.bounded(options.optInt("rounds",1),1,5),difficulty=AlarmPolicy.bounded(options.optInt("difficulty",1),1,3);
        if(completed>=rounds){finishRing(false);return;}
        if(answer.isEmpty()){
            java.util.Random random=new java.util.Random();
            if("math".equals(mission)){int a=1+random.nextInt(difficulty==1?10:difficulty==2?50:100),b=1+random.nextInt(difficulty==1?10:20);boolean multiply=difficulty==3;question=a+(multiply?" × ":" + ")+b+" = ?";answer=String.valueOf(multiply?a*b:a+b);}
            else if("typing".equals(mission)){answer=difficulty==1?"I am awake":difficulty==2?"Today begins with intention":"I choose to begin this day with a clear mind";question="Type exactly: "+answer;}
            else{StringBuilder code=new StringBuilder();for(int n=0;n<difficulty+2;n++)code.append(random.nextInt(10));answer=code.toString();question="Remember: "+answer;revealUntil=System.currentTimeMillis()+3000;}
        }
        android.widget.EditText input=new android.widget.EditText(this);input.setSingleLine(true);input.setInputType("typing".equals(mission)?android.text.InputType.TYPE_CLASS_TEXT:android.text.InputType.TYPE_CLASS_NUMBER);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle("Wake-up challenge · "+(completed+1)+" / "+rounds).setMessage(question).setView(input).setNegativeButton("Back",null).setPositiveButton("Check",null).create();
        dialog.setOnShowListener(d->{
            if("memory".equals(mission)){input.setEnabled(false);dialog.getButton(-1).setEnabled(false);long wait=Math.max(0,revealUntil-System.currentTimeMillis());revealHandler.postDelayed(()->{if(dialog.isShowing()){dialog.setMessage("Enter the sequence you remember");input.setEnabled(true);dialog.getButton(-1).setEnabled(true);}},wait);}
            dialog.getButton(-1).setOnClickListener(v->{if(input.getText().toString().trim().equals(answer)){completed++;answer="";question="";dialog.dismiss();challenge();}else{input.setError("Try again");if("memory".equals(mission)){answer="";question="";dialog.dismiss();challenge();}}});
        });dialog.show();
    }
    void finishRing(boolean snooze){Intent i=new Intent(this,RingService.class).setAction(snooze?"SNOOZE":"STOP");i.putExtra("token",activeToken).putExtra("emergency",emergency);startService(i);}
    @Override public void onBackPressed(){android.widget.Toast.makeText(this,"Use the alarm controls or Emergency stop",0).show();}
    @Override protected void onDestroy(){revealHandler.removeCallbacksAndMessages(null);try{unregisterReceiver(closed);}catch(Exception ignored){}super.onDestroy();}
}
