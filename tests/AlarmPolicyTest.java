import app.stillclock.AlarmPolicy;
import java.util.Calendar;
public class AlarmPolicyTest {
 static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);System.out.println("PASS "+name);}
 public static void main(String[] args){
  check(!AlarmPolicy.canSnooze(0,0),"Disabled snooze rejects first attempt");
  check(AlarmPolicy.canSnooze(2,3)&&!AlarmPolicy.canSnooze(3,3),"Snooze limit enforced at boundary");
  check(AlarmPolicy.canSnooze(999,-1),"Unlimited snooze remains available");
  check(AlarmPolicy.bounded(-50,1,60)==1&&AlarmPolicy.bounded(999,1,60)==60,"Duration bounds prevent invalid scheduling");
  check(AlarmPolicy.mission("injected").equals("none")&&AlarmPolicy.mission("math").equals("math"),"Unknown missions fall back to dismiss");
  Calendar c=Calendar.getInstance();c.set(2026,11,2,6,0,0);c.set(Calendar.MILLISECOND,0);long now=c.getTimeInMillis();c.set(Calendar.HOUR_OF_DAY,7);long skipped=c.getTimeInMillis();c.add(Calendar.DATE,1);
  check(AlarmPolicy.next(7,0,127,now,skipped)==c.getTimeInMillis(),"Skip next occurrence advances one day");
  check(AlarmPolicy.next(7,0,127,now,0)==skipped,"Normal alarm is not skipped");
  System.out.println("7 alarm policy tests passed");
 }
}
