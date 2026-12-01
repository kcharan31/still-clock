import app.stillclock.AlarmMath;
import java.util.Calendar;
import java.util.TimeZone;

public class AlarmMathTest {
    static long date(int year,int month,int day,int hour,int min){Calendar c=Calendar.getInstance();c.clear();c.set(year,month-1,day,hour,min);return c.getTimeInMillis();}
    static void equal(long actual,long expected,String test){if(actual!=expected)throw new AssertionError(test+": "+actual+" != "+expected);System.out.println("PASS "+test);}
    public static void main(String[] args){
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
        equal(AlarmMath.next(9,0,0,date(2026,11,27,8,0)),date(2026,11,27,9,0),"one-time later today");
        equal(AlarmMath.next(7,0,0,date(2026,11,27,8,0)),date(2026,11,28,7,0),"one-time next day");
        equal(AlarmMath.next(7,0,31,date(2026,11,27,8,0)),date(2026,11,30,7,0),"weekdays skip weekend");
        equal(AlarmMath.next(7,0,16,date(2026,11,27,8,0)),date(2026,12,4,7,0),"weekly Friday rolls over month");
        equal(AlarmMath.next(7,0,96,date(2026,11,27,8,0)),date(2026,11,28,7,0),"weekend mask");
        equal(AlarmMath.next(7,0,127,date(2026,11,27,7,0)),date(2026,11,28,7,0),"exact time never re-triggers today");
        boolean bad=false;try{AlarmMath.next(25,0,0,0);}catch(IllegalArgumentException e){bad=true;}if(!bad)throw new AssertionError("Invalid hour accepted");
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
        equal(AlarmMath.next(7,0,127,date(2026,3,7,8,0)),date(2026,3,8,7,0),"calendar alarm respects daylight saving transition");
        System.out.println("8 Java alarm scheduling tests passed.");
    }
}
