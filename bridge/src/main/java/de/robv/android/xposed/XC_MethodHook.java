package de.robv.android.xposed;
public abstract class XC_MethodHook {public class Unhook{} public static class MethodHookParam{public Object thisObject; public Object[] args;public native Object getResult(); public native void setResult(Object o);}protected void afterHookedMethod(MethodHookParam p)throws Throwable{} protected void beforeHookedMethod(MethodHookParam p)throws Throwable{}}
