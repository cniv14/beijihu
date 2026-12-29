package cn.fuxi.mpkg;

import android.content.Context;
import android.media.*;
import android.os.SystemClock;
import java.io.*;
import java.nio.*;
import java.util.*;
import org.json.JSONObject;

// No media URIs or script callbacks. Only canonical, short mono PCM samples.
final class LocalSounds {
    static final List<String> EVENTS=Arrays.asList("down","up","click","long","left","right","upward","downward","cancel");
    static void validate(WallPack pack,JSONObject meta)throws IOException{
        if(!meta.has("sounds"))return;
        JSONObject map=meta.optJSONObject("sounds");
        if(map==null||map.length()>6)throw new IOException("音效映射最多 6 项");
        for(Iterator<String> it=map.keys();it.hasNext();){
            String event=it.next(),path=map.optString(event);
            byte[] data=pack.files.get(path);
            if(!EVENTS.contains(event)||!path.endsWith(".wav")||data==null||!valid(data))
                throw new IOException("音效无效："+event+"，需要单声道 16 位 PCM WAV（最长 500 ms）");
        }
    }
    static boolean valid(byte[] bytes){
        if(bytes.length<46||bytes.length>48044||(bytes.length&1)!=0)return false;
        ByteBuffer b=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int rate=b.getInt(24),size=bytes.length-44;
        return b.getInt(0)==0x46464952&&b.getInt(4)==bytes.length-8&&b.getInt(8)==0x45564157
            &&b.getInt(12)==0x20746d66&&b.getInt(16)==16&&b.getShort(20)==1&&b.getShort(22)==1
            &&rate>=8000&&rate<=48000&&b.getInt(28)==rate*2&&b.getShort(32)==2&&b.getShort(34)==16
            &&b.getInt(36)==0x61746164&&b.getInt(40)==size&&size<=rate;
    }

    private final Map<String,Integer> samples=new HashMap<>();
    private final AudioManager audio;
    private final SoundPool pool;
    private static long last;
    private boolean closed;
    LocalSounds(Context app){
        audio=(AudioManager)app.getSystemService(Context.AUDIO_SERVICE);
        AudioAttributes attr=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        pool=new SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attr).build();
    }
    static LocalSounds load(Context app,WallPack pack,JSONObject meta){
        JSONObject map=meta.optJSONObject("sounds");
        if(map==null||map.length()==0)return null;
        LocalSounds sounds=null;
        try{
            validate(pack,meta);
            sounds=new LocalSounds(app);
            for(Iterator<String> it=map.keys();it.hasNext();){
                String event=it.next();
                byte[] data=pack.files.get(map.getString(event));
                File temp=File.createTempFile("polar-", ".wav",app.getCacheDir());
                try{
                    try(FileOutputStream out=new FileOutputStream(temp)){out.write(data);}
                    try(FileInputStream in=new FileInputStream(temp)){
                        int sample=sounds.pool.load(in.getFD(),0,data.length,1);
                        if(sample!=0)sounds.samples.put(event,sample);
                    }
                }finally{temp.delete();}
            }
            return sounds;
        }catch(Exception e){if(sounds!=null)sounds.close();return null;}
    }
    void play(String event,int volume){
        Integer sample=samples.get(event);
        long now=SystemClock.uptimeMillis();
        if(closed||sample==null||volume<=0||now-last<45)return;
        try{
            if(audio.getRingerMode()!=AudioManager.RINGER_MODE_NORMAL||
               audio.getStreamVolume(AudioManager.STREAM_SYSTEM)<=0)return;
            float gain=Math.min(100,volume)/100f;
            if(pool.play(sample,gain,gain,1,0,1f)!=0)last=now;
        }catch(RuntimeException ignored){}
    }
    void pause(){if(!closed)pool.autoPause();}
    void close(){if(!closed){closed=true;pool.release();}}
}
