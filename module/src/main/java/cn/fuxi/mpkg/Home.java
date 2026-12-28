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
     m.setResult(null);Context c=(Context)context.get(m.thisObject);
     WallMenu.open(c);
    }
  });
  XposedBridge.hookMethod(method(home.getSuperclass(),"X",screen),new XC_MethodHook(){
    protected void beforeHookedMethod(MethodHookParam m)throws Throwable{
     if(!home.isInstance(m.thisObject)||m.args[0]==null)return;
     Object list=m.args[0];Context c=(Context)context.get(list);
     String[] titles={"北极狐"};
     String[] notes={"按键动效 · 动态背景 · 开发指南"};
     for(int i=0;i<titles.length;i++){
      Object row=make.newInstance(c,null);key.invoke(row,"polar_feature_"+i);
      title.set(row,titles[i]);summary.set(row,notes[i]);rows.put(row,i);add.invoke(list,row);
     }
    }
  });
 }
}
