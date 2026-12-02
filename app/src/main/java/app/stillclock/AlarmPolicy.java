package app.stillclock;

/** Pure policy shared by the service and its tests. */
public final class AlarmPolicy {
    public static int bounded(int value,int min,int max){return Math.max(min,Math.min(max,value));}
    public static boolean canSnooze(int count,int limit){return limit<0||count<limit;}
    public static String mission(String value){return "math".equals(value)||"typing".equals(value)||"memory".equals(value)?value:"none";}
    public static long next(int hour,int minute,int days,long now,long skipUntil){
        return AlarmMath.next(hour,minute,days,Math.max(now,skipUntil));
    }
    private AlarmPolicy(){}
}
