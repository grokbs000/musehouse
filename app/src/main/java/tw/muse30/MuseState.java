package tw.muse30;

// What a Muse was doing the last time its page was read.
final class MuseState {
    static final int NONE=0, IDLE=1, WORKING=2, APPROVAL=3, LIMIT=4, LOGIN=5, UNKNOWN=6, ERROR=7;
    private static final String[] LABELS={"未檢查","待命","工作中","等待批准","用量上限","未登入","無法辨識","連線失敗"};
    static String label(int s){return s<0 || s>=LABELS.length?LABELS[NONE]:LABELS[s];}
    static int of(String page){
        switch(page){
            case "idle":return IDLE;
            case "working":return WORKING;
            case "approval":return APPROVAL;
            case "limit":return LIMIT;
            case "login":return LOGIN;
            default:return UNKNOWN;
        }
    }
    // A run already shows what the account is doing, so the board does not need another visit.
    static int fromRun(String status){
        switch(status){
            case RunState.CAPTURED:return IDLE;
            case RunState.STILL:return WORKING;
            case RunState.APPROVAL:return APPROVAL;
            case RunState.LIMIT:return LIMIT;
            default:return NONE;
        }
    }
    static String waited(long since,long now){
        long m=Math.max(0,now-since)/60000;
        return m<1?"不到 1 分鐘":m<60?m+" 分鐘":m<1440?m/60+" 小時":m/1440+" 天";
    }
    static String ago(long then,long now){
        long m=Math.max(0,now-then)/60000;
        return m<1?"剛剛":m<60?m+" 分鐘前":m<1440?m/60+" 小時前":m/1440+" 天前";
    }
}
