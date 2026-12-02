package app.stillclock;
import android.content.pm.ActivityInfo;

/** Ordinary screens follow Android; deliberately entering desk mode uses landscape. */
public final class OrientationPolicy {
    public static int requested(String setting){
        return requested(setting,false);
    }
    public static int requested(String setting,boolean deskMode){
        if(deskMode)return ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
        if("landscape".equals(setting))return ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
        if("portrait".equals(setting))return ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
        return ActivityInfo.SCREEN_ORIENTATION_USER;
    }
    private OrientationPolicy(){}
}
