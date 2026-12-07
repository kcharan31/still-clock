package app.stillclock;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.JsResult;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONObject;

public class MainActivity extends Activity {
    WebView web;
    boolean deskMode;
    Updater updater;
    android.os.Handler updateHandler=new android.os.Handler();
    Runnable updateTick=new Runnable(){@Override public void run(){if(updater!=null)updater.check(false);updateHandler.postDelayed(this,60*60*1000L);}};
    BroadcastReceiver chargingReceiver=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){if(web!=null)web.evaluateJavascript("if(window.StillApp)StillApp.chargingChanged("+(i.getIntExtra("plugged",0)!=0)+")",null);}};
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        updater=new Updater(this);
        web=new WebView(this); web.setBackgroundColor(0xff111510);
        web.getSettings().setJavaScriptEnabled(true); web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setCacheMode(android.webkit.WebSettings.LOAD_NO_CACHE);
        web.getSettings().setAllowFileAccess(false); web.getSettings().setAllowContentAccess(false);
        web.getSettings().setAllowFileAccessFromFileURLs(false); web.getSettings().setAllowUniversalAccessFromFileURLs(false);
        web.getSettings().setMediaPlaybackRequiresUserGesture(true);
        web.addJavascriptInterface(new Bridge(),"StillNative");
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView w,String url){return !url.startsWith("file:///android_asset/");}
            @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return !r.getUrl().toString().startsWith("file:///android_asset/");}
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onJsAlert(WebView v,String url,String message,JsResult result){new AlertDialog.Builder(MainActivity.this).setTitle("Still Clock").setMessage(message).setPositiveButton("OK",(d,x)->result.confirm()).setOnCancelListener(d->result.cancel()).show();return true;}
            @Override public boolean onJsConfirm(WebView v,String url,String message,JsResult result){new AlertDialog.Builder(MainActivity.this).setTitle("Still Clock").setMessage(message).setPositiveButton("Continue",(d,x)->result.confirm()).setNegativeButton("Cancel",(d,x)->result.cancel()).setOnCancelListener(d->result.cancel()).show();return true;}
        });
        setContentView(web); applyWindow(); web.loadUrl("file:///android_asset/index.html?v=1.3.0");
        Scheduler.restore(this,true);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(chargingReceiver,new IntentFilter(Intent.ACTION_BATTERY_CHANGED),Context.RECEIVER_NOT_EXPORTED);else registerReceiver(chargingReceiver,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }
    void applyWindow(){
        JSONObject p=ClockStore.settings(this);
        if(p.optBoolean("awake",true)) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams w=getWindow().getAttributes();w.screenBrightness=DisplayPolicy.brightness(p.optDouble("brightness",35),deskMode,p.optBoolean("ecoDesk",true),java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY));getWindow().setAttributes(w);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        String orientation=p.optString("orientation","auto");
        int requested=OrientationPolicy.requested(orientation,deskMode);
        if(getRequestedOrientation()!=requested)setRequestedOrientation(requested);
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus) applyWindow();}
    @Override protected void onResume(){super.onResume();if(web!=null){web.onResume();web.resumeTimers();}if(web!=null) web.evaluateJavascript("if(window.StillApp)StillApp.resume()",null);if(updater!=null)updater.check(false);updateHandler.removeCallbacks(updateTick);updateHandler.postDelayed(updateTick,60*60*1000L);}
    @Override protected void onPause(){if(web!=null){web.onPause();web.pauseTimers();}updateHandler.removeCallbacks(updateTick);super.onPause();}
    @Override public void onBackPressed(){web.evaluateJavascript("if(window.StillApp)StillApp.back()",null);}
    @Override protected void onDestroy(){try{unregisterReceiver(chargingReceiver);}catch(Exception ignored){}if(web!=null){web.removeJavascriptInterface("StillNative");web.destroy();}super.onDestroy();}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==41&&result==RESULT_OK&&data!=null){
            Uri uri=data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            ClockStore.prefs(this).edit().putString("ringtone",uri==null?"":uri.toString()).commit();
            web.evaluateJavascript("if(window.StillApp)StillApp.soundChanged()",null);
        }
    }
    class Bridge {
        @JavascriptInterface public void refreshDisplay(){runOnUiThread(()->applyWindow());}
        @JavascriptInterface public String alarmHistory(){return ClockStore.prefs(MainActivity.this).getString("alarmHistory","[]");}
        @JavascriptInterface public String alarmTones(){org.json.JSONArray out=new org.json.JSONArray();try{android.media.RingtoneManager rm=new android.media.RingtoneManager(MainActivity.this);rm.setType(android.media.RingtoneManager.TYPE_ALARM);android.database.Cursor cursor=rm.getCursor();for(int n=0;n<cursor.getCount()&&n<100;n++){cursor.moveToPosition(n);out.put(new JSONObject().put("name",cursor.getString(android.media.RingtoneManager.TITLE_COLUMN_INDEX)).put("uri",rm.getRingtoneUri(n).toString()));}cursor.close();}catch(Exception ignored){}return out.toString();}
        @JavascriptInterface public void previewAlarm(String json){try{JSONObject a=new JSONObject(json);if(RingState.head(MainActivity.this)!=null){runOnUiThread(()->android.widget.Toast.makeText(MainActivity.this,"Finish the current alarm before previewing another",0).show());return;}runOnUiThread(()->{try{Intent i=new Intent(MainActivity.this,RingService.class).putExtra("kind","test").putExtra("label","Alarm preview").putExtra("options",a.toString());if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}catch(Exception ignored){}});}catch(Exception ignored){}}

        @JavascriptInterface public String getState(){return ClockStore.prefs(MainActivity.this).getString("uiState", "{}");}
        @JavascriptInterface public void putState(String state){if(state.length()<1000000)ClockStore.prefs(MainActivity.this).edit().putString("uiState",state).commit();}
        @JavascriptInterface public String getSettings(){return ClockStore.settings(MainActivity.this).toString();}
        @JavascriptInterface public String getAlarms(){return ClockStore.alarms(MainActivity.this).toString();}
        @JavascriptInterface public String saveAlarms(String list){return Scheduler.saveAlarms(MainActivity.this,list);}
        @JavascriptInterface public String schedule(String kind,long end,String label){return Scheduler.countdown(MainActivity.this,kind,end,label);}
        @JavascriptInterface public long elapsed(){return SystemClock.elapsedRealtime();}
        @JavascriptInterface public boolean isCharging(){Intent i=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));return i!=null&&i.getIntExtra("plugged",0)!=0;}
        @JavascriptInterface public void deskMode(boolean enabled){runOnUiThread(()->{deskMode=enabled;applyWindow();});}
        @JavascriptInterface public String takeEvents(){synchronized(ClockStore.class){String events=ClockStore.prefs(MainActivity.this).getString("events","[]");ClockStore.prefs(MainActivity.this).edit().putString("events","[]").commit();return events;}}
        @JavascriptInterface public void saveSettings(String settings){
            try{new JSONObject(settings);ClockStore.prefs(MainActivity.this).edit().putString("settings",settings).commit();runOnUiThread(()->applyWindow());}catch(Exception ignored){}
        }
        @JavascriptInterface public String soundName(){
            try{String raw=ClockStore.prefs(MainActivity.this).getString("ringtone",null);Uri uri=raw==null?RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM):Uri.parse(raw);return RingtoneManager.getRingtone(MainActivity.this,uri).getTitle(MainActivity.this);}catch(Exception e){return "Default alarm sound";}
        }
        @JavascriptInterface public void pickSound(){runOnUiThread(()->{
            Intent i=new Intent(RingtoneManager.ACTION_RINGTONE_PICKER).putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,RingtoneManager.TYPE_ALARM).putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,false).putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE,"Alarm sound");
            try{startActivityForResult(i,41);}catch(Exception e){new AlertDialog.Builder(MainActivity.this).setMessage("No sound picker is available on this phone.").setPositiveButton("OK",null).show();}
        });}
        @JavascriptInterface public void testSound(){runOnUiThread(()->{Intent i=new Intent(MainActivity.this,RingService.class).putExtra("kind","test").putExtra("label","Sound check");if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);});}
        @JavascriptInterface public void alarmSettings(){runOnUiThread(()->{
            try { Intent i;if(Build.VERSION.SDK_INT>=31&&!Scheduler.manager(MainActivity.this).canScheduleExactAlarms())i=new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName()));else i=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()));startActivity(i);}catch(Exception ignored){}
        });}
        @JavascriptInterface public void exit(){runOnUiThread(()->finish());}
        @JavascriptInterface public void checkUpdates(){updater.check(true);}
        @JavascriptInterface public void installUpdate(){updater.installCached();}
        @JavascriptInterface public String version(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "1.3.0";}}
        @JavascriptInterface public void openRepository(){runOnUiThread(()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/"+Updater.REPOSITORY))));}
    }
}
