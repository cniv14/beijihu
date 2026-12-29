package cn.fuxi.mpkg;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

public final class SettingsActivity extends Activity {
    static final String HOST="com.fxliang.foxy", VERSION="0.0.1-947-g1e581047";
    static final String OPEN="cn.fuxi.foxysky.OPEN";
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private LinearLayout box;
    private ScrollView scroll;
    private boolean compatible,busy;
    private SharedPreferences prefs;
    private String version,exportId;
    private static final int IMPORT=52,EXPORT=53,ORIGINAL=54;
    private boolean dark(){return (getResources().getConfiguration().uiMode&48)==32;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void style(Button b,boolean primary){
        android.graphics.drawable.GradientDrawable card=new android.graphics.drawable.GradientDrawable();
        card.setCornerRadius(dp(18));
        card.setColor(primary?0xff096963:dark()?0xff203339:0xffffffff);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x3039c9bc),card,null));
        b.setTextColor(primary?0xffffffff:dark()?0xffcff8ef:0xff154745);
        b.setElevation(dp(1));b.setStateListAnimator(null);
        b.setPadding(dp(14),dp(12),dp(14),dp(12));b.setMinHeight(dp(50));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(9);b.setLayoutParams(lp);
    }
    private void label(String text,int size){
        TextView t=new TextView(this);
        t.setText(text);t.setTextSize(size);
        t.setPadding(0,dp(10),0,dp(12));if(size>=18)t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        box.addView(t);
    }
    private Button button(String text,Runnable action){
        Button b=new Button(this);
        style(b,text.equals("导入主题包"));b.setText(text);b.setAllCaps(false);b.setOnClickListener(v->action.run());box.addView(b);
        return b;
    }
    private void toast(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    private void changed(){toast("已保存，重新展开键盘生效。如未刷新，请重启小狐狸。");home();}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null)exportId=state.getString("export");
        prefs=SharedTheme.prefs(this);
        scroll=new ScrollView(this);scroll.setBackgroundColor(dark()?0xff101d21:0xffeef5f6);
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
        try{version=getPackageManager().getPackageInfo(HOST,0).versionName;}
        catch(PackageManager.NameNotFoundException e){version="未检测到小狐狸";}
        compatible=VERSION.equals(version);
        home();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        out.putString("export",exportId);super.onSaveInstanceState(out);
    }
    private void home(){
        box.removeAllViews();
        String current=prefs.getString("active","");
        ImageView fox=new ImageView(this);
        fox.setImageResource(R.drawable.snow_fox);
        fox.setScaleType(ImageView.ScaleType.FIT_CENTER);
        box.addView(fox,dp(58),dp(58));
        label("北极狐  /  主题",26);
        label("当前 · "+(current.isEmpty()?"宿主原样":prefs.getString(current,"自定义主题")),18);
        if(SharedTheme.currentPanel(this,current)){
            label("H5 外观接管 · 敏感输入恢复原生",14);
            button("恢复原生界面",()->{prefs.edit().remove("panel/"+current).remove("digest/"+current).putInt("media/"+current,prefs.getInt("media/"+current,0)&~1).apply();changed();});
        }else label("扩展原生界面",14);
        if(!compatible)label(version+" · 仅适配 "+VERSION,14);
        button("导入主题包",()->pick(IMPORT));
        LinearLayout actions=new LinearLayout(this);
        box.addView(actions);
        for(String caption:new String[]{"配置","编辑"}){
            Button b=new Button(this);b.setText(caption);
            b.setOnClickListener(v->{if(caption.equals("配置"))configure(current);else edit(current);});
            style(b,false);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            if(caption.equals("配置"))lp.rightMargin=dp(10);
            actions.addView(b,lp);
        }
        label("已安装",20);
        button((current.isEmpty()?"✓  ":"")+"宿主原样",()->{
            prefs.edit().remove("active").apply();changed();
        });
        File[] files=SharedTheme.root(this).listFiles((d,n)->n.matches("[0-9a-f-]{36}\\.zip"));
        if(files==null||files.length==0)label("还没有通用主题。可导入伏羲导出的通用主题 ZIP。",15);
        else{
            Arrays.sort(files,Comparator.comparingLong(File::lastModified).reversed());
            for(File f:files){
                String id=f.getName().substring(0,36);
                button((current.equals(id)?"✓  ":"")+prefs.getString(id,"本地主题")+"  ·  "+id.substring(0,4),()->inspect(id));
            }
        }
        label("宿主原样只关闭通用主题。独立动效和药丸设置保留，可在「编辑」中调整。",14);
    }
    private void pick(int request){
        if(busy)return;
        Intent i=new Intent(request==IMPORT?Intent.ACTION_OPEN_DOCUMENT:Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(request==IMPORT?"*/*":"application/zip");
        if(request==ORIGINAL)i.putExtra(Intent.EXTRA_TITLE,"Fuxi-Original-"+exportId.substring(0,8)+".zip");
        if(request==EXPORT)i.putExtra(Intent.EXTRA_TITLE,"Polar-"+exportId.substring(0,8)+".zip");
        try{startActivityForResult(i,request);}catch(RuntimeException e){toast("无法打开文件选择器");}
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null||busy||(code!=IMPORT&&code!=EXPORT&&code!=ORIGINAL))return;
        Uri uri=data.getData();if(!"content".equals(uri.getScheme()))return;
        String id=exportId;busy=true;
        IO.execute(()->{
            try{
                if(code==IMPORT){
                    String added=SharedTheme.install(this,uri);
                    runOnUiThread(()->{
                        if(isDestroyed()||isFinishing())return;
                        home();
                        new AlertDialog.Builder(this).setTitle("已安装 · 默认离线")
                            .setMessage("主题可能包含网页、脚本或音效。请仅启用可信内容。反馈可能暴露节奏，手动联网会暴露 IP。专用脚本不执行，授权不随包导入。")
                            .setPositiveButton("查看主题",(d,i)->inspect(added)).setNegativeButton("稍后",null).show();
                    });
                    return;
                }
                else if(code==ORIGINAL){
                    try(InputStream in=new FileInputStream(FullTheme.original(this,id));
                        OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        FullTheme.copy(in,Objects.requireNonNull(out),34L*FullTheme.MB,null);
                    }
                }else{
                    SharedTheme t=SharedTheme.read(SharedTheme.file(this,id));
                    t.doc.put("id","polar-"+UUID.randomUUID().toString().substring(0,12));
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){t.write(out);}
                }
                runOnUiThread(()->{if(!isDestroyed()){home();toast(code==IMPORT?"已安装，点选主题预览":code==ORIGINAL?"已取回未修改的原包":"已导出，不含本机授权");}});
            }catch(Exception e){
                runOnUiThread(()->{if(!isDestroyed())toast(code==IMPORT?
                    "请使用伏羲「导出通用主题」的 ZIP（最多 32 份）。旧版 wallpaper.json 包请从「编辑 → 分层动效」导入。":"导出失败，请检查保存位置");});
            }finally{runOnUiThread(()->busy=false);}
        });
    }
    private SharedTheme load(String id)throws Exception{return SharedTheme.read(SharedTheme.file(this,id));}
    private void inspect(String id){
        try{
            SharedTheme t=load(id);
            PortableView preview=new PortableView(this,true);
            preview.bind(t,t.image==null?null:BitmapFactory.decodeByteArray(t.image,0,t.image.length),true);
            LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
            FrameLayout stage=new FrameLayout(this);stage.addView(preview,-1,-1);
            if(t.media!=null){
                int mask=prefs.getInt("media/"+id,0)&t.media.approved;
                preview.previewMask(mask);
                for(int i=0;i<3;i++){
                    View page=t.media.layer(this,i,mask,t.media.opacity);
                    if(page!=null)stage.addView(page,-1,-1);
                }
            }
            body.addView(stage,-1,(int)(180*getResources().getDisplayMetrics().density));
            TextView note=new TextView(this);
            note.setText("虚拟预览 · "+t.palette().getString("name")+"\n轻点试用。实键反馈默认关闭。");body.addView(note);
            if(FullTheme.original(this,id).isFile())note.append("\n已提取通用外观，专用布局、视频和脚本等不执行。管理中可取回原包。");
            if(t.media!=null&&t.media.panel())note.append("\n识别到 H5 接管模板 · 选择后到配置中预览确认");
            if(t.media!=null)note.append("\n通用媒体 · 请在配置中逐项启用，预览静音。"+
                (t.media.approved!=t.media.available?"未审核页面仅随包保存。":""));
            new AlertDialog.Builder(this).setTitle(t.name).setView(body)
                .setPositiveButton("使用主题",(d,w)->{prefs.edit().putString("active",id).apply();changed();})
                .setNeutralButton("配置",(d,w)->configure(id)).setNegativeButton("管理",(d,w)->edit(id)).show();
        }catch(Exception e){toast("主题损坏，可删除后重新导入");edit(id);}
    }
    private void edit(String id){
        List<String> rows=new ArrayList<>(Arrays.asList("分层动效 · 导入 / 管理 / 停用","基层 · H5","键面 · 形变与音效","上层 · 触碰反馈","药丸背景"));
        rows.add("新建通用主题");
        if(!id.isEmpty())Collections.addAll(rows,"预览与选用","编辑当前配色","导出通用主题 ZIP","删除本地主题");
        if(!id.isEmpty())try{
            if(FullTheme.original(this,id).isFile())rows.add("取回伏羲原包 · 不含本地编辑");
        }catch(IOException ignored){}
        new AlertDialog.Builder(this).setTitle("编辑 · "+(compatible?"版本匹配":version))
            .setItems(rows.toArray(new String[0]),(d,i)->{
                if(i<4){
                    if(!compatible){toast("仅适配 "+VERSION);return;}
                    try{startActivity(new Intent(Intent.ACTION_MAIN).setClassName(HOST,HOST+".ui.MainActivity")
                        .putExtra(OPEN,i==0?"all":Slots.NAMES[i-1]));}
                    catch(RuntimeException e){toast("请从小狐狸设置 → 北极狐进入");}
                }else if(i==4)startActivity(new Intent(this,PillActivity.class));
                else if(i==5){
                    try{String fresh=SharedTheme.create(this);home();editPalette(fresh);}
                    catch(Exception e){toast("新建失败，请检查存储空间及 32 份上限");}
                }
                else if(i==6)inspect(id);
                else if(i==7)editPalette(id);
                else if(i==8){exportId=id;pick(EXPORT);}
                else if(i==10){exportId=id;pick(ORIGINAL);}
                else new AlertDialog.Builder(this).setMessage("删除主题及本机原包副本？外部导入文件不受影响。")
                    .setPositiveButton("删除",(x,w)->{
                        try{
                            File original=FullTheme.original(this,id);
                            if(original.exists()&&!original.delete())throw new IOException();
                            if(!SharedTheme.file(this,id).delete())throw new IOException();
                            SharedPreferences.Editor e=prefs.edit().remove(id).remove("feedback/"+id).remove("media/"+id).remove("panel/"+id).remove("digest/"+id).remove("regions/"+id).remove("net/"+id).remove("host/"+id).remove("color/"+id).remove("panelBeat/"+id);
                            if(id.equals(prefs.getString("active","")))e.remove("active");
                            e.apply();changed();
                        }catch(Exception err){toast("删除失败");}
                    }).setNegativeButton("取消",null).show();
            }).setNegativeButton("返回",null).show();
    }
    private void networkOptions(LinearLayout fields,String id,String host,Switch beat){
        Switch net=new Switch(this);
        Button fetch=new Button(this);
        fields.addView(net);fields.addView(fetch);
        net.setText("联网权限 · "+host+"（立即生效）");
        Runnable sync=()->{
            boolean enabled=!prefs.getString("net/"+id,"").isEmpty();
            net.setChecked(enabled);fetch.setEnabled(enabled);beat.setEnabled(!enabled);
            if(enabled)beat.setChecked(false);
            fetch.setText("手动更新主色 "+prefs.getString("color/"+id,""));
        };
        sync.run();
        net.setOnClickListener(v->{
            if(!net.isChecked()){
                prefs.edit().remove("net/"+id).remove("color/"+id).apply();
                sync.run();return;
            }
            net.setChecked(false);
            new AlertDialog.Builder(this).setTitle("允许手动获取主色？")
                .setMessage("仅访问 https://"+host+PaletteBroker.PATH+" 。对方能看到 IP、访问时间和网络特征。不会发送输入数据。启用后关闭此主题的网页节奏，撤销即清除缓存。")
                .setNegativeButton("取消",null).setPositiveButton("允许",(d,i)->{
                    prefs.edit().putString("net/"+id,UUID.randomUUID().toString()).remove("panelBeat/"+id).apply();
                    sync.run();
                }).show();
        });
        fetch.setOnClickListener(v->{
            String grant=prefs.getString("net/"+id,"");
            fetch.setEnabled(false);
            IO.execute(()->{
                String value;
                try{value=PaletteBroker.fetch(prefs,id,host,grant);}catch(Exception e){value=null;}
                String color=value;
                runOnUiThread(()->{
                    if(isDestroyed()||!PaletteBroker.granted(prefs,id,host,grant))return;
                    if(color!=null)prefs.edit().putString("color/"+id,color).apply();
                    toast(color==null?"未获取有效主色":"主色已更新，重新展开键盘生效");sync.run();
                });
            });
        });
    }
    private void editPalette(String id){
        try{
            SharedTheme theme=load(id);
            JSONObject palette=theme.palette();
            ScrollView sc=new ScrollView(this);
            LinearLayout fields=new LinearLayout(this);fields.setOrientation(LinearLayout.VERTICAL);sc.addView(fields);
            List<Runnable> edits=new ArrayList<>();
            for(String mode:new String[]{"day","night"}){
                if(!palette.has(mode))palette.put(mode,new JSONArray(palette.getJSONArray("day").toString()));
                JSONArray tones=palette.getJSONArray(mode);
                int index=0;
                for(String title:new String[]{"背景","键面","文字","次要文字","强调色"}){
                    int i=index++;
                    TextView label=new TextView(this);
                    label.setText((mode.equals("day")?"日间 · ":"夜间 · ")+title);fields.addView(label);
                    EditText text=new EditText(this);text.setSingleLine(true);text.setText(tones.getString(i));
                    fields.addView(text);
                    edits.add(()->{
                        String s=text.getText().toString().trim();
                        try{SharedTheme.rgb(s);tones.put(i,s);}
                        catch(Exception e){text.setError("请输入 #RRGGBB");text.requestFocus();throw new IllegalArgumentException(e);}
                    });
                }
            }
            AlertDialog d=new AlertDialog.Builder(this).setTitle("编辑 · "+palette.getString("name")).setView(sc)
                .setNegativeButton("取消",null).setPositiveButton("保存",null).create();
            d.show();
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                try{
                    edits.forEach(Runnable::run);theme.save(this,id);d.dismiss();home();inspect(id);
                }catch(IllegalArgumentException e){toast("请输入六位十六进制颜色");}
                catch(Exception e){toast("保存失败，原主题已保留");}
            });
        }catch(Exception e){toast("配色不可用");}
    }
    private void configure(String id){
        if(id.isEmpty()){
            new AlertDialog.Builder(this).setTitle("宿主原样").setMessage("请在 LSPosed 中启用北极狐并仅勾选小狐狸，首次启用后重启。选择已安装主题即可配置配色与参数。")
                .setPositiveButton("知道了",null).show();return;
        }
        try{
            SharedTheme theme=load(id);
            ScrollView sc=new ScrollView(this);
            LinearLayout fields=new LinearLayout(this);fields.setOrientation(LinearLayout.VERTICAL);
            fields.setPadding(36,0,36,0);sc.addView(fields);
            RadioGroup colors=new RadioGroup(this);fields.addView(colors);
            JSONObject selected=theme.palette();
            for(int j=0;j<theme.palettes.length();j++){
                JSONObject p=theme.palettes.getJSONObject(j);
                RadioButton b=new RadioButton(this);b.setText(p.getString("name"));b.setId(View.generateViewId());
                colors.addView(b);b.setChecked(p==selected);
            }
            TextView regions=new TextView(this);
            regions.setText("原生分区 · 947\n点按切换轮廓与轻染色，跟随当前主题配色。主题已声明的分区会随通用包导出，其余仅本机生效。");
            regions.setPadding(0,dp(14),0,dp(10));fields.addView(regions);
            int[] modes={prefs.getInt("regions/"+id,theme.regionDefaults())&255};
            String[] names={"工具栏","候选栏","键盘外框","长按弹层"};
            String[] choices={"宿主原样","主色","辅色","点缀色"};
            Runnable[] redraw=new Runnable[4];
            for(int i=0;i<4;i++){
                int index=i,shift=i*2;
                Button item=new Button(this);style(item,false);fields.addView(item);
                redraw[i]=()->{
                    int choice=(modes[0]>>shift)&3;
                    item.setText(names[index]+"  ·  "+choices[choice]);
                    if(choice==0){style(item,false);return;}
                    JSONObject pal=theme.palettes.optJSONObject(colors.indexOfChild(colors.findViewById(colors.getCheckedRadioButtonId())));
                    if(pal==null)return;
                    JSONArray arr=dark()?pal.optJSONArray("night"):null;
                    if(arr==null)arr=pal.optJSONArray("day");
                    int tone=android.graphics.Color.parseColor(arr.optString(choice*2+2));
                    item.setBackground(Regions947.style(getResources().getDisplayMetrics().density,tone));
                };
                item.setOnClickListener(v->{
                    int choice=((modes[0]>>shift)+1)&3;
                    modes[0]=(modes[0]&~(3<<shift))|(choice<<shift);
                    redraw[index].run();
                });
                redraw[i].run();
            }
            colors.setOnCheckedChangeListener((group,checked)->{for(Runnable r:redraw)r.run();});
            Switch beat=new Switch(this);
            beat.setText("离线网页节奏 · 无位置，可能暴露打字节奏");
            beat.setChecked(prefs.getBoolean("panelBeat/"+id,false));
            if(theme.media!=null&&theme.media.panel())fields.addView(beat);
            String host=prefs.getString("host/"+id,"");
            if(PaletteBroker.valid(host))networkOptions(fields,id,host,beat);
            Switch feedback=new Switch(this);feedback.setText("本机触键反馈 · 仅原生绘制");
            feedback.setChecked(prefs.getBoolean("feedback/"+id,false));fields.addView(feedback);
            Map<String,Switch> gates=new HashMap<>();
            List<Runnable> capture=new ArrayList<>(),visibility=new ArrayList<>();
            int[] flags={0};
            if(theme.media!=null){
                ThemeMedia media=theme.media;
                TextView note=new TextView(this);note.setText("通用媒体 · 开关仅本机有效。审核页面仅绘制离线外观，不接收输入。");
                fields.addView(note);
                for(int i=0;i<5;i++){
                    int bit=1<<i;
                    if((media.available&bit)==0)continue;
                    boolean supported=(media.approved&bit)!=0;
                    Switch toggle=new Switch(this);
                    boolean panel=i==0&&media.panel();
                    toggle.setText((panel?"H5 外观接管 · 关闭即扩展原生":ThemeMedia.LABELS[i])+(supported?"":" · 未审核，仅保留导出"));
                    toggle.setEnabled(supported);
                    toggle.setChecked(supported&&(prefs.getInt("media/"+id,0)&bit)!=0);
                    if(panel){
                        toggle.setChecked(SharedTheme.authorized(prefs,id,media));
                        boolean[] confirmed={false};
                        toggle.setOnCheckedChangeListener((v,on)->{
                            if(!on||confirmed[0])return;
                            toggle.setChecked(false);
                            PolarPanel.confirm(this,media,()->{
                                confirmed[0]=true;toggle.setChecked(true);confirmed[0]=false;
                            });
                        });
                    }
                    fields.addView(toggle);
                    capture.add(()->{if(toggle.isChecked())flags[0]|=bit;});
                }
                if((media.available&15)!=0)percent(fields,media.spec,"opacity","媒体不透明度",media.opacity,capture);
                if((media.available&16)!=0)percent(fields,media.spec,"volume","短音音量",media.volume,capture);
            }
            for(int j=0;j<theme.controls.length();j++){
                JSONObject o=theme.controls.getJSONObject(j);
                int zone=SharedTheme.region(o);
                if(zone>=0){
                    capture.add(()->set(o,(modes[0]>>(2*zone))&3));
                    continue;
                }
                String kind=o.getString("type"),name=o.getString("label"),key=o.getString("id");
                int value=o.getInt("default");
                LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);fields.addView(row);
                Switch gate=gates.get(o.optString("visibleIf"));
                if(gate!=null)visibility.add(()->row.setVisibility(gate.isChecked()?View.VISIBLE:View.GONE));
                TextView label=new TextView(this);label.setText(name);row.addView(label);
                if(kind.equals("switch")){
                    Switch b=new Switch(this);b.setText(name);label.setVisibility(View.GONE);
                    b.setChecked(value==1);row.addView(b);gates.put(key,b);
                    b.setOnCheckedChangeListener((v,on)->visibility.forEach(Runnable::run));
                    capture.add(()->set(o,b.isChecked()?1:0));
                }else if(kind.equals("slider")){
                    int min=o.getInt("min"),step=o.getInt("step");
                    SeekBar bar=new SeekBar(this);bar.setMax((o.getInt("max")-min)/step);
                    bar.setProgress((value-min)/step);bar.setContentDescription(name);
                    label.setText(name+" · "+value);row.addView(bar);
                    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                        public void onProgressChanged(SeekBar b,int n,boolean u){label.setText(name+" · "+(min+n*step));}
                        public void onStartTrackingTouch(SeekBar b){}
                        public void onStopTrackingTouch(SeekBar b){}
                    });
                    capture.add(()->set(o,min+bar.getProgress()*step));
                }else{
                    JSONArray a=o.getJSONArray("choices");List<String> entries=new ArrayList<>();
                    for(int k=0;k<a.length();k++)entries.add(a.getString(k));
                    Spinner spinner=new Spinner(this);row.addView(spinner);
                    spinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,entries));
                    spinner.setSelection(value);capture.add(()->set(o,spinner.getSelectedItemPosition()));
                }
                if(o.has("help")){TextView help=new TextView(this);help.setText(o.optString("help"));row.addView(help);}
            }
            visibility.forEach(Runnable::run);
            new AlertDialog.Builder(this).setTitle("配置 · "+theme.name).setView(sc)
                .setPositiveButton("保存",(d,w)->{
                    try{
                        RadioButton picked=colors.findViewById(colors.getCheckedRadioButtonId());
                        theme.doc.put("defaultTheme",picked.getText().toString());
                        capture.forEach(Runnable::run);theme.save(this,id);
                        prefs.edit().putBoolean("panelBeat/"+id,beat.isChecked()&&beat.isEnabled()).putInt("regions/"+id,modes[0]).putBoolean("feedback/"+id,feedback.isChecked()).putBoolean("panel/"+id,theme.media!=null&&theme.media.panel()&&(flags[0]&1)!=0).putString("digest/"+id,theme.media!=null&&theme.media.panel()&&(flags[0]&1)!=0?PolarPanel.fingerprint(theme.media.bytes(0)):"").putInt("media/"+id,flags[0]).apply();changed();
                    }catch(Exception e){toast("未能保存，原主题已保留");}
                }).setNegativeButton("取消",null).show();
        }catch(Exception e){toast("无法读取主题配置");}
    }
    private void percent(LinearLayout fields,JSONObject spec,String key,String name,int initial,List<Runnable> capture){
        TextView label=new TextView(this);label.setText(name+" · "+initial+"%");fields.addView(label);
        SeekBar bar=new SeekBar(this);bar.setMax(100);bar.setProgress(initial);bar.setContentDescription(name);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int value,boolean user){label.setText(name+" · "+value+"%");}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });
        fields.addView(bar);
        capture.add(()->{try{spec.put(key,bar.getProgress());}catch(JSONException e){throw new IllegalArgumentException(e);}});
    }
    private static void set(JSONObject o,int v){
        try{o.put("default",v);}catch(JSONException e){throw new IllegalArgumentException(e);}
    }
}
