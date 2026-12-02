package app.stillclock;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.security.MessageDigest;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONObject;

/** GitHub release checks run off the UI thread. Installation always needs consent. */
public final class Updater {
    public static final String REPOSITORY="kcharan31/still-clock";
    private final MainActivity activity;
    private final AtomicBoolean busy=new AtomicBoolean(false);
    private final long DAY=24*60*60*1000L;
    Updater(MainActivity a){activity=a;}
    public void check(boolean manual){
        if(!manual&&!ClockStore.settings(activity).optBoolean("autoUpdates",true))return;
        long now=System.currentTimeMillis();
        if(!manual&&now-ClockStore.prefs(activity).getLong("lastUpdateCheck",0)<DAY)return;
        if(!busy.compareAndSet(false,true))return;
        ClockStore.prefs(activity).edit().putLong("lastUpdateCheck",now).apply();
        if(manual)toast("Checking GitHub Releases…");
        new Thread(()->{
            try{
                JSONObject release=new JSONObject(text("https://api.github.com/repos/"+REPOSITORY+"/releases/latest",512000));
                String version=release.getString("tag_name").replaceFirst("^v","");
                PackageInfo installed=activity.getPackageManager().getPackageInfo(activity.getPackageName(),0);
                if(compareVersions(version,installed.versionName)<=0){if(manual)toast("You're up to date · "+installed.versionName);return;}
                JSONArray assets=release.getJSONArray("assets");String apk=null,shaFile=null,digest=null;
                for(int i=0;i<assets.length();i++){
                    JSONObject asset=assets.getJSONObject(i);String name=asset.optString("name");
                    if("StillClock.apk".equals(name)){apk=asset.getString("browser_download_url");digest=asset.optString("digest","");}
                    if("StillClock.apk.sha256".equals(name))shaFile=asset.getString("browser_download_url");
                }
                if(apk==null)throw new Exception("This release has no Android APK.");
                String expected=digest!=null&&digest.matches("sha256:[a-fA-F0-9]{64}")?digest.substring(7):shaFile==null?null:text(shaFile,8192).trim().split("\\s+")[0];
                if(expected==null||!expected.matches("[a-fA-F0-9]{64}"))throw new Exception("The release has no valid SHA-256 checksum.");
                if(!apk.startsWith("https://github.com/"+REPOSITORY+"/releases/download/"))throw new Exception("Unexpected update source.");
                final String download=apk,hash=expected;
                activity.runOnUiThread(()->{if(!activity.isFinishing())new AlertDialog.Builder(activity).setTitle("Still Clock "+version+" is available").setMessage("Download the signed update from GitHub? Your alarms and settings are kept. Android will ask you to confirm installation.").setNegativeButton("Later",null).setPositiveButton("Download update",(d,w)->download(download,hash)).show();});
            }catch(Exception e){if(manual)toast("Update check failed: "+safeMessage(e));}
            finally{busy.set(false);}
        },"still-update-check").start();
    }
    static int compareVersions(String a,String b){
        return ReleaseVersion.compare(a,b);
    }
    private static String safeMessage(Exception e){for(Throwable cause=e;cause!=null;cause=cause.getCause())if(cause instanceof javax.net.ssl.SSLException||cause instanceof java.security.cert.CertificateException)return "Secure connection could not be verified. Check phone date/time and try another network. Download the latest APK from github.com/kcharan31/still-clock/releases/latest in your browser if needed.";return e.getMessage()==null?"Please try again when online.":e.getMessage();}
    private void toast(String message){activity.runOnUiThread(()->android.widget.Toast.makeText(activity,message,android.widget.Toast.LENGTH_LONG).show());}
    static HttpsURLConnection connection(String raw) throws Exception {
        URL url=new URL(raw);if(!"https".equals(url.getProtocol()))throw new Exception("HTTPS is required.");
        String host=url.getHost();if(!(host.equals("api.github.com")||host.equals("github.com")||host.equals("release-assets.githubusercontent.com")||host.equals("objects.githubusercontent.com")))throw new Exception("Unexpected download host.");
        HttpsURLConnection c=(HttpsURLConnection)url.openConnection();c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setRequestProperty("User-Agent","StillClock-Android");c.setInstanceFollowRedirects(false);return c;
    }
    static InputStream stream(String url,int redirects) throws Exception {
        if(redirects>5)throw new Exception("Too many download redirects.");
        HttpsURLConnection c=connection(url);int code=c.getResponseCode();
        if(code>=300&&code<400){String next=c.getHeaderField("Location");c.disconnect();if(next==null)throw new Exception("Missing redirect.");return stream(new URL(new URL(url),next).toString(),redirects+1);}
        if(code!=200){c.disconnect();throw new Exception(code==404?"No published update is available yet.":"GitHub returned HTTP "+code);}
        return new java.io.FilterInputStream(c.getInputStream()){@Override public void close() throws java.io.IOException{try{super.close();}finally{c.disconnect();}}};
    }
    static String text(String url,int max) throws Exception {
        try(InputStream in=stream(url,0);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1){if(out.size()+n>max)throw new Exception("Update metadata is too large.");out.write(buffer,0,n);}return out.toString("UTF-8");}
    }
    private void download(String url,String expected){
        if(!busy.compareAndSet(false,true))return;
        ProgressDialog progress=new ProgressDialog(activity);progress.setMessage("Downloading and verifying update…");progress.setIndeterminate(true);progress.setCancelable(false);progress.show();
        new Thread(()->{
            File partial=new File(activity.getCacheDir(),"StillClock.apk.part"),apk=new File(activity.getCacheDir(),"StillClock.apk");
            try{
                MessageDigest md=MessageDigest.getInstance("SHA-256");long count=0;
                try(InputStream in=stream(url,0);FileOutputStream out=new FileOutputStream(partial)){byte[] buffer=new byte[16384];int n;while((n=in.read(buffer))!=-1){count+=n;if(count>50*1024*1024)throw new Exception("Update exceeds 50 MB.");md.update(buffer,0,n);out.write(buffer,0,n);}}
                StringBuilder hash=new StringBuilder();for(byte v:md.digest())hash.append(String.format(java.util.Locale.ROOT,"%02x",v&255));
                if(!expected.equalsIgnoreCase(hash.toString()))throw new Exception("Checksum mismatch. The download was not installed.");
                PackageManager pm=activity.getPackageManager();PackageInfo candidate=pm.getPackageArchiveInfo(partial.getAbsolutePath(),PackageManager.GET_SIGNATURES),installed=pm.getPackageInfo(activity.getPackageName(),PackageManager.GET_SIGNATURES);
                if(candidate==null||!activity.getPackageName().equals(candidate.packageName)||candidate.versionCode<=installed.versionCode)throw new Exception("The APK is not a newer Still Clock version.");
                if(candidate.signatures==null||candidate.signatures.length!=installed.signatures.length)throw new Exception("Signing key mismatch.");
                for(int i=0;i<installed.signatures.length;i++)if(!MessageDigest.isEqual(candidate.signatures[i].toByteArray(),installed.signatures[i].toByteArray()))throw new Exception("Signing key mismatch. Update not installed.");
                if(apk.exists()&&!apk.delete())throw new Exception("Cannot replace cached update.");if(!partial.renameTo(apk))throw new Exception("Cannot save downloaded update.");
                activity.runOnUiThread(()->{if(!activity.isFinishing()){progress.dismiss();install();}});
            }catch(Exception e){partial.delete();activity.runOnUiThread(()->{if(!activity.isFinishing())progress.dismiss();});toast("Update failed: "+safeMessage(e));}
            finally{busy.set(false);}
        },"still-update-download").start();
    }
    private void install(){
        if(Build.VERSION.SDK_INT>=26&&!activity.getPackageManager().canRequestPackageInstalls()){
            new AlertDialog.Builder(activity).setMessage("Allow Still Clock to install this update, then use Install downloaded update in Settings.").setPositiveButton("Open settings",(d,w)->activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.getPackageName())))).setNegativeButton("Later",null).show();return;
        }
        Intent i=new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://app.stillclock.updates/StillClock.apk"),"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{activity.startActivity(i);}catch(Exception e){toast("Could not open Android's installer.");}
    }
    void installCached(){activity.runOnUiThread(()->{if(new File(activity.getCacheDir(),"StillClock.apk").isFile())install();else toast("No downloaded update. Check for updates first.");});}
}
