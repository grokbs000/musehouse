package tw.muse30;

final class PromptText {
    static final String NAME="{名字}", NUMBER="{編號}";
    static boolean dynamic(String text){return text.contains(NAME) || text.contains(NUMBER);}
    // One pass, so a name that itself contains a token is left as typed.
    static String fill(String text,String number,String name){
        StringBuilder out=new StringBuilder();
        for(int i=0;i<text.length();){
            if(text.startsWith(NAME,i)){out.append(name);i+=NAME.length();}
            else if(text.startsWith(NUMBER,i)){out.append(number);i+=NUMBER.length();}
            else out.append(text.charAt(i++));
        }
        return out.toString();
    }
    static String clock(long millis){
        long s=Math.max(0,millis)/1000;
        return s>=3600?String.format(java.util.Locale.US,"%d:%02d:%02d",s/3600,s/60%60,s%60)
            :String.format(java.util.Locale.US,"%02d:%02d",s/60,s%60);
    }
}
