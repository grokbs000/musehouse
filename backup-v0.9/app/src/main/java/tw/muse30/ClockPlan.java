package tw.muse30;

import java.util.Calendar;

final class ClockPlan {
    static long next(Calendar now, int hour, int minute) {
        Calendar time=(Calendar)now.clone();
        time.set(Calendar.HOUR_OF_DAY,hour);
        time.set(Calendar.MINUTE,minute);
        time.set(Calendar.SECOND,0);
        time.set(Calendar.MILLISECOND,0);
        if(!time.after(now))time.add(Calendar.DATE,1);
        return time.getTimeInMillis();
    }
    static boolean mayLaunch(boolean foreground, long due, long now) {
        return foreground && (due==0 || (now>=due && now-due<=60000));
    }
}
