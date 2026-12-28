package cn.fuxi.mpkg;

import android.content.*;
import android.graphics.*;
import android.inputmethodservice.InputMethodService;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;


final class WallLayer extends FrameLayout {
    static final String ROOT="https://polar.invalid/";
    static final String POLICY="sandbox allow-scripts; default-src 'none'; script-src https://polar.invalid 'unsafe-inline'; style-src https://polar.invalid 'unsafe-inline'; img-src https://polar.invalid data: blob:; font-src https://polar.invalid data:; base-uri 'none'; form-action 'none'; frame-src 'none'; worker-src 'none'";
    static final String BOOT="<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'><script>"+
        "window.Polar=Object.freeze({api:1,on:(n,f)=>{const h=e=>f(e.detail);window.addEventListener('polar:'+n,h);return ()=>window.removeEventListener('polar:'+n,h)}});"+
        "window.__polar=(n,d)=>window.dispatchEvent(new CustomEvent('polar:'+n,{detail:d}));</script>";
    final boolean preview;
    String id;
    WebView web;
    org.json.JSONObject motion;
    String config="{}";
    boolean ready,visible;
    int generation;
    long lastMove;
    final SharedPreferences prefs;
    final SharedPreferences.OnSharedPreferenceChangeListener listener=(p,k)->{
        if(("config_"+id).equals(k)){config=p.getString(k,"{}");emit("settings",config);return;}
        if(WallMenu.ACTIVE.equals(k)){
            if(!WallMenu.ACTIVE.equals(k))release();
            refresh();

        }
    };
    static void mount(FrameLayout grid){
        if(grid.getChildAt(0) instanceof WallLayer)return;
        grid.addView(new WallLayer(grid.getContext(),null),0,new FrameLayout.LayoutParams(-1,-1));
    }
    WallLayer(Context c,String sample){
        super(c);
        id=sample;preview=sample!=null;prefs=Home.prefs(c);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        setClipChildren(true);
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        if(!preview)prefs.registerOnSharedPreferenceChangeListener(listener);
        refresh();
    }
    @Override protected void onDetachedFromWindow(){
        prefs.unregisterOnSharedPreferenceChangeListener(listener);
        release();
        super.onDetachedFromWindow();
    }
    static boolean playing(View host){
        if(!(host instanceof ViewGroup))return false;
        View first=((ViewGroup)host).getChildAt(0);
        return first instanceof WallLayer&&((WallLayer)first).ready;
    }
    void release(){
        motion=null;
        generation++;ready=false;visible=false;
        if(web!=null){
            WebView old=web;web=null;removeView(old);old.destroy();
        }
        setBackgroundColor(Color.TRANSPARENT);
        if(getParent() instanceof View)((View)getParent()).invalidate();
    }
    void refresh(){
        if(!isAttachedToWindow())return;
        String next=preview?id:prefs.getString(WallMenu.ACTIVE,"");
        if(next.equals(id)&&web!=null)return;
        release();id=next;
        if(next.isEmpty()||next.equals("aurora"))return;
        if(!preview)config=prefs.getString("config_"+id,"{}");
        int token=generation;
        Context c=getContext().getApplicationContext();
        WallMenu.io.execute(()->{
            try{
                WallPack pack=WallMenu.load(c,next);
                String runtime=pack.files.containsKey("koi.moc3")?WallSettings.asset("live2d.js"):"";
                String model=runtime.isEmpty()?"":android.util.Base64.encodeToString(pack.files.get("koi.moc3"),android.util.Base64.NO_WRAP);
                post(()->{
                    if(token!=generation)return;
                    try{
                        String prefix=BOOT.replace("api:1,", "api:1,settings:"+config+",model:'"+model+"',");
                        pack.files.put("index.html",(prefix+"<script>"+runtime+"</script>"+pack.text("index.html")).getBytes(StandardCharsets.UTF_8));
                        start(pack);
                    }catch(Throwable e){fail(e);}
                });
            }catch(Exception e){post(()->{if(token==generation)fail(e);});}
        });
    }
    void fail(Throwable e){
        SkyHook.warn(e);release();
        if(preview)Toast.makeText(getContext(),"无法加载预览，请检查 WebView 和界面包",1).show();
        else if(id.equals(prefs.getString(WallMenu.ACTIVE,"")))prefs.edit().remove(WallMenu.ACTIVE).apply();
    }
    @SuppressWarnings("deprecation")
    void start(WallPack pack){
        org.json.JSONObject meta=WallSettings.meta(prefs,id);
        motion=meta.optJSONObject("motion");
        if(!preview)setTranslationZ("overlay".equals(meta.optString("layer"))?100:0);
        WebView w=new WebView(getContext());web=w;
        w.setBackgroundColor(0);
        w.setFocusable(false);w.setVerticalScrollBarEnabled(false);w.setHorizontalScrollBarEnabled(false);
        WebSettings s=w.getSettings();
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
        s.setBlockNetworkLoads(true);s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        s.setDomStorageEnabled(false);s.setGeolocationEnabled(false);s.setSupportMultipleWindows(true);
        s.setJavaScriptEnabled(true);
        w.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest req){
                android.net.Uri u=req.getUrl();
                String path=u.getPath();
                String k=path==null||path.isEmpty()?"":path.substring(1);
                byte[] data=pack.files.get(k);
                if(!u.toString().startsWith(ROOT)||data==null||!req.getMethod().equals("GET")||
                   (req.isForMainFrame()?!k.equals("index.html"):k.endsWith(".html"))||k.equals("layout.json"))
                    return new WebResourceResponse("text/plain","utf-8",403,"Blocked",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
                HashMap<String,String> headers=new HashMap<>();
                headers.put("Content-Security-Policy",POLICY);
                headers.put("Access-Control-Allow-Origin","*");
                headers.put("Cache-Control","no-store");
                headers.put("X-Content-Type-Options","nosniff");
                headers.put("Permissions-Policy","camera=(), microphone=(), geolocation=(), accelerometer=(), gyroscope=()");
                return new WebResourceResponse(WallPack.mime(k),null,200,"OK",headers,new ByteArrayInputStream(data));
            }
            @Override public boolean onRenderProcessGone(WebView view,RenderProcessGoneDetail d){
                if(web==view)fail(new IOException("WebView renderer lost"));
                return true;
            }
            @Override public void onPageFinished(WebView v,String url){
                if(web!=v||!url.equals(ROOT+"index.html"))return;
                ready=true;emit("settings",config);emit("ready","{preview:"+preview+"}");size();visibility();
            }
        });
        addView(w,-1,-1);
        w.loadUrl(ROOT+"index.html");
    }
    void emit(String name,String data){
        if(ready&&web!=null)web.evaluateJavascript("window.__polar&&window.__polar('"+name+"',"+data+")",null);
    }
    void size(){emit("resize","{width:"+getWidth()+",height:"+getHeight()+"}");}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);size();}
    @Override public void onVisibilityAggregated(boolean shown){
        super.onVisibilityAggregated(shown);visibility();
    }
    void visibility(){
        if(!ready)return;
        visible=isShown()&&getWindowVisibility()==VISIBLE;
        if(visible)web.onResume();
        emit("visibility","{visible:"+visible+"}");
        if(!visible)web.onPause();
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        if(!preview)return false;
        getParent().requestDisallowInterceptTouchEvent(true);
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN)emit("beat","{}");
        pointer(e,e.getX(),e.getY(),getWidth()/10f,getHeight()/4f);return true;
    }
    void pointer(MotionEvent e,float x,float y,float width,float height){
        if(!visible||getWidth()==0||getHeight()==0)return;
        int a=e.getActionMasked();
        if(a>3)return;
        if(a==2){if(e.getEventTime()-lastMove<32)return;lastMove=e.getEventTime();}
        float u=Math.max(0,Math.min(1,x/getWidth())),v=Math.max(0,Math.min(1,y/getHeight()));
        String phase=new String[]{"down","up","move","cancel"}[a];
        emit("key","{phase:'"+phase+"',x:"+u+",y:"+v+",width:"+width/getWidth()+",height:"+height/getHeight()+",pointer:"+e.getPointerId(e.getActionIndex())+"}");
        emit("touch","{phase:'"+new String[]{"down","up","move","cancel"}[a]+"',x:"+u+",y:"+v+"}");
    }
    static WallLayer find(View v){
        for(ViewParent parent=v.getParent();parent instanceof ViewGroup;parent=parent.getParent()){
            View first=((ViewGroup)parent).getChildAt(0);
            if(first instanceof WallLayer)return (WallLayer)first;
        }
        return null;
    }
    static void feedback(View key,MotionEvent e,InputMethodService ime){
        WallLayer layer=find(key);
        if(layer==null||!layer.visible||ime==null||!ime.isInputViewShown())return;
        EditorInfo info=ime.getCurrentInputEditorInfo();
        if(info==null||(info.inputType&InputType.TYPE_MASK_CLASS)!=InputType.TYPE_CLASS_TEXT||
            (info.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0)return;
        int type=info.inputType&InputType.TYPE_MASK_VARIATION;
        if(type==InputType.TYPE_TEXT_VARIATION_PASSWORD||type==InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD||
            type==InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)return;
        if(!layer.prefs.getBoolean("touch_"+layer.id,false))return;
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN)layer.emit("beat","{}");
        
        int[] src=new int[2],dst=new int[2];key.getLocationInWindow(src);layer.getLocationInWindow(dst);
        layer.pointer(e,src[0]-dst[0]+key.getWidth()*.5f,src[1]-dst[1]+key.getHeight()*.5f,key.getWidth(),key.getHeight());
    }
}
