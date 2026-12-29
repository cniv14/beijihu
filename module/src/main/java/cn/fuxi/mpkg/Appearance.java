package cn.fuxi.mpkg;

import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

final class Appearance {
    static final String HOST="com.fxliang.foxy", VERSION="0.0.1-947-g1e581047";
    static final Uri URI=Uri.parse("content://cn.fuxi.foxysky.appearance");
    static final int DEFAULT_COLOR=0xffe5e9ef;
    final boolean follow;
    final int color, radius;

    Appearance(boolean follow,int color,int radius){
        this.follow=follow;
        this.color=color | 0xff000000;
        this.radius=Math.max(0,Math.min(32,radius));
    }
    static Appearance defaults(){return new Appearance(true,DEFAULT_COLOR,24);}
    static SharedPreferences prefs(Context c){
        return c.getSharedPreferences("appearance",Context.MODE_PRIVATE);
    }
    static Appearance read(Context c){
        SharedPreferences p=prefs(c);
        return new Appearance(p.getBoolean("follow",true),p.getInt("color",DEFAULT_COLOR),p.getInt("radius",24));
    }
    void save(Context c){
        prefs(c).edit().putBoolean("follow",follow).putInt("color",color).putInt("radius",radius).apply();
    }
    Bundle bundle(){
        Bundle b=new Bundle();
        b.putBoolean("follow",follow);
        b.putInt("color",color);
        b.putInt("radius",radius);
        return b;
    }
    static Appearance from(Bundle b){
        return new Appearance(b.getBoolean("follow",true),b.getInt("color",DEFAULT_COLOR),b.getInt("radius",24));
    }
    GradientDrawable drawable(View view){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius*view.getResources().getDisplayMetrics().density);
        return d;
    }
}
