package app.stillclock;
/** Brightness is a cap in desk mode; ordinary screens retain the user's setting. */
public final class DisplayPolicy {
    public static float brightness(double percent,boolean desk,boolean economical,int hour){
        double value=Math.max(2,Math.min(100,percent));
        if(desk&&economical)value=Math.min(value,hour>=22||hour<7?3:10);
        return (float)(value/100);
    }
    private DisplayPolicy(){}
}
