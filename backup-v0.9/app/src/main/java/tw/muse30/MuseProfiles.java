package tw.muse30;

import android.content.SharedPreferences;
import org.json.JSONObject;

final class MuseProfiles {
    private final SharedPreferences prefs;
    MuseProfiles(SharedPreferences prefs){ this.prefs=prefs; }

    String get(int id,String field){return prefs.getString(id+"."+field,"");}

    String name(int id){
        String alias=get(id,"alias");
        if(!alias.isEmpty())return alias;
        String value=get(id,"name");
        return value.isEmpty()?"未命名":value;
    }

    void edit(int id,String alias){
        prefs.edit().putString(id+".alias",alias.trim()).apply();
    }
    boolean record(int id,String raw){
        if(raw==null || raw.length()>2048)return false;
        try {
            String name=new JSONObject(raw).getString("name").trim();
            if(name.isEmpty() || name.length()>64 || name.contains("@") || name.equals(get(id,"name")))return false;
            prefs.edit().putString(id+".name",name).apply();
            return true;
        } catch(org.json.JSONException invalid){return false;}
    }
}
