package cn.fuxi.mpkg;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public final class PillActivity extends Activity {
    private LinearLayout body, independent;
    private TextView preview, caption;
    private Switch follow;
    private EditText color;
    private SeekBar radius;
    private Button undo;
    private Appearance previous;

    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size){
        TextView t=new TextView(this);
        t.setTextSize(size);
        t.setText(value);
        t.setPadding(0,dp(size>16?18:6),0,dp(6));
        body.addView(t);
        return t;
    }
    private Button button(String title,View.OnClickListener listener){
        Button b=new Button(this);
        b.setText(title);
        b.setOnClickListener(listener);
        body.addView(b);
        return b;
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        body=new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(22),dp(12),dp(22),dp(30));
        scroll.addView(body);
        setContentView(scroll);
        text("北极狐 · 药丸背景",26);
        String version;
        try{version=getPackageManager().getPackageInfo(Appearance.HOST,0).versionName;}
        catch(PackageManager.NameNotFoundException e){version="未检测到小狐狸";}
        text((Appearance.VERSION.equals(version)?"版本匹配 · ":"暂不适配 · ")+version,16);
        text("药丸适配 "+Appearance.VERSION+"。请在 LSPosed 中启用模块，仅勾选小狐狸。此页只检查版本，激活状态请在 LSPosed 查看。",14);

        text("长按弹出的药丸",20);
        follow=new Switch(this);
        follow.setText("药丸背景跟随工具栏按钮背景");
        follow.setMinHeight(dp(52));
        body.addView(follow);
        text("关闭后，长按菜单外框和普通选项使用独立底色。选中高亮和工具栏保持原样。",14);
        LinearLayout root=body;
        independent=new LinearLayout(this);
        independent.setOrientation(LinearLayout.VERTICAL);
        root.addView(independent);
        body=independent;
        preview=text("独立背景预览",16);
        preview.setGravity(Gravity.CENTER);
        preview.setMinHeight(dp(48));
        text("底色 · 六位 RGB，例如 #E5E9EF",14);
        color=new EditText(this);
        color.setSingleLine(true);
        color.setHint("#E5E9EF");
        color.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        body.addView(color);
        caption=text("",15);
        radius=new SeekBar(this);
        radius.setMax(32);
        radius.setContentDescription("药丸圆角，单位 dp");
        body.addView(radius);
        body=root;
        follow.setOnCheckedChangeListener((b,on)->independent.setVisibility(on?View.GONE:View.VISIBLE));
        radius.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int value,boolean user){render();}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });
        color.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable s){render();}
        });
        text("保存后请重启小狐狸输入法进程，重新长按查看效果。",14);
        button("保存设置",v->{
            Appearance next=draft();
            if(next==null){color.setError("请输入六位十六进制颜色");return;}
            previous=Appearance.read(this);
            save(next);
        });
        undo=button("撤销上次保存",v->{
            Appearance old=previous;
            previous=null;
            if(old!=null)save(old);
        });
        button("恢复默认（保存后生效）",v->show(Appearance.defaults()));
        if(state!=null&&state.getBundle("previous")!=null)previous=Appearance.from(state.getBundle("previous"));
        show(Appearance.read(this));
        if(state!=null){
            follow.setChecked(state.getBoolean("follow",true));
            color.setText(state.getString("color"));
            radius.setProgress(state.getInt("radius"));
        }
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        state.putBoolean("follow",follow.isChecked());
        state.putString("color",color.getText().toString());
        state.putInt("radius",radius.getProgress());
        if(previous!=null)state.putBundle("previous",previous.bundle());
    }
    private Appearance draft(){
        String rgb=color.getText().toString();
        if(!rgb.matches("#?[0-9a-fA-F]{6}"))
            return follow.isChecked()?new Appearance(true,Appearance.read(this).color,radius.getProgress()):null;
        return new Appearance(follow.isChecked(),Color.parseColor(rgb.startsWith("#")?rgb:"#"+rgb),radius.getProgress());
    }
    private void render(){
        caption.setText("圆角 · "+radius.getProgress()+" dp");
        Appearance a=draft();
        if(a==null)return;
        preview.setBackground(a.drawable(preview));
        preview.setTextColor(Color.luminance(a.color)>0.18?Color.BLACK:Color.WHITE);
    }
    private void show(Appearance a){
        follow.setChecked(a.follow);
        independent.setVisibility(a.follow?View.GONE:View.VISIBLE);
        color.setText(String.format(Locale.ROOT,"#%06X",a.color&0xffffff));
        radius.setProgress(a.radius);
        undo.setEnabled(previous!=null);
        render();
    }
    private void save(Appearance a){
        a.save(this);
        show(a);
        Toast.makeText(this,"已保存，请重启小狐狸输入法进程",Toast.LENGTH_LONG).show();
    }
}
