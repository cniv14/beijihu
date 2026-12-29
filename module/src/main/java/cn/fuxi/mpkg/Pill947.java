package cn.fuxi.mpkg;

import android.content.*;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import java.lang.reflect.*;
import de.robv.android.xposed.*;

final class Pill947 {
    private static volatile Appearance current=Appearance.defaults();
    private static boolean installed;

    // Called on input view creation, never on touch or from the drawable factory.
    static void refresh(Context context,ClassLoader cl){
        Context app=context.getApplicationContext();
        WallMenu.io.execute(()->{
            try{
                String pkg=app.getPackageName();
                if(!Appearance.HOST.equals(pkg)||
                   !Appearance.VERSION.equals(app.getPackageManager().getPackageInfo(pkg,0).versionName))return;
                Bundle b=app.getContentResolver().call(Appearance.URI,"appearance",null,null);
                current=b==null?Appearance.defaults():Appearance.from(b);
                if(!current.follow&&!installed)install(cl);
            }catch(Throwable failure){
                current=Appearance.defaults();
                android.util.Log.w("PolarFox","Pill settings unavailable; using host appearance");
            }
        });
    }

    private static void install(ClassLoader cl)throws Exception{
        Class<?> popup=cl.loadClass("fd1");
        Method factory=Polar.method(popup,"k",float.class,int.class,cl.loadClass("os0"),View.class);
        if(popup.getSuperclass()!=FrameLayout.class||!Modifier.isStatic(factory.getModifiers())
                ||factory.getReturnType()!=Drawable.class)return;
        XposedBridge.hookMethod(factory,new XC_MethodHook(){
            @Override protected void afterHookedMethod(MethodHookParam p){
                Appearance style=current;
                if(style.follow||!(p.getResult() instanceof Drawable))return;
                try{
                    View target=(View)p.args[3];
                    if(Appearance.HOST.equals(target.getContext().getPackageName()))
                        p.setResult(style.drawable(target));
                }catch(Throwable ignored){ /* keep the original result */ }
            }
        });
        installed=true;
    }
}
