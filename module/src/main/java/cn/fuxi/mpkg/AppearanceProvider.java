package cn.fuxi.mpkg;

import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;

public final class AppearanceProvider extends ContentProvider {
    @Override public boolean onCreate(){return true;}
    @Override public Bundle call(String method,String arg,Bundle extras){
        if((!"appearance".equals(method)&&!"visual".equals(method))||arg!=null||extras!=null)throw new SecurityException();
        int uid=Binder.getCallingUid();
        Context c=getContext();
        PackageManager pm=c.getPackageManager();
        String[] names=pm.getPackagesForUid(uid);
        if(names==null||names.length!=1||!Appearance.HOST.equals(names[0]))throw new SecurityException();
        try{
            PackageInfo info=pm.getPackageInfo(Appearance.HOST,0);
            if(info.applicationInfo.uid==uid&&Appearance.VERSION.equals(info.versionName)){
                if("visual".equals(method))return SharedTheme.snapshot(c);
                Bundle b=Appearance.read(c).bundle();
                SharedPreferences p=SharedTheme.prefs(c);
                String id=p.getString("active","");
                b.putBoolean("panel",!id.isEmpty()&&p.contains("digest/"+id)&&p.getBoolean("panel/"+id,false));
                return b;
            }
        }catch(PackageManager.NameNotFoundException ignored){}
        throw new SecurityException();
    }
    @Override public Cursor query(Uri u,String[] p,String s,String[] a,String o){throw new SecurityException();}
    @Override public String getType(Uri u){return null;}
    @Override public Uri insert(Uri u,ContentValues v){throw new SecurityException();}
    @Override public int delete(Uri u,String s,String[] a){throw new SecurityException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new SecurityException();}
}
