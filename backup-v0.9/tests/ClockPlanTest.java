package tw.muse30;
import java.util.Calendar;
public class ClockPlanTest {
    public static void main(String[] args){
        Calendar c=Calendar.getInstance();
        c.clear(); c.set(2026,11,31,23,58,30);
        long now=c.getTimeInMillis();
        assert ClockPlan.next(c,23,59)==now+30000;
        assert ClockPlan.next(c,0,1)==now+150000;
        assert ClockPlan.next(c,23,58)==now+86370000;
        assert ClockPlan.mayLaunch(true,0,now);
        assert ClockPlan.mayLaunch(true,now,now);
        assert !ClockPlan.mayLaunch(false,now,now);
        assert !ClockPlan.mayLaunch(true,now,now+61000);
        assert !ClockPlan.mayLaunch(true,now,now-1000);
        System.out.println("Clock tests passed");
    }
}
