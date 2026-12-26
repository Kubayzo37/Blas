package cz.kubayz.kuboblok;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;

public class BlockService extends Service {
    Handler h=new Handler(Looper.getMainLooper());
    BroadcastReceiver screenReceiver;
    boolean grace=false;
    Runnable tick=new Runnable(){ public void run(){
        if(!BlockManager.isBlocking(BlockService.this)){ stopSelf(); BlockManager.refresh(BlockService.this); return; }
        updateNotification();
        checkForeground();
        h.postDelayed(this,2000);
    }};
    public void onCreate(){
        super.onCreate();
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel("blok","Kubo Blok",NotificationManager.IMPORTANCE_LOW));
        startForeground(37, buildNotification());
        screenReceiver=new BroadcastReceiver(){ public void onReceive(Context c,Intent i){
            if(!BlockManager.isBlocking(BlockService.this)) return;
            if(Intent.ACTION_USER_PRESENT.equals(i.getAction()) && !grace){
                grace=true; BlockManager.showBlock(BlockService.this);
                h.postDelayed(()->{ grace=false;
                    if(BlockManager.isBlocking(BlockService.this)) BlockManager.lockNow(BlockService.this);
                },4000);
            }
        }};
        IntentFilter f=new IntentFilter(Intent.ACTION_USER_PRESENT);
        registerReceiver(screenReceiver,f);
        h.post(tick);
    }
    long lastBlockShow=0;
    void checkForeground(){
        // Bez pristupu k pouzivani (bod 2) nelze zjistit poprednou aplikaci.
        if(!BlockManager.hasUsageAccess(this)) return;
        try{
            UsageStatsManager usm=(UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);
            long now=System.currentTimeMillis();
            UsageEvents ev=usm.queryEvents(now-15000, now);
            UsageEvents.Event e=new UsageEvents.Event();
            String fg=null;
            while(ev.hasNextEvent()){
                ev.getNextEvent(e);
                if(e.getEventType()==UsageEvents.Event.MOVE_TO_FOREGROUND) fg=e.getPackageName();
            }
            if(fg==null) return;
            // Povolene: vlastni appka, systemove UI (zamek/hovory), telefon pro nouzovy hovor
            if(fg.equals(getPackageName()) || fg.equals("com.android.systemui")
                || fg.contains("dialer") || fg.contains("incallui")) return;
            if(now-lastBlockShow<3000) return;
            lastBlockShow=now;
            BlockManager.showBlock(this);
            h.postDelayed(()->{
                if(BlockManager.isBlocking(BlockService.this)) BlockManager.lockNow(BlockService.this);
            },1500);
        }catch(Exception ignored){}
    }
    Notification buildNotification(){
        long end=BlockManager.blockEndEpoch(this);
        String txt="Telefon je zablokovany jeste "+BlockManager.fmtRemaining(end-System.currentTimeMillis());
        Intent i=new Intent(this,BlockActivity.class);
        PendingIntent pi=PendingIntent.getActivity(this,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,"blok")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Kubo Blok bezi").setContentText(txt)
            .setOngoing(true).setContentIntent(pi).build();
    }
    void updateNotification(){
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        nm.notify(37,buildNotification());
    }
    public void onDestroy(){
        h.removeCallbacks(tick);
        try{ unregisterReceiver(screenReceiver); }catch(Exception ignored){}
        super.onDestroy();
    }
    public IBinder onBind(Intent i){ return null; }
}
