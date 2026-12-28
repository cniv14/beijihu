package cn.fuxi.mpkg;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import java.lang.reflect.*;
import java.util.*;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class SkyHook implements IXposedHookLoadPackage, IXposedHookZygoteInit {
 static String apk; public void initZygote(StartupParam p){apk=p.modulePath;}
 static final String MODULE="cn.fuxi.foxysky",FOXY="com.fxliang.foxy";
 static void warn(Throwable e){android.util.Log.w("PolarFox","Module",e);}
 public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p){if(FOXY.equals(p.packageName))Polar.install(p.classLoader);}
}