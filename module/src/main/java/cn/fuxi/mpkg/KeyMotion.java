package cn.fuxi.mpkg;
import android.view.*;
import android.view.animation.*;
import android.graphics.Matrix;
import org.json.*;
import java.util.Locale;

// Android's drawing transform keeps hit testing and the original touch stream intact.
final class KeyMotion extends Animation {
 static final String[] props={"sx","sy","dx","dy","rotate","skewX","skewY","alpha"};
 static final float[] rest={1,1,0,0,0,0,0,1};
 static final float[] lo={.2f,.2f,-1,-1,-360,-55,-55,0},hi={2,2,1,1,360,55,55,1};
 final float[][] frames;
 final float[] times;
 final String[] ease;
 final float[] current=rest.clone();
 final float w,h,px,py;
 static float clamp(JSONObject o,String key,float value,float min,float max){
   double n=o.optDouble(key,value);
   return Double.isFinite(n)?(float)Math.max(min,Math.min(max,n)):value;
 }
 KeyMotion(View v,JSONArray list,float[] start,boolean finish,JSONObject config)throws JSONException{
   w=v.getWidth();h=v.getHeight();px=w*clamp(config,"pivotX",.5f,0,1);py=h*clamp(config,"pivotY",.5f,0,1);
   int n=Math.min(32,list==null?0:list.length());
   frames=new float[n+1+(finish?1:0)][];times=new float[frames.length];ease=new String[frames.length];
   frames[0]=start.clone();System.arraycopy(start,0,current,0,8);
   for(int i=1;i<=n;i++){
     JSONObject o=list.getJSONObject(i-1);
     frames[i]=frames[i-1].clone();
     times[i]=times[i-1]+clamp(o,"ms",90,8,1200);
     ease[i]=o.optString("ease","out");
     for(int j=0;j<8;j++)frames[i][j]=clamp(o,props[j],frames[i][j],lo[j],hi[j]);
   }
   if(finish){frames[n+1]=rest;times[n+1]=times[n]+clamp(config,"reset",75,8,600);ease[n+1]="out";}
   setDuration((long)times[frames.length-1]);setFillAfter(!finish);setInterpolator(new LinearInterpolator());
 }
 protected void applyTransformation(float f,Transformation out){
   if(frames.length<2)return;
   float t=f*times[times.length-1];int i=1;
   while(i<times.length-1&&times[i]<t)i++;
   float r=(t-times[i-1])/(times[i]-times[i-1]);
   switch(ease[i]){
    case "linear":break;
    case "in":r*=r;break;
    case "smooth":r=r*r*(3-2*r);break;
    default:r=1-(1-r)*(1-r);
   }
   for(int j=0;j<8;j++)current[j]=frames[i-1][j]+r*(frames[i][j]-frames[i-1][j]);
   Matrix m=out.getMatrix();m.setScale(current[0],current[1],px,py);
   m.postSkew((float)Math.tan(Math.toRadians(current[5])),(float)Math.tan(Math.toRadians(current[6])),px,py);
   m.postRotate(current[4],px,py);m.postTranslate(current[2]*w,current[3]*h);out.setAlpha(current[7]);
 }
 static void play(View v,int action,JSONObject base,String label)throws JSONException{
    if(action!=0&&action!=1&&action!=3)return;
    Animation old=v.getAnimation();
    KeyMotion last=old instanceof KeyMotion?(KeyMotion)old:null;
    if(base==null){if(last!=null)v.clearAnimation();return;}
    JSONObject keys=base.optJSONObject("keys");
    JSONObject override=keys==null?null:keys.optJSONObject(label.toLowerCase(Locale.ROOT));
    final JSONObject cfg=override==null?base:override;
    boolean down=action==0;
    JSONArray seq=cfg.optJSONArray(down?"down":action==1?"up":"cancel");
    if(!down&&last==null&&seq==null)return;
    if(down&&seq==null&&cfg.optJSONArray("hold")==null)return;
    KeyMotion anim=new KeyMotion(v,seq,last==null?rest:last.current,!down,cfg);
    v.startAnimation(anim);
    JSONArray hold=cfg.optJSONArray("hold");
    if(down&&hold!=null&&hold.length()>0)v.postDelayed(()->{
       if(v.getAnimation()!=anim||!v.isAttachedToWindow())return;
       try{
         KeyMotion loop=new KeyMotion(v,hold,anim.current,false,cfg);
         loop.setRepeatMode(REVERSE);loop.setRepeatCount(INFINITE);v.startAnimation(loop);
       }catch(JSONException ignored){v.clearAnimation();}
    },anim.getDuration()+(long)clamp(cfg,"delay",160,0,1500));
 }
}
