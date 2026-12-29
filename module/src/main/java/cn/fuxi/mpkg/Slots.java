package cn.fuxi.mpkg;

import android.content.SharedPreferences;
import org.json.JSONObject;

final class Slots {
    static final String[] NAMES={"background","surface","overlay"};
    static final String[] LABELS={"基层","键面","上层"};
    static int index(JSONObject meta){
        String name=meta.optString("layer","background");
        for(int i=0;i<NAMES.length;i++)if(NAMES[i].equals(name))return i;
        return -1;
    }
    static String key(int i){return "slot_"+NAMES[i];}
    static String active(SharedPreferences p,int i){
        String legacy=p.getString(WallMenu.ACTIVE,"");
        return p.getString(key(i),!legacy.isEmpty()&&index(WallSettings.meta(p,legacy))==i?legacy:"");
    }
    static void clear(SharedPreferences p,int i){
        SharedPreferences.Editor edit=p.edit();
        for(int j=0;j<NAMES.length;j++)if(i<0||j==i)edit.putString(key(j),"");
        edit.apply();
    }
}
