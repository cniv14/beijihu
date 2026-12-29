package cn.fuxi.mpkg;

import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.FrameLayout;
import java.lang.reflect.*;
import org.json.*;

/** Pinned view identities only. No child text inspection, gesture or candidate callbacks. */
final class Regions947 implements ViewTreeObserver.OnPreDrawListener {
    private final WallLayer anchor;
    private final View grid,strip;
    private final FrameLayout popup;
    private final Method candidates;
    private final Field bubble;
    private final int styles;
    private final int[] day,night;
    private final Accent bar=new Accent(),deck=new Accent(),menu=new Accent();

    private static final class Accent {
        private View target;
        private GradientDrawable paint;
        private int tone;
        void clear(){
            if(target!=null)target.getOverlay().remove(paint);
            target=null;paint=null;
        }
        void update(View view,int color){
            if(view==null||color==0||!view.isShown()){clear();return;}
            if(target!=view||tone!=color){
                clear();
                float dp=view.getResources().getDisplayMetrics().density;
                paint=style(dp,color);target=view;tone=color;
                view.getOverlay().add(paint);
            }
            int pad=Math.min(Math.round(view.getResources().getDisplayMetrics().density*2),
                Math.min(view.getWidth(),view.getHeight())/4);
            if(paint.getBounds().right!=view.getWidth()-pad||paint.getBounds().bottom!=view.getHeight()-pad)
                paint.setBounds(pad,pad,view.getWidth()-pad,view.getHeight()-pad);
        }
    }
    static GradientDrawable style(float dp,int color){
        GradientDrawable d=new GradientDrawable();
        d.setCornerRadius(dp*10);
        d.setColor(0x08000000|(color&0xffffff));
        d.setStroke(Math.max(1,Math.round(dp)),0x66000000|(color&0xffffff));
        return d;
    }
    static Regions947 attach(WallLayer layer,SharedTheme theme,int flags){
        if(theme==null||flags==0||layer.slot!=0||!layer.isAttachedToWindow())return null;
        try{return new Regions947(layer,theme,flags);}catch(Exception|LinkageError ignored){return null;}
    }
    private Regions947(WallLayer layer,SharedTheme theme,int flags)throws Exception{
        anchor=layer;styles=flags;
        grid=(View)layer.getParent();
        ViewParent root=grid.getParent();
        while(root instanceof View&&!root.getClass().getName().equals("dj0"))root=root.getParent();
        if(!(root instanceof FrameLayout)||!grid.getClass().getName().equals("e31")||
           Home.field(root.getClass(),"u").get(root)!=grid)throw new IllegalStateException();
        Object container=Home.field(root.getClass(),"I0").get(root);
        if(!container.getClass().getName().equals("up"))throw new IllegalStateException();
        strip=(View)Home.field(container.getClass(),"n").get(container);
        popup=(FrameLayout)Home.field(root.getClass(),"y").get(root);
        if(!strip.getClass().getName().equals("io0")||!popup.getClass().getName().equals("fd1"))
            throw new IllegalStateException();
        candidates=Polar.method(strip.getClass(),"getShowingCandidateList");
        bubble=Home.field(popup.getClass(),"k");
        JSONObject palette=theme.palette();
        day=colors(palette.getJSONArray("day"));
        night=palette.has("night")?colors(palette.getJSONArray("night")):day;
        anchor.getViewTreeObserver().addOnPreDrawListener(this);
    }
    private static int[] colors(JSONArray a)throws Exception{
        return new int[]{0,SharedTheme.rgb(a.getString(4)),SharedTheme.rgb(a.getString(6)),SharedTheme.rgb(a.getString(8))};
    }
    private void clear(){bar.clear();menu.clear();deck.clear();}
    void close(){
        ViewTreeObserver tree=anchor.getViewTreeObserver();
        if(tree.isAlive())tree.removeOnPreDrawListener(this);
        clear();
    }
    @Override public boolean onPreDraw(){
        try{
            if(!anchor.isShown()||!WallLayer.safe(Polar.ime.get())){clear();return true;}
            int[] colors=(anchor.getResources().getConfiguration().uiMode&48)==32?night:day;
            if((styles&15)!=0){
                boolean showing=Boolean.TRUE.equals(candidates.invoke(strip));
                bar.update(strip,colors[(styles>>(showing?2:0))&3]);
            }
            deck.update(grid,colors[(styles>>4)&3]);
            if((styles&192)!=0){
                View card=(View)bubble.get(popup);
                menu.update(card!=null&&card.getParent()==popup?card:null,colors[(styles>>6)&3]);
            }
        }catch(Exception|LinkageError e){close();}
        return true;
    }
}
