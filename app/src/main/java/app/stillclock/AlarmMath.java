package app.stillclock;

import java.util.Calendar;

/** Pure scheduling logic, independent of Android; weekdays are Monday=0 through Sunday=6. */
public final class AlarmMath {
    public static long next(int hour, int minute, int dayMask, long now) {
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59 || dayMask < 0 || dayMask > 127)
            throw new IllegalArgumentException("Invalid alarm time or days");
        Calendar day = Calendar.getInstance(); day.setTimeInMillis(now);
        day.set(Calendar.HOUR_OF_DAY, hour); day.set(Calendar.MINUTE, minute);
        day.set(Calendar.SECOND, 0); day.set(Calendar.MILLISECOND, 0);
        for (int i = 0; i <= 7; i++) {
            int weekday = (day.get(Calendar.DAY_OF_WEEK) + 5) % 7;
            if (day.getTimeInMillis() > now && (dayMask == 0 || (dayMask & (1 << weekday)) != 0))
                return day.getTimeInMillis();
            day.add(Calendar.DAY_OF_YEAR, 1);
        }
        throw new IllegalStateException("Unable to find next alarm");
    }
    private AlarmMath() { }
}
