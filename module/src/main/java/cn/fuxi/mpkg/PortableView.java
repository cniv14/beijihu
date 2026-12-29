package cn.fuxi.mpkg;

import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import java.util.*;
import org.json.*;

// Native visual only. Never pass keyboard geometry or gestures to imported code.
final class PortableView extends View {
    private final boolean preview;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box=new RectF();
    private final Rect rect=new Rect();
    private final int[] day=new int[9],night=new int[9];
    private Bitmap bitmap;
    private ThemeMedia media;
    private final ThemeMedia.Tap tap=new ThemeMedia.Tap();
    private int mask;
    private boolean active,feedback,rise,enabled;
    private int face,pressed,radius,tint,duration;
    private float x,y;
    private long pulse=-10000;
    private String request;
    PortableView(Context c,boolean sample){
        super(c);preview=sample;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setFocusable(false);setClickable(false);
    }
    boolean requestPending(){return request!=null;}
    static void refresh(WallLayer layer){
        if(layer.preview||layer.slot!=0)return;
        Context app=layer.getContext().getApplicationContext();
        String token=UUID.randomUUID().toString();
        PortableView base=layer.art;
        base.request=token;
        Handler handler=new Handler(Looper.getMainLooper());
        WallMenu.io.execute(()->{
            Bundle b=null;SharedTheme theme=null;Bitmap image=null;
            try{
                b=app.getContentResolver().call(Appearance.URI,"visual",null,null);
                if(b!=null&&b.containsKey("visual")){
                    Map<String,byte[]> assets=new HashMap<>();
                    JSONObject m=new JSONObject(b.getString("visual")),spec=m.optJSONObject("media");
                    if(spec!=null)for(String role:ThemeMedia.SLOTS)if(spec.has(role))
                        assets.put(spec.getString(role),b.getByteArray(role));
                    theme=new SharedTheme(m,b.getByteArray("image"),assets);
                    if(theme.image!=null)image=BitmapFactory.decodeByteArray(theme.image,0,theme.image.length);
                }
            }catch(Exception ignored){theme=null;}
            SharedTheme next=theme;Bitmap pixels=image;
            int flags=b==null?0:b.getInt("mask",0);
            int regions=b==null?0:b.getInt("regions",0);
            boolean allowBeat=b!=null&&b.getBoolean("panelBeat",false);
            boolean allow=b!=null&&b.getBoolean("feedback",false);
            handler.post(()->{
                if(!token.equals(base.request)||!layer.isAttachedToWindow())return;
                base.bind(next,pixels,allow);
                layer.regions(next,regions);
                PortableView keys=layer.group[1].art;
                keys.bind(next,null,allow);
                int bits=next==null||next.media==null?0:flags&next.media.approved;
                keys.mask=bits;layer.group[0].panelBeat=allowBeat;
                keys.tap.open(app,keys.media,bits,keys.media==null?0:keys.media.volume);
                for(int i=0;i<3;i++)layer.group[i].showPage(keys.media,bits);
            });
        });
    }
    void bind(SharedTheme t,Bitmap image,boolean allow){
        active=false;media=t==null?null:t.media;mask=0;bitmap=image;feedback=false;pulse=-10000;
        try{
            if(t==null)return;
            JSONObject p=t.palette(),k=t.doc.optJSONObject("keys");
            JSONArray a=p.getJSONArray("day"),b=p.optJSONArray("night");
            for(int i=0;i<9;i++){
                day[i]=SharedTheme.rgb(a.getString(i));
                night[i]=b==null?day[i]:SharedTheme.rgb(b.getString(i));
            }
            face=k==null?0:SharedTheme.rgb(k.getString("face"));
            pressed=k==null?0:SharedTheme.rgb(k.getString("pressed"));
            radius=k==null?10:k.getInt("radius");
            enabled=t.doc.has("effect");rise="rise".equals(t.doc.optString("effect"));
            duration=335;tint=0;
            for(int i=0;i<t.controls.length();i++){
                JSONObject o=t.controls.getJSONObject(i);int v=o.getInt("default");
                switch(o.getString("id")){
                    case "enabled":enabled=enabled&&v==1;break;
                    case "motion":rise=v==1;break;
                    case "duration":duration=v;break;
                    case "tint":tint=SharedTheme.rgb(o.getJSONArray("choices").getString(v));break;
                }
            }
            feedback=allow;active=true;
        }catch(Exception ignored){active=false;}finally{invalidate();}
    }
    void press(View v){
        if(active)tap.play();
        if(!active||!feedback||!(getParent() instanceof WallLayer))return;
        ViewGroup grid=(ViewGroup)getParent().getParent();
        rect.set(0,0,v.getWidth(),v.getHeight());
        grid.offsetDescendantRectToMyCoords(v,rect);
        strike(rect.centerX(),rect.centerY());
    }
    private void strike(float cx,float cy){
        x=cx;y=cy;pulse=SystemClock.uptimeMillis();invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(!preview)return false;
        if(e.getActionMasked()==0)strike(e.getX(),e.getY());
        return true;
    }
    @Override protected void onDetachedFromWindow(){
        request=null;bitmap=null;media=null;tap.close();active=false;super.onDetachedFromWindow();
    }
    @Override protected void onDraw(Canvas canvas){
        if(!active)return;
        int[] tones=(getResources().getConfiguration().uiMode&48)==32?night:day;
        float dp=getResources().getDisplayMetrics().density;
        if(preview||((WallLayer)getParent()).slot==0){
            canvas.drawColor(tones[0]);
            if(bitmap!=null){
                rect.set(0,0,getWidth(),getHeight());canvas.drawBitmap(bitmap,null,rect,null);
            }
            if(!preview)return;
        }
        long elapsed=SystemClock.uptimeMillis()-pulse;
        if(preview){
            float w=getWidth()/6f,h=getHeight()/3f;
            for(int i=0;i<18;i++){
                float left=i%6*w,top=i/6*h;
                box.set(left,top,left+w,top+h);
                cap(canvas,tones,dp,elapsed);
            }
        }else if(getParent().getParent() instanceof ViewGroup){
            ViewGroup grid=(ViewGroup)getParent().getParent();
            drawKeys(canvas,grid,grid,tones,dp,elapsed,0);
        }
        if(enabled&&elapsed<duration){
            float f=(float)elapsed/duration;
            paint.setColor(tint==0?tones[4]:tint);paint.setAlpha((int)(180*(1-f)));
            paint.setStyle(rise?Paint.Style.FILL:Paint.Style.STROKE);paint.setStrokeWidth(2*dp);
            canvas.drawCircle(x,y-(rise?40*dp*f:0),(rise?5:5+32*f)*dp,paint);
            paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);
        }
        if(elapsed<(enabled?duration:110))postInvalidateOnAnimation();
    }
    private void drawKeys(Canvas canvas,ViewGroup grid,ViewGroup parent,int[] tones,float dp,long elapsed,int depth){
        if(depth>5)return;
        for(int i=0;i<parent.getChildCount();i++){
            View v=parent.getChildAt(i);
            if(v instanceof WallLayer||v.getVisibility()!=VISIBLE)continue;
            if(v.getClass().getName().equals("n01")){
                rect.set(0,0,v.getWidth(),v.getHeight());
                grid.offsetDescendantRectToMyCoords(v,rect);
                box.set(rect);cap(canvas,tones,dp,elapsed);
            }else if(v instanceof ViewGroup)drawKeys(canvas,grid,(ViewGroup)v,tones,dp,elapsed,depth+1);
        }
    }
    private void cap(Canvas canvas,int[] tones,float dp,long elapsed){
        boolean hot=elapsed<110&&box.contains(x,y);
        box.inset(2*dp,2*dp);
        paint.setColor(hot?(pressed==0?tones[4]:pressed):(face==0?tones[1]:face));
        paint.setAlpha(hot?128:54);
        canvas.drawRoundRect(box,radius*dp,radius*dp,paint);
        paint.setColor(tones[4]);paint.setAlpha(105);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp);
        canvas.drawRoundRect(box,radius*dp,radius*dp,paint);
        paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);
        if(media!=null&&(mask&8)!=0)media.mark(canvas,box.right-dp,box.top+dp,Math.min(box.width(),box.height())*.19f,media.opacity);
    }
    void previewMask(int flags){mask=flags;invalidate();}
    void suspendMedia(){tap.close();mask=0;request=null;}
}
