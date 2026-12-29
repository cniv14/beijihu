package cn.fuxi.mpkg;
import android.app.*;
import android.content.*;
import android.inputmethodservice.InputMethodService;
import android.view.*;
import android.widget.*;
import java.lang.reflect.*;
import java.lang.ref.WeakReference;
import de.robv.android.xposed.*;

final class Polar {
 static Method method(Class<?> c,String name,Class<?>... args)throws Exception{
    Method m=c.getDeclaredMethod(name,args);m.setAccessible(true);return m;
 }
 static WeakReference<InputMethodService> ime=new WeakReference<>(null);
 static void install(ClassLoader cl){
    try{Home.install(cl);WallMenu.install(cl);}catch(Throwable e){SkyHook.warn(e);}
    try{
      XposedBridge.hookMethod(method(cl.loadClass("com.fxliang.foxy.input.RimeInputMethodService"),"onCreateInputView"),new XC_MethodHook(){
        protected void afterHookedMethod(MethodHookParam m){
          ime=new WeakReference<>((InputMethodService)m.thisObject);
          try{Pill947.refresh((InputMethodService)m.thisObject,cl);}catch(Throwable e){SkyHook.warn(e);}
        }
      });
      XposedBridge.hookMethod(method(cl.loadClass("e31"),"n"),new XC_MethodHook(){
        protected void afterHookedMethod(MethodHookParam m){
          try{WallLayer.mount((FrameLayout)m.thisObject);}catch(Throwable e){SkyHook.warn(e);}
        }
      });
      Class<?> cap=cl.loadClass("n01");
      Field name=Home.field(cap,"A");
      XposedBridge.hookMethod(method(cap,"onTouchEvent",MotionEvent.class),new XC_MethodHook(){
        protected void beforeHookedMethod(MethodHookParam m){
          try{
            View v=(View)m.thisObject;MotionEvent e=(MotionEvent)m.args[0];
            WallLayer l=WallLayer.find(v);
            if(l==null)return;
            if(!WallLayer.safe(ime.get())){l.cancel(v);return;}
            org.json.JSONObject motion=l.selectedMotion();
            if(motion==null&&v.getAnimation() instanceof KeyMotion)v.clearAnimation();
            if(motion!=null)KeyMotion.play(v,e.getActionMasked(),motion,motion.has("keys")?String.valueOf(name.get(v)):"");
            WallLayer.feedback(v,e,ime.get());
          }catch(Throwable e){SkyHook.warn(e);}
        }
      });
    }catch(Throwable e){SkyHook.warn(e);}
 }
 static void guide(Activity a){
    try{
      ScrollView scroll=new ScrollView(a);TextView text=new TextView(a);
      text.setPadding(44,20,44,20);text.setTextIsSelectable(true);
      text.setText(WallSettings.asset("API.md"));scroll.addView(text);
      new AlertDialog.Builder(a).setTitle("开发指南").setView(scroll).setPositiveButton("完成",null).show();
    }catch(Exception e){SkyHook.warn(e);}
 }
 static void test(Activity a){
    EditText field=new EditText(a);field.setHint("在这里试打，关闭后清空");field.setSaveEnabled(false);
    AlertDialog dialog=new AlertDialog.Builder(a).setTitle("北极狐 · 试打").setView(field).setPositiveButton("完成",null).create();
    dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    dialog.show();field.requestFocus();
 }
}
