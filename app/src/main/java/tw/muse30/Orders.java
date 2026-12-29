package tw.muse30;

import java.util.*;
import java.util.regex.*;

// Work handed out by the commander Muse. Its reply is untrusted text, so everything is checked here.
final class Orders {
    static final int MAX=2000;
    // Money and deletion cannot be undone, so these wait for the owner.
    private static final Pattern GRAVE=Pattern.compile(
        "付款|付費|購買|下單|訂購|轉帳|匯款|刷卡|儲值|刪除|清空|解約|退訂|密碼|驗證碼|"+
        "\\b(pay(ment)?|buy|purchase|checkout|wire|transfer|delete|erase|password|passcode)\\b",Pattern.CASE_INSENSITIVE);
    final Map<Integer,String> send=new TreeMap<>(), held=new TreeMap<>();
    int ignored;
    boolean found;

    static boolean grave(String task){return GRAVE.matcher(task).find();}

    // allowed: accounts free to take work. last: the previous task of each account.
    static Orders read(String reply,Set<Integer> allowed,Map<Integer,String> last){
        Orders out=new Orders();
        int start=reply.lastIndexOf("【派工】");
        if(start<0)return out;
        int end=reply.indexOf("【完】",start);
        if(end<0)return out; // Cut off, so none of it is trusted.
        out.found=true;
        String[] parts=reply.substring(start+4,end).split("▶");
        for(int i=1;i<parts.length;i++){
            Matcher m=Pattern.compile("^\\s*(\\d{1,2})\\s*[｜|：:]\\s*(.+)$",Pattern.DOTALL).matcher(parts[i]);
            if(!m.matches()){out.ignored++;continue;}
            int id=Integer.parseInt(m.group(1));String task=m.group(2).trim();
            if(!allowed.contains(id) || task.isEmpty() || task.length()>MAX || out.send.containsKey(id) || out.held.containsKey(id)
                || same(task,last.get(id))){out.ignored++;continue;}
            (grave(task)?out.held:out.send).put(id,task);
        }
        return out;
    }
    private static boolean same(String a,String b){return b!=null && a.replaceAll("\\s+","").equals(b.replaceAll("\\s+",""));}
}
