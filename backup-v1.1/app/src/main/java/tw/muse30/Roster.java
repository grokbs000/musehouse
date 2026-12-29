package tw.muse30;

import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.util.*;

// The account list as CSV: number, Muse name, sign-in mailbox, commander. Passwords are never read or written.
final class Roster {
    static final class Row {
        final int id; final String name, email; final boolean commander;
        Row(int id,String name,String email,boolean commander){this.id=id;this.name=name;this.email=email;this.commander=commander;}
    }
    static final class Result {
        final List<Row> rows=new ArrayList<>();
        final List<String> problems=new ArrayList<>();
        boolean secrets;
    }
    static boolean email(String s){return s.length()<=254 && s.matches("[^\\s@,;\"<>]+@[^\\s@,;\"<>]+\\.[^\\s@,;\"<>.]+");}

    static String write(List<Row> rows){
        StringBuilder out=new StringBuilder("\ufeff編號,Muse 名字,登入信箱,指揮官\r\n");
        for(Row r:rows)out.append(r.id).append(',').append(cell(r.name)).append(',').append(cell(r.email)).append(',')
            .append(r.commander?"是":"").append("\r\n");
        return out.toString();
    }
    private static String cell(String s){
        // Spreadsheets run cells that start like a formula; the quote keeps them as text.
        if(!s.isEmpty() && "=+-@\t".indexOf(s.charAt(0))>=0)s="'"+s;
        return s.matches("(?s).*[,\"\r\n].*")?"\""+s.replace("\"","\"\"")+"\"":s;
    }
    static String decode(byte[] data){
        if(data.length>=2 && (data[0]&255)==0xff && (data[1]&255)==0xfe)return new String(data,2,data.length-2,StandardCharsets.UTF_16LE);
        if(data.length>=2 && (data[0]&255)==0xfe && (data[1]&255)==0xff)return new String(data,2,data.length-2,StandardCharsets.UTF_16BE);
        try{
            String s=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(data)).toString();
            return s.startsWith("\ufeff")?s.substring(1):s;
        }catch(CharacterCodingException notUtf8){return new String(data,Charset.forName("Big5"));} // Excel in Taiwan
    }
    static List<List<String>> cells(String text){
        String first=text.split("\r?\n",2)[0];
        char split=first.indexOf('\t')>=0?'\t':first.indexOf(',')<0 && first.indexOf(';')>=0?';':',';
        List<List<String>> table=new ArrayList<>();List<String> row=new ArrayList<>();
        StringBuilder cell=new StringBuilder();boolean quoted=false;
        for(int i=0;i<text.length();i++){
            char c=text.charAt(i);
            if(quoted){
                if(c!='"')cell.append(c);
                else if(i+1<text.length() && text.charAt(i+1)=='"'){cell.append('"');i++;}
                else quoted=false;
            }else if(c=='"' && cell.length()==0)quoted=true;
            else if(c==split){row.add(cell.toString().trim());cell.setLength(0);}
            else if(c=='\n' || c=='\r'){
                if(c=='\r' && i+1<text.length() && text.charAt(i+1)=='\n')i++;
                row.add(cell.toString().trim());cell.setLength(0);table.add(row);row=new ArrayList<>();
            }else cell.append(c);
        }
        if(cell.length()>0 || !row.isEmpty()){row.add(cell.toString().trim());table.add(row);}
        table.removeIf(r->{for(String s:r)if(!s.isEmpty())return false;return true;});
        return table;
    }
    static Result read(byte[] data){
        Result out=new Result();
        List<List<String>> table=cells(decode(data));
        if(table.isEmpty()){out.problems.add("檔案沒有內容");return out;}
        int id=-1,name=-1,mail=-1,boss=-1;
        List<String> head=table.get(0);
        for(int i=0;i<head.size();i++){
            String h=head.get(i).toLowerCase(Locale.ROOT).replaceAll("[\\s_-]","");
            if(h.matches(".*(密碼|密码|password|passwd|pwd|驗證碼|token|secret).*"))out.secrets=true;
            else if(id<0 && h.matches("編號|编号|序號|no\\.?|id|number|#"))id=i;
            else if(mail<0 && h.matches(".*(信箱|郵箱|邮箱|郵件|gmail|e?mail).*"))mail=i;
            else if(boss<0 && h.matches("指揮官|指挥官|commander"))boss=i;
            else if(name<0 && h.matches(".*(名字|名稱|名称|姓名|name|muse).*"))name=i;
        }
        if(name<0 && mail<0){out.problems.add("找不到「Muse 名字」或「登入信箱」欄位。第一列需要是欄位名稱。");return out;}
        Set<Integer> seen=new HashSet<>();Map<String,Integer> mails=new HashMap<>();boolean led=false;
        for(int n=1;n<table.size();n++){
            List<String> r=table.get(n);String where="第 "+(n+1)+" 列：";
            int number=n;
            if(id>=0)try{number=Integer.parseInt(at(r,id));}catch(NumberFormatException e){out.problems.add(where+"編號不是數字，已略過");continue;}
            if(number<1 || number>Batch.SIZE){out.problems.add(where+"編號超出 1–30，已略過");continue;}
            String who=plain(at(r,name)),address=plain(at(r,mail));
            if(!address.isEmpty() && !email(address)){out.problems.add(where+"信箱格式不正確，未匯入信箱");address="";}
            if(who.length()>64){who=who.substring(0,64);out.problems.add(where+"名字過長，只保留 64 字");}
            boolean lead=at(r,boss).toLowerCase(Locale.ROOT).matches("是|y|yes|true|1|v|✓");
            if(who.isEmpty() && address.isEmpty() && !lead)continue;
            if(!seen.add(number)){out.problems.add(where+"編號 "+number+" 重複，已略過");continue;}
            Integer same=address.isEmpty()?null:mails.put(address.toLowerCase(Locale.ROOT),number);
            if(same!=null)out.problems.add(where+"信箱與編號 "+same+" 相同，請確認");
            if(lead && led){out.problems.add(where+"指揮官只能有一個，沿用前面的設定");lead=false;}
            led|=lead;
            out.rows.add(new Row(number,who,address,lead));
        }
        if(out.rows.isEmpty() && out.problems.isEmpty())out.problems.add("沒有可匯入的資料");
        return out;
    }
    private static String at(List<String> r,int i){return i<0 || i>=r.size()?"":r.get(i);}
    private static String plain(String s){
        s=s.replaceAll("\\p{Cntrl}+"," ").trim();
        return s.length()>1 && s.charAt(0)=='\'' && "=+-@".indexOf(s.charAt(1))>=0?s.substring(1):s;
    }
}
