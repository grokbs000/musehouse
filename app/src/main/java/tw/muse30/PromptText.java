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
    static final String GUARD="寄信、付款、訂購、發文、刪除或更改設定前，先停下來問我。無法確認的內容請標註「未確認」。";
    // Added to work sent by the commander, so one approval does not hold up everything else.
    static final String KEEP_GOING="遇到需要我批准的步驟，先準備好內容並記在「待批准」清單，跳過它繼續做其他部分，不要停下來等。最後列出已完成、待批准、無法完成的項目。不要付款、購買或刪除資料。";
    // Muse acts on the user's behalf, so these requests happen once per selected account.
    private static final java.util.regex.Pattern ACTS=java.util.regex.Pattern.compile(
        "寄(信|出|送|給)|回信|付款|購買|下單|訂購|訂位|預訂|預約|發文|發布|貼文|刪除|取消訂閱|轉帳|打電話|"+
        "\\b(send|e-?mail|buy|purchase|pay|order|book|post|publish|delete|unsubscribe|transfer|call)\\b",
        java.util.regex.Pattern.CASE_INSENSITIVE);
    static boolean acts(String text){return ACTS.matcher(text.replace(GUARD,"")).find();}
    // Outcome, material, limits and stopping point: the four parts Muse needs for a task.
    static final String[][] STARTERS={
        {"每日簡報","整理我今天的行程和重要信件。\n輸出：三個重點、需要我回覆的事項、今天最該先做的一件事。\n只讀取資料，不要寄信或更改行程。"},
        {"競品比較","比較 [產品類別] 的四個主要競品。\n使用近期的第一手資料，附上來源連結。\n輸出：表格，欄位為定位、價格、目標客群、差異。\n無法查證的內容標註「未確認」。"},
        {"週報","依「完成、進行中、風險」三段整理本週進度。\n資料來源：[文件或專案名稱]。\n每段最多五點。資料不足時先列出缺少什麼，不要自行推測。"},
        {"資料蒐集","找出關於 [主題] 的五個可靠來源。\n每個來源附標題、連結、日期和一句重點。\n只查公開網頁，不要登入、購買或填寫表單。"},
        {"草稿不送出","為 [對象] 擬一封關於 [主題] 的信。\n語氣：[正式或輕鬆]，200 字以內。\n只給我草稿，不要寄出。"}
    };
    static String clock(long millis){
        long s=Math.max(0,millis)/1000;
        return s>=3600?String.format(java.util.Locale.US,"%d:%02d:%02d",s/3600,s/60%60,s%60)
            :String.format(java.util.Locale.US,"%02d:%02d",s/60,s%60);
    }
}
