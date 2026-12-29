package cn.fuxi.mpkg;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.*;

public final class SettingsActivity extends Activity {
    static final String HOST="com.fxliang.foxy", VERSION="0.0.1-947-g1e581047";
    static final String OPEN="cn.fuxi.foxysky.OPEN";
    private LinearLayout box;
    private boolean compatible;

    private void label(String text,int size){
        TextView t=new TextView(this);
        t.setText(text);t.setTextSize(size);
        t.setPadding(0,size,0,size);
        box.addView(t);
    }
    private void action(String text,String slot){
        Button b=new Button(this);
        b.setText(text);b.setEnabled(compatible);
        b.setOnClickListener(v->{
            try{
                Intent i=new Intent(Intent.ACTION_MAIN).setClassName(HOST,HOST+".ui.MainActivity");
                startActivity(i.putExtra(OPEN,slot));
            }catch(RuntimeException e){Toast.makeText(this,"请从小狐狸设置 → 北极狐进入",1).show();}
        });
        box.addView(b);
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            return i;
        });
        box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p=(int)(22*getResources().getDisplayMetrics().density);
        box.setPadding(p,p,p,p);
        scroll.addView(box);setContentView(scroll);
        label("北极狐",28);
        String version;
        try{version=getPackageManager().getPackageInfo(HOST,0).versionName;}
        catch(PackageManager.NameNotFoundException e){version="未检测到小狐狸";}
        compatible=VERSION.equals(version);
        label((compatible?"版本匹配 · ":"暂不适配 · ")+version,16);
        label("适配 "+VERSION+"。在 LSPosed 确认启用并仅勾选小狐狸，首次启用后重启小狐狸。",14);
        label("键盘图层",21);
        action("全部动效包 · 导入与管理","all");
        action("基层 · 键盘背景","background");
        action("键面 · 按键形变与音效","surface");
        action("上层 · 透明前景","overlay");
        label("打开小狐狸内的本地管理页。每层可单独替换或停用；选包后可调透明度、音量和反馈权限。未自动打开时，请从小狐狸设置 → 北极狐进入。",15);
        label("长按菜单",20);
        Button pill=new Button(this);
        pill.setText("药丸背景 · 跟随工具栏或独立设置");
        pill.setOnClickListener(v->startActivity(new Intent(this,PillActivity.class)));
        box.addView(pill);
        label("隐私与反馈",20);
        label("仅导入可信离线包。节奏和坐标可能暴露输入。新包默认关闭实键反馈和音效；停用全部图层可恢复原外观。",15);
    }
}
