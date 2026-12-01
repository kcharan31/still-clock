package app.stillclock;
import android.content.pm.ActivityInfo;

/** Only a deliberate setting overrides Android's rotation preference. */
public final class OrientationPolicy {
    public static int requested(String setting){
        if("landscape".equals(setting))return ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
        if("portrait".equals(setting))return ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
        return ActivityInfo.SCREEN_ORIENTATION_USER;
    }
    private OrientationPolicy(){}
}
