package cn.fuxi.mpkg;
import android.content.*;
import android.app.AlertDialog;
import android.view.*;
import android.widget.*;
import java.lang.reflect.*;
import java.util.*;
import de.robv.android.xposed.*;
import static cn.fuxi.mpkg.Polar.method;

final class Home {
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("polar_features",0);}
 static Field field(Class<?> t,String n)throws Exception{Field f=t.getDeclaredField(n);f.setAccessible(true);return f;}
 static final Map<Object,Integer> rows=new WeakHashMap<>();
 static void install(ClassLoader cl)throws Exception{
  Class<?> home=cl.loadClass("com.fxliang.foxy.ui.settings.SettingsHomeFragment");
  Class<?> screen=cl.loadClass("androidx.preference.PreferenceScreen");
  Class<?> pref=cl.loadClass("androidx.preference.Preference");
  Field context=field(pref,"e"),title=field(pref,"l"),summary=field(pref,"m");
  Constructor<?> make=pref.getDeclaredConstructor(Context.class,android.util.AttributeSet.class);make.setAccessible(true);
  Method key=method(pref,"A",String.class),add=method(screen.getSuperclass(),"J",pref);
  XposedBridge.hookMethod(method(pref,"s",View.class),new XC_MethodHook(){
    protected void beforeHookedMethod(MethodHookParam m)throws Throwable{
     Integer which=rows.get(m.thisObject);if(which==null)return;
     Context c=(Context)context.get(m.thisObject);
     if(which==1){
      try{
       c.startActivity(new Intent().setClassName(SkyHook.MODULE,"cn.fuxi.mpkg.SettingsActivity")
           .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
       m.setResult(null);
      }catch(RuntimeException ignored){} // Keep the original action when unavailable.
      return;
     }
     m.setResult(null);
     WallMenu.open(c);
    }
  });
  XposedBridge.hookMethod(method(home.getSuperclass(),"X",screen),new XC_MethodHook(){
    protected void beforeHookedMethod(MethodHookParam m)throws Throwable{
     if(!home.isInstance(m.thisObject)||m.args[0]==null)return;
     Object list=m.args[0];Context c=(Context)context.get(list);
     String[] titles={"北极狐"};
     String[] notes={"分层动效 · 触碰反馈 · 本地音效"};
     for(int i=0;i<titles.length;i++){
      Object row=make.newInstance(c,null);key.invoke(row,"polar_feature_"+i);
      title.set(row,titles[i]);summary.set(row,notes[i]);rows.put(row,i);add.invoke(list,row);
     }
    }
  });
  // 947 SettingsHomeFragment.Y creates exactly one preference with these two resources.
  try{
   Field children=field(screen.getSuperclass(),"U");
   XposedBridge.hookMethod(method(home,"Y",screen,int.class,int.class,int.class,int.class),new XC_MethodHook(){
    protected void afterHookedMethod(MethodHookParam m){
     try{
      if(!Integer.valueOf(2131821480).equals(m.args[1])||!Integer.valueOf(2131821481).equals(m.args[2]))return;
      Context c=(Context)context.get(m.args[0]);
      if(!Appearance.VERSION.equals(c.getPackageManager().getPackageInfo(Appearance.HOST,0).versionName))return;
      android.os.Bundle state=c.getContentResolver().call(Appearance.URI,"appearance",null,null);
      if(state==null||!state.getBoolean("panel"))return;
      for(Object row:(List<?>)children.get(m.args[0])){
       if(!c.getString((Integer)m.args[1]).equals(title.get(row))||!c.getString((Integer)m.args[2]).equals(summary.get(row)))continue;
       rows.put(row,1);
       title.set(row,"北极狐 · H5 外观");
       summary.set(row,"主题配置与原生界面恢复");
       break;
      }
     }catch(Exception ignored){}
    }
   });
  }catch(Exception ignored){}
 }
}
