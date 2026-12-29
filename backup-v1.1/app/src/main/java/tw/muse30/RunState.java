package tw.muse30;

// Classifies the status text shown for a task. Unknown text always needs a manual check.
final class RunState {
    static final int IDLE=0, QUEUED=1, RUNNING=2, DONE=3, CHECK=4, PENDING=5;
    static final String LOADING="載入中", SENT="已點擊傳送，等待回覆", WAITING="等待中",
        CAPTURED="已擷取，請核對", LOADED="頁面已載入", CLICKED="已點擊，請核對結果",
        APPROVAL="Muse 等待你批准，請開啟網頁處理", STILL="尚未收到完整回覆，可稍後取回",
        COLLECTING="正在取回回覆", LIMIT="已達 Muse 用量上限";

    static int of(String status){
        if(status==null || status.isEmpty())return IDLE;
        if(status.endsWith(WAITING))return QUEUED;
        switch(status){
            case LOADING: case SENT: case COLLECTING: return RUNNING;
            case CAPTURED: case LOADED: case CLICKED: return DONE;
            case APPROVAL: case STILL: return PENDING;
            default: return CHECK;
        }
    }
    // Muse keeps working after the page closes, so anything already sent can still be collected.
    static String settle(String status,String otherwise){
        if(SENT.equals(status) || COLLECTING.equals(status))return STILL;
        int state=of(status);
        return state==IDLE || state==QUEUED || state==RUNNING?otherwise:status;
    }
    static String label(int state){
        switch(state){
            case QUEUED: return "排隊";
            case RUNNING: return "執行中";
            case DONE: return "完成";
            case CHECK: return "需查核";
            case PENDING: return "待處理";
            default: return "待命";
        }
    }
}
