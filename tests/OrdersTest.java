package tw.muse30;
import java.util.*;

public class OrdersTest {
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    public static void main(String[] a){
        Set<Integer> free=new HashSet<>(Arrays.asList(1,3,5,7));
        Map<Integer,String> last=new HashMap<>();last.put(5,"整理 客戶名單");
        Orders o=Orders.read("判斷…\n【派工】\n▶01｜整理今天的新聞，09:30 前\n附來源\n▶3：比較報價 ▶05｜整理客戶名單\n▶02｜不可派\n▶07｜付款給供應商\n▶01｜第二件\n▶x\n【完】",free,last);
        check(o.found && o.send.size()==2,"send "+o.send);
        check(o.send.get(1).equals("整理今天的新聞，09:30 前\n附來源"),"keeps lines and times");
        check(o.send.get(3).equals("比較報價"),"lines joined by the page still split");
        check(o.held.keySet().equals(Collections.singleton(7)),"money waits");
        check(o.ignored==4,"repeat, busy, second task, malformed: "+o.ignored);
        check(Orders.read("【派工】無【完】",free,last).found,"none is a valid answer");
        check(!Orders.read("【派工】▶01｜x",free,last).found,"cut off");
        check(!Orders.read("沒有格式 ▶01｜x",free,last).found,"no block");
        Orders two=Orders.read("【派工】▶01｜舊【完】【派工】▶03｜新【完】",free,last);
        check(two.send.keySet().equals(Collections.singleton(3)),"last block wins");
        check(Orders.grave("Delete old files") && !Orders.grave("整理付款流程以外的資料".replace("付款","出貨")),"grave");
        String p=Briefing.assign("目標",Arrays.asList("01"),new ArrayList<>());
        check(!Orders.read(p,free,last).send.containsKey(1),"the instructions are not an order");
        System.out.println("Orders tests passed");
    }
}
