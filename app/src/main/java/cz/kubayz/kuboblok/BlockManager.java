package cz.kubayz.kuboblok;
import android.app.AlarmManager;
import android.app.AppOpsManager;
import android.os.Process;
import android.app.PendingIntent;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.Calendar;
import java.util.Locale;

public class BlockManager {
    public static SharedPreferences prefs(Context c) {
        Context dc = c.createDeviceProtectedStorageContext();
        return dc.getSharedPreferences("kuboblok", Context.MODE_PRIVATE);
    }
    public static int startMin(Context c){ return prefs(c).getInt("start", 21*60+50); }
    public static int endMin(Context c){ return prefs(c).getInt("end", 22*60); }
    public static boolean scheduleOn(Context c){ return prefs(c).getBoolean("schedule", false); }
    public static boolean dayOn(Context c,int idx){ // 0=Mon..6=Sun, default Mon-Thu on, Fri/Sat/Sun off
        return prefs(c).getBoolean("day"+idx, idx<=3);
    }
    static int dayIdx(Calendar cal){ int d=cal.get(Calendar.DAY_OF_WEEK); return (d+5)%7; } // Mon=0
    public static long blockEndEpoch(Context c){
        long now=System.currentTimeMillis();
        long manual=prefs(c).getLong("manualEnd",0);
        if(manual>now) return manual;
        if(!scheduleOn(c)) return 0;
        int s=startMin(c), e=endMin(c);
        Calendar cal=Calendar.getInstance();
        int cur=cal.get(Calendar.HOUR_OF_DAY)*60+cal.get(Calendar.MINUTE);
        boolean inside; Calendar endCal=(Calendar)cal.clone();
        if(s<e){
            inside = dayOn(c,dayIdx(cal)) && cur>=s && cur<e;
            endCal.set(Calendar.HOUR_OF_DAY,e/60); endCal.set(Calendar.MINUTE,e%60);
        } else { // pres pulnoc
            if(cur>=s){ inside=dayOn(c,dayIdx(cal)); endCal.add(Calendar.DAY_OF_YEAR,1); }
            else if(cur<e){ Calendar prev=(Calendar)cal.clone(); prev.add(Calendar.DAY_OF_YEAR,-1); inside=dayOn(c,dayIdx(prev)); }
            else inside=false;
            endCal.set(Calendar.HOUR_OF_DAY,e/60); endCal.set(Calendar.MINUTE,e%60);
        }
        endCal.set(Calendar.SECOND,0); endCal.set(Calendar.MILLISECOND,0);
        return inside ? endCal.getTimeInMillis() : 0;
    }
    public static boolean isBlocking(Context c){ return blockEndEpoch(c)>System.currentTimeMillis(); }
    public static void schedule(Context c){
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        // dalsi zacatek
        if(scheduleOn(c)){
            int s=startMin(c);
            for(int add=0; add<9; add++){
                Calendar cal=Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR,add);
                cal.set(Calendar.HOUR_OF_DAY,s/60); cal.set(Calendar.MINUTE,s%60);
                cal.set(Calendar.SECOND,0); cal.set(Calendar.MILLISECOND,0);
                if(cal.getTimeInMillis()>System.currentTimeMillis() && dayOn(c,dayIdx(cal))){
                    setAlarm(c,am,cal.getTimeInMillis(),1); break;
                }
            }
        }
        long end=blockEndEpoch(c);
        if(end>System.currentTimeMillis()) setAlarm(c,am,end,2);
        long manual=prefs(c).getLong("manualEnd",0);
        if(manual>System.currentTimeMillis()) setAlarm(c,am,manual,2);
    }
    static void setAlarm(Context c,AlarmManager am,long at,int code){
        Intent i=new Intent(c,AlarmReceiver.class);
        PendingIntent pi=PendingIntent.getBroadcast(c,code,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        try{
            if(Build.VERSION.SDK_INT>=31 && !am.canScheduleExactAlarms())
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);
            else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);
        }catch(Exception ex){ am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi); }
    }
    public static void refresh(Context c){
        if(isBlocking(c)){
            Intent s=new Intent(c,BlockService.class);
            if(Build.VERSION.SDK_INT>=26) c.startForegroundService(s); else c.startService(s);
        } else {
            c.stopService(new Intent(c,BlockService.class));
            if(prefs(c).getLong("manualEnd",0)<=System.currentTimeMillis())
                prefs(c).edit().remove("manualEnd").apply();
        }
        schedule(c);
    }
    public static boolean hasUsageAccess(Context c){
        try{
            AppOpsManager ops=(AppOpsManager)c.getSystemService(Context.APP_OPS_SERVICE);
            int mode=ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName());
            return mode==AppOpsManager.MODE_ALLOWED;
        }catch(Exception e){ return false; }
    }
    public static boolean isAdmin(Context c){
        DevicePolicyManager dpm=(DevicePolicyManager)c.getSystemService(Context.DEVICE_POLICY_SERVICE);
        return dpm.isAdminActive(new ComponentName(c,AdminReceiver.class));
    }
    public static void lockNow(Context c){
        try{
            DevicePolicyManager dpm=(DevicePolicyManager)c.getSystemService(Context.DEVICE_POLICY_SERVICE);
            if(dpm.isAdminActive(new ComponentName(c,AdminReceiver.class))) dpm.lockNow();
        }catch(Exception ignored){}
    }
    public static void showBlock(Context c){
        Intent i=new Intent(c,BlockActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try{ c.startActivity(i); }catch(Exception ignored){}
    }
    public static String fmtMin(int m){ return String.format(Locale.US,"%d:%02d",m/60,m%60); }
    public static String fmtRemaining(long ms){
        long sec=Math.max(0,ms/1000); long h=sec/3600, m=(sec%3600)/60, s=sec%60;
        return h>0? String.format(Locale.US,"%d:%02d:%02d",h,m,s) : String.format(Locale.US,"%02d:%02d",m,s);
    }
}
