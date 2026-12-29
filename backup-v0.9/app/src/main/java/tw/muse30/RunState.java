package tw.muse30;

// Classifies the status text shown for a task. Unknown text always needs a manual check.
final class RunState {
    static final int IDLE=0, QUEUED=1, RUNNING=2, DONE=3, CHECK=4;
    static final String LOADING="載入中", SENT="已點擊傳送，等待回覆", WAITING="等待中",
        CAPTURED="已擷取，請核對", LOADED="頁面已載入", CLICKED="已點擊，請核對結果";

    static int of(String status){
        if(status==null || status.isEmpty())return IDLE;
        if(status.endsWith(WAITING))return QUEUED;
        switch(status){
            case LOADING: case SENT: return RUNNING;
            case CAPTURED: case LOADED: case CLICKED: return DONE;
            default: return CHECK;
        }
    }
    static String label(int state){
        switch(state){
            case QUEUED: return "排隊";
            case RUNNING: return "執行中";
            case DONE: return "完成";
            case CHECK: return "需查核";
            default: return "待命";
        }
    }
}
