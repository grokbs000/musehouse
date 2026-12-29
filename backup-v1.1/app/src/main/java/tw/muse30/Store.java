package tw.muse30;

import android.content.SharedPreferences;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

// Prompt templates, account groups, the current draft and past runs. Everything stays in app storage.
final class Store {
    static final int KEEP=30;
    private final SharedPreferences prefs;
    private final File dir;
    Store(SharedPreferences prefs,File files){this.prefs=prefs;dir=new File(files,"runs");}

    List<JSONObject> list(String key){
        List<JSONObject> out=new ArrayList<>();
        try{
            JSONArray a=new JSONArray(prefs.getString(key,"[]"));
            for(int i=0;i<a.length();i++)if(a.optJSONObject(i)!=null)out.add(a.getJSONObject(i));
        }catch(JSONException invalid){}
        return out;
    }
    void put(String key,List<JSONObject> values){prefs.edit().putString(key,new JSONArray(values).toString()).apply();}

    JSONObject object(String key){
        try{return new JSONObject(prefs.getString(key,"{}"));}catch(JSONException invalid){return new JSONObject();}
    }
    void object(String key,JSONObject value){prefs.edit().putString(key,value.toString()).apply();}
    JSONObject draft(){return object("draft");}
    void draft(JSONObject value){object("draft",value);}

    // Newest first.
    private List<File> files(){
        File[] found=dir.listFiles((d,n)->n.matches("\\d+\\.json"));
        List<File> out=new ArrayList<>(found==null?Collections.emptyList():Arrays.asList(found));
        out.sort((a,b)->Long.compare(time(b),time(a)));
        return out;
    }
    private static long time(File f){
        try{return Long.parseLong(f.getName().replace(".json",""));}catch(NumberFormatException e){return 0;}
    }
    private JSONObject read(File f){
        try{return new JSONObject(new String(Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8));}
        catch(IOException|JSONException invalid){return null;}
    }
    boolean hasRuns(){return !files().isEmpty();}
    JSONObject latest(){
        for(File f:files()){JSONObject r=read(f);if(r!=null)return r;}
        return null;
    }
    List<JSONObject> runs(){
        List<JSONObject> out=new ArrayList<>();
        for(File f:files()){JSONObject r=read(f);if(r!=null)out.add(r);}
        return out;
    }
    boolean save(JSONObject run){
        try{
            Files.createDirectories(dir.toPath());
            // A crash while writing must not damage the last good copy.
            File part=new File(dir,"part.tmp");
            Files.write(part.toPath(),run.toString().getBytes(StandardCharsets.UTF_8));
            Files.move(part.toPath(),new File(dir,run.getLong("at")+".json").toPath(),StandardCopyOption.REPLACE_EXISTING);
            List<File> all=files();
            for(int i=KEEP;i<all.size();i++)all.get(i).delete();
            return true;
        }catch(IOException|JSONException e){return false;}
    }
    void clearRuns(){for(File f:files())f.delete();}
}
