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
    static final String POLICY="sandbox allow-scripts; connect-src 'none'; media-src 'none'; object-src 'none'; default-src 'none'; script-src https://polar.invalid 'unsafe-inline'; style-src https://polar.invalid 'unsafe-inline'; img-src https://polar.invalid data: blob:; font-src https://polar.invalid data:; base-uri 'none'; form-action 'none'; frame-src 'none'; worker-src 'none'";
    static final String BOOT="<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'><script>"+
        "for(const k of ['RTCPeerConnection','webkitRTCPeerConnection','RTCDataChannel','WebTransport','WebSocket','BroadcastChannel','AudioContext','webkitAudioContext'])"+
        "Object.defineProperty(window,k,{value:undefined,writable:false,configurable:false});"+
        "window.Polar=Object.freeze({api:1,on:(n,f)=>{const h=e=>f(e.detail);window.addEventListener('polar:'+n,h);return ()=>window.removeEventListener('polar:'+n,h)}});"+
        "window.__polar=(n,d)=>window.dispatchEvent(new CustomEvent('polar:'+n,{detail:d}));</script>";
    final boolean preview;
    String id;
    WebView web;
    org.json.JSONObject motion;
    String config="{}";
    boolean ready,visible,panelBeat;
    final Runnable deadline=()->{if(web!=null&&!ready)fail(new IOException("离线页面加载超时"));};
    int generation;
    long lastMove;
    final SharedPreferences prefs;
    final int slot;
    final PortableView art;
    private Regions947 regions;
    void regions(SharedTheme theme,int flags){
        if(regions!=null)regions.close();
        regions=Regions947.attach(this,theme,flags);
    }
    private View pageLayer;
    private final Map<View,android.graphics.drawable.Drawable> savedFaces=new IdentityHashMap<>();
    private static final class EmptyFace extends android.graphics.drawable.ColorDrawable {
        EmptyFace(){super(0);}
    }
    private void restoreFaces(){
        for(Map.Entry<View,android.graphics.drawable.Drawable> e:savedFaces.entrySet()){
            View key=e.getKey();
            if(key.getBackground() instanceof EmptyFace)key.setBackground(e.getValue());
        }
        savedFaces.clear();
    }
    private boolean guarded,waitingForSafe;
    private final Runnable renew=()->{
        if(guarded&&isAttachedToWindow()&&isShown())PortableView.refresh(this);
    };
    private final ViewTreeObserver.OnPreDrawListener guard=()->{
        if(!isShown()||!safe(Polar.ime.get())){
            waitingForSafe=true;
            restoreFaces();
            if(pageLayer!=null)pageLayer.setVisibility(INVISIBLE);
        }else if(waitingForSafe){
            // Fetch fresh grants before re-enabling. Never revive a stale WebView.
            waitingForSafe=false;
            removeCallbacks(renew);post(renew);
        }
        return true;
    };
    void showPage(ThemeMedia media,int mask){
        if(guarded){
            guarded=false;waitingForSafe=false;removeCallbacks(renew);
            ViewTreeObserver tree=getViewTreeObserver();
            if(tree.isAlive())tree.removeOnPreDrawListener(guard);
        }
        if(pageLayer!=null){
            removeView(pageLayer);pageLayer=null;restoreFaces();
        }
        if(media==null)return;
        if(slot==0&&media.panel()&&(mask&media.approved&1)!=0&&getParent() instanceof ViewGroup){
            guarded=true;
            getViewTreeObserver().addOnPreDrawListener(guard);
            if(!isShown()||!safe(Polar.ime.get())){waitingForSafe=true;return;}
            pageLayer=new PolarPanel(getContext(),media,(ViewGroup)getParent(),(ready,keys)->{
                restoreFaces();
                if(!ready||!safe(Polar.ime.get())||pageLayer==null||pageLayer.getVisibility()!=VISIBLE)return;
                for(View key:keys){
                    if(!key.getClass().getName().equals("n01"))continue;
                    savedFaces.put(key,key.getBackground());
                    key.setBackground(new EmptyFace());
                }
            });
        }else pageLayer=media.layer(getContext(),slot,mask,media.opacity);
        if(pageLayer!=null)addView(pageLayer,-1,-1);
    }
    LocalSounds sounds;
    WallLayer[] group;
    float startX,startY;
    boolean tracking;
    String lastCaps;
    final SharedPreferences.OnSharedPreferenceChangeListener listener=this::changed;
    final Runnable reload=this::refresh;
    void changed(SharedPreferences p,String k){
        if(k==null||Slots.key(slot).equals(k)||WallMenu.ACTIVE.equals(k)){
            if(!Slots.active(p,slot).equals(id))scheduleReload();
            return;
        }
        if(("config_"+id).equals(k)){config=p.getString(k,"{}");emit("settings",config);}
        if(("alpha_"+id).equals(k))opacity();
        if(!id.isEmpty()&&(("audio_"+id).equals(k)||("touch_"+id).equals(k)||("beat_"+id).equals(k))){
            scheduleReload();
        }
    }
    void scheduleReload(){
        // Stop the old page now, then load once after all preference callbacks.
        release();
        removeCallbacks(reload);
        post(reload);
    }
    static boolean compatible(Context c){
        try{
            return SkyHook.FOXY.equals(c.getPackageName())&&SettingsActivity.VERSION.equals(
                c.getPackageManager().getPackageInfo(SkyHook.FOXY,0).versionName);
        }catch(Exception ignored){return false;}
    }
    static void mount(FrameLayout grid){
        if(grid.getChildAt(0) instanceof WallLayer||!compatible(grid.getContext()))return;
        WallLayer[] layers=new WallLayer[3];
        for(int i=0;i<3;i++){
            layers[i]=new WallLayer(grid.getContext(),null,i);
            layers[i].group=layers;
        }
        for(int i=0;i<3;i++)grid.addView(layers[i],i,new FrameLayout.LayoutParams(-1,-1));
    }
    WallLayer(Context c,String sample){
        this(c,sample,Slots.index(WallSettings.meta(Home.prefs(c),sample)));
    }
    WallLayer(Context c,String sample,int index){
        super(c);
        slot=index;id=sample;preview=sample!=null;prefs=Home.prefs(c);
        art=!preview&&slot<2?new PortableView(c,false):null;
        if(art!=null)addView(art,-1,-1);
        if(!preview)setTranslationZ(slot==2?100:slot==1?50:0);
        setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        setClipChildren(true);
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        if(!preview)prefs.registerOnSharedPreferenceChangeListener(listener);
        if(slot==0&&!preview)post(()->{if(isAttachedToWindow()&&art.requestPending()==false)PortableView.refresh(this);});
        refresh();
    }
    @Override protected void onDetachedFromWindow(){
        regions(null,0);
        showPage(null,0);
        removeCallbacks(reload);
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
        removeCallbacks(deadline);tracking=false;lastCaps=null;
        if(sounds!=null){sounds.close();sounds=null;}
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
        String next=preview?id:Slots.active(prefs,slot);
        if(next.equals(id)&&web!=null)return;
        release();id=next;
        if(next.isEmpty()||next.equals("aurora"))return;
        if(!preview)config=prefs.getString("config_"+id,"{}");
        opacity();
        boolean soundEnabled=!preview&&prefs.getBoolean("audio_"+id,false);
        int token=generation;
        android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
        Context c=getContext().getApplicationContext();
        WallMenu.io.execute(()->{
            try{
                WallPack pack=WallMenu.load(c,next);
                String runtime=pack.files.containsKey("koi.moc3")?WallSettings.asset("live2d.js"):"";
                String model=runtime.isEmpty()?"":android.util.Base64.encodeToString(pack.files.get("koi.moc3"),android.util.Base64.NO_WRAP);
                LocalSounds bank=soundEnabled?LocalSounds.load(c,pack,WallSettings.meta(prefs,next)):null;
                main.post(()->{
                    if(token!=generation||!isAttachedToWindow()){if(bank!=null)bank.close();return;}
                    sounds=bank;
                    try{
                        String prefix=BOOT.replace("api:1,", "api:1,settings:"+config+",model:'"+model+"',");
                        pack.files.put("index.html",(prefix+"<script>"+runtime+"</script>"+pack.text("index.html")).getBytes(StandardCharsets.UTF_8));
                        start(pack);
                    }catch(Throwable e){fail(e);}
                });
            }catch(Exception e){main.post(()->{if(token==generation)fail(e);});}
        });
    }
    void fail(Throwable e){
        SkyHook.warn(e);release();
        if(preview)Toast.makeText(getContext(),"无法加载预览，请检查 WebView 和界面包",Toast.LENGTH_LONG).show();
        else if(id.equals(Slots.active(prefs,slot)))Slots.clear(prefs,slot);
    }
    @SuppressWarnings("deprecation")
    void start(WallPack pack){
        org.json.JSONObject meta=WallSettings.meta(prefs,id);
        motion=meta.optJSONObject("motion");

        WebView w=new WebView(getContext());web=w;opacity();
        w.setBackgroundColor(0);
        w.setLongClickable(false);
        w.setSoundEffectsEnabled(false);
        w.setDownloadListener((url,agent,disposition,type,size)->{});
        w.setWebChromeClient(new WebChromeClient(){
            @Override public void onPermissionRequest(PermissionRequest r){r.deny();}
            @Override public boolean onCreateWindow(WebView v,boolean dialog,boolean gesture,android.os.Message msg){return false;}
            @Override public boolean onJsAlert(WebView v,String u,String m,JsResult r){r.cancel();return true;}
            @Override public boolean onJsConfirm(WebView v,String u,String m,JsResult r){r.cancel();return true;}
            @Override public boolean onJsPrompt(WebView v,String u,String m,String d,JsPromptResult r){r.cancel();return true;}
        });
        w.setFocusable(false);w.setVerticalScrollBarEnabled(false);w.setHorizontalScrollBarEnabled(false);
        WebSettings s=w.getSettings();
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
        s.setBlockNetworkLoads(true);s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        s.setDomStorageEnabled(false);s.setGeolocationEnabled(false);s.setSupportMultipleWindows(true);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setJavaScriptEnabled(true);
        w.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest req){
                android.net.Uri u=req.getUrl();
                String path=u.getPath();
                String k=path==null||path.isEmpty()?"":path.substring(1);
                byte[] data=pack.files.get(k);
                if(!u.toString().equals(ROOT+k)||k.equals("wallpaper.json")||data==null||k.endsWith(".wav")||!req.getMethod().equals("GET")||
                   (req.isForMainFrame()?!k.equals("index.html"):k.endsWith(".html"))||k.equals("layout.json"))
                    return new WebResourceResponse("text/plain","utf-8",403,"Blocked",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
                HashMap<String,String> headers=new HashMap<>();
                headers.put("Content-Security-Policy",POLICY);
                headers.put("Referrer-Policy","no-referrer");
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
                removeCallbacks(deadline);ready=true;emit("settings",config);emit("ready","{preview:"+preview+",layer:'"+Slots.NAMES[slot]+"'}");size();visibility();
            }
        });
        addView(w,-1,-1);
        postDelayed(deadline,12000);w.loadUrl(ROOT+"index.html");
    }
    void emit(String name,String data){
        if(ready&&web!=null)web.evaluateJavascript("window.__polar&&window.__polar('"+name+"',"+data+")",null);
    }
    // Presentation only: no labels, codes, paths, view IDs or activation state.
    void caps(){
        if(!isAttachedToWindow()||preview||slot!=1||!visible||!ready||getWidth()==0||getHeight()==0||
                !prefs.getBoolean("touch_"+id,false)||!safe(Polar.ime.get())||
                !(getParent() instanceof ViewGroup))return;
        ViewGroup grid=(ViewGroup)getParent();
        StringBuilder rects=new StringBuilder();
        try{collect(grid,grid,rects,0);}catch(RuntimeException ignored){return;}
        String data="{rects:["+rects+"]}";
        if(!data.equals(lastCaps)){lastCaps=data;emit("caps",data);}
    }
    void collect(ViewGroup grid,ViewGroup node,StringBuilder out,int depth){
        if(depth>5||out.length()>24000)return;
        for(int i=0;i<node.getChildCount()&&out.length()<24000;i++){
            View v=node.getChildAt(i);
            if(v instanceof WallLayer||v.getVisibility()!=VISIBLE)continue;
            if("n01".equals(v.getClass().getName())){
                Rect r=new Rect(0,0,v.getWidth(),v.getHeight());
                grid.offsetDescendantRectToMyCoords(v,r);
                if(!r.intersect(0,0,getWidth(),getHeight()))continue;
                if(out.length()>0)out.append(',');
                out.append("{x:").append((float)r.left/getWidth()).append(",y:").append((float)r.top/getHeight())
                    .append(",w:").append((float)r.width()/getWidth()).append(",h:").append((float)r.height()/getHeight()).append('}');
            }else if(v instanceof ViewGroup)collect(grid,(ViewGroup)v,out,depth+1);
        }
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        super.onLayout(changed,l,t,r,b);
        if(slot==1&&!preview&&ready)post(this::caps);
    }
    void opacity(){
        if(web!=null)web.setAlpha(preview?1f:Math.max(0,Math.min(100,prefs.getInt("alpha_"+id,100)))/100f);
    }
    void size(){
        emit("resize","{width:"+getWidth()+",height:"+getHeight()+"}");
        emit("layout","{landscape:"+(getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE)+"}");
        emit("theme","{dark:"+((getResources().getConfiguration().uiMode&48)==32)+"}");
    }
    @Override protected void onConfigurationChanged(android.content.res.Configuration c){
        super.onConfigurationChanged(c);size();
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);size();}
    @Override public void onVisibilityAggregated(boolean shown){
        super.onVisibilityAggregated(shown);visibility();
        if(shown&&group!=null)PortableView.refresh(this);
        if(!shown&&art!=null){
            art.suspendMedia();
            if(slot==0)regions(null,0);
            if(guarded){
                restoreFaces();
                View previous=pageLayer;
                if(previous!=null){
                    previous.setVisibility(INVISIBLE);
                    post(()->{if(pageLayer==previous&&!isShown())showPage(null,0);});
                }
            }
        }
    }
    void visibility(){
        if(!ready)return;
        visible=isShown()&&getWindowVisibility()==VISIBLE;
        if(visible){web.onResume();if(slot==1&&!preview)post(this::caps);}
        emit("visibility","{visible:"+visible+"}");
        if(!visible){
            tracking=false;lastCaps=null;
            if(sounds!=null)sounds.pause();
            web.onPause();
        }
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        if(!preview)return false;
        getParent().requestDisallowInterceptTouchEvent(true);
        gesture(e,true,false);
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
    static boolean safe(InputMethodService ime){
        try{return allowed(ime);}catch(RuntimeException ignored){return false;}
    }
    private static boolean allowed(InputMethodService ime){
        if(ime==null||!ime.isInputViewShown())return false;
        EditorInfo info=ime.getCurrentInputEditorInfo();
        if(info==null||(info.inputType&InputType.TYPE_MASK_CLASS)!=InputType.TYPE_CLASS_TEXT||
           (info.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0)return false;
        int type=info.inputType&InputType.TYPE_MASK_VARIATION;
        return type!=InputType.TYPE_TEXT_VARIATION_PASSWORD&&type!=InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD&&
            type!=InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
    }
    org.json.JSONObject selectedMotion(){
        if(group[1].visible&&group[1].motion!=null)return group[1].motion;
        if(group[2].visible&&group[2].motion!=null)return group[2].motion;
        return visible?motion:null;
    }
    void cancel(View key){
        if(key.getAnimation() instanceof KeyMotion)key.clearAnimation();
        for(WallLayer layer:group)layer.tracking=false;
    }
    static void feedback(View key,MotionEvent e,InputMethodService ime){
        WallLayer root=find(key);
        if(root==null||root.group==null||!safe(ime))return;
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
            root.group[1].art.press(key);
            WallLayer base=root.group[0];
            if(base.panelBeat&&base.pageLayer instanceof PolarPanel)((PolarPanel)base.pageLayer).beat();
        }
        for(WallLayer layer:root.group){
            if(!layer.visible)continue;
            boolean coords=layer.prefs.getBoolean("touch_"+layer.id,false);
            boolean events=coords||layer.prefs.getBoolean("beat_"+layer.id,false);
            boolean audio=layer.sounds!=null&&layer.prefs.getBoolean("audio_"+layer.id,false);
            if(events||audio)layer.gesture(e,events,audio);
            if(!coords)continue;
            if(layer.slot==1&&layer.lastCaps==null)layer.caps();
            int[] src=new int[2],dst=new int[2];
            key.getLocationInWindow(src);layer.getLocationInWindow(dst);
            layer.pointer(e,src[0]-dst[0]+key.getWidth()*.5f,src[1]-dst[1]+key.getHeight()*.5f,key.getWidth(),key.getHeight());
        }
    }
    void gesture(MotionEvent e,boolean events,boolean audio){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            tracking=true;startX=e.getRawX();startY=e.getRawY();
            if(events)emit("beat","{}");
            signal("down",events,audio);
        }else if(tracking&&action==MotionEvent.ACTION_CANCEL){
            tracking=false;signal("cancel",events,audio);
        }else if(tracking&&action==MotionEvent.ACTION_UP){
            tracking=false;
            float dx=e.getRawX()-startX,dy=e.getRawY()-startY;
            String result;
            if(Math.max(Math.abs(dx),Math.abs(dy))>ViewConfiguration.get(getContext()).getScaledTouchSlop()*2)
                result=Math.abs(dx)>Math.abs(dy)?(dx>0?"right":"left"):(dy>0?"downward":"upward");
            else result=e.getEventTime()-e.getDownTime()>=ViewConfiguration.getLongPressTimeout()?"long":"click";
            signal(result,events,audio);
            signal("up",events,audio);
        }
    }
    void signal(String action,boolean events,boolean audio){
        if(events)emit("gesture","{action:'"+action+"'}");
        if(audio)sounds.play(action,prefs.getInt("volume_"+id,35));
    }
}
