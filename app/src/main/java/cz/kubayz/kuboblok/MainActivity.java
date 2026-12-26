package cz.kubayz.kuboblok;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    TextView status, fromBtn, toBtn; CheckBox scheduleBox; CheckBox[] dayBoxes=new CheckBox[7];
    String[] dayNames={"Po","Ut","St","Ct","Pa","So","Ne"};
    protected void onCreate(Bundle b){
        super.onCreate(b);
        if(Build.VERSION.SDK_INT>=33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
        ScrollView scroll=new ScrollView(this);
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK); root.setPadding(44,44,44,44);
        scroll.addView(root);
        TextView title=new TextView(this); title.setText("KUBO BLOK"); title.setTextColor(Color.rgb(225,6,0));
        title.setTextSize(34); root.addView(title);
        TextView sub=new TextView(this);
        sub.setText("Nastav cas od-do a zapni. V tom case se telefon zamkne a po odemceni se zase zamkne, dokud cas neskonci.");
        sub.setTextColor(Color.LTGRAY); sub.setTextSize(16); root.addView(sub);

        fromBtn=bigButton(root,"Od: "+BlockManager.fmtMin(BlockManager.startMin(this)));
        fromBtn.setOnClickListener(v->pickTime(true));
        toBtn=bigButton(root,"Do: "+BlockManager.fmtMin(BlockManager.endMin(this)));
        toBtn.setOnClickListener(v->pickTime(false));

        TextView daysT=label(root,"Dny (patek, sobota a nedele jsou vypnute):");
        LinearLayout days=new LinearLayout(this); days.setOrientation(LinearLayout.HORIZONTAL);
        for(int i=0;i<7;i++){
            dayBoxes[i]=new CheckBox(this); dayBoxes[i].setText(dayNames[i]);
            dayBoxes[i].setTextColor(Color.WHITE); dayBoxes[i].setChecked(BlockManager.dayOn(this,i));
            final int idx=i;
            dayBoxes[i].setOnCheckedChangeListener((btn,on)->
                BlockManager.prefs(this).edit().putBoolean("day"+idx,on).apply());
            days.addView(dayBoxes[i]);
        }
        root.addView(days);
        scheduleBox=new CheckBox(this); scheduleBox.setText("Blokovat kazdy vybrany den v tento cas");
        scheduleBox.setTextColor(Color.WHITE); scheduleBox.setTextSize(17);
        scheduleBox.setChecked(BlockManager.scheduleOn(this));
        scheduleBox.setOnCheckedChangeListener((btn,on)->{
            BlockManager.prefs(this).edit().putBoolean("schedule",on).apply();
            BlockManager.refresh(this); refreshStatus();
        });
        root.addView(scheduleBox);

        label(root,"Nebo hned ted:");
        LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        for(int mins : new int[]{1,10,30,60}){
            Button btn=new Button(this); btn.setText(mins+" min");
            btn.setOnClickListener(v->confirmManual(mins));
            row.addView(btn);
        }
        root.addView(row);

        label(root,"Aby to neslo snadno obejit, zapni oboji:");
        Button admin=new Button(this); admin.setText("1) Povolit zamykani telefonu (spravce zarizeni)");
        admin.setOnClickListener(v->{
            Intent i=new Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            i.putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                new ComponentName(this,AdminReceiver.class));
            i.putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Kubo Blok zamkne telefon po dobu, kterou si sam nastavis.");
            startActivity(i);
        });
        root.addView(admin);
        Button acc=new Button(this); acc.setText("2) Povolit hlidani aplikaci (usnadneni)");
        acc.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(acc);
        Button dnd=new Button(this); dnd.setText("3) Povolit Nerusit (volitelne)");
        dnd.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)));
        root.addView(dnd);
        if(Build.VERSION.SDK_INT>=31){
            Button exact=new Button(this); exact.setText("4) Povolit presne casovace");
            exact.setOnClickListener(v->{
                Intent i=new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:"+getPackageName()));
                try{ startActivity(i); }catch(Exception ignored){}
            });
            root.addView(exact);
        }
        status=new TextView(this); status.setTextColor(Color.WHITE); status.setTextSize(16);
        root.addView(status);
        TextView warn=new TextView(this);
        warn.setText("\nPoctive: uplne neobejitelne to neni. Nouzovy rezim, tovarni nastaveni nebo pocitac s ADB to umi zrusit. Restart telefonu blokaci nezrusi a odinstalovat appku nepujde, dokud nevypnes spravce zarizeni.");
        warn.setTextColor(Color.GRAY); warn.setTextSize(14); root.addView(warn);
        setContentView(scroll);
        BlockManager.refresh(this);
    }
    TextView label(LinearLayout root,String s){
        TextView t=new TextView(this); t.setText("\n"+s); t.setTextColor(Color.WHITE); t.setTextSize(17);
        root.addView(t); return t;
    }
    TextView bigButton(LinearLayout root,String s){
        Button btn=new Button(this); btn.setText(s); btn.setTextSize(24);
        root.addView(btn); return btn;
    }
    void pickTime(boolean from){
        int cur=from?BlockManager.startMin(this):BlockManager.endMin(this);
        new TimePickerDialog(this,(view,h,m)->{
            BlockManager.prefs(this).edit().putInt(from?"start":"end",h*60+m).apply();
            fromBtn.setText("Od: "+BlockManager.fmtMin(BlockManager.startMin(this)));
            toBtn.setText("Do: "+BlockManager.fmtMin(BlockManager.endMin(this)));
            BlockManager.refresh(this); refreshStatus();
        },cur/60,cur%60,true).show();
    }
    void confirmManual(int mins){
        if(!BlockManager.isAdmin(this)){
            Toast.makeText(this,"Nejdriv povol zamykani telefonu (bod 1).",Toast.LENGTH_LONG).show(); return;
        }
        new AlertDialog.Builder(this)
            .setTitle("Zablokovat na "+mins+" min?")
            .setMessage("Telefon se zamkne a do konce casu nepujde normalne pouzivat. Nouzovy hovor pujde vzdy.")
            .setPositiveButton("Zablokovat",(d,w)->{
                long end=System.currentTimeMillis()+mins*60_000L;
                BlockManager.prefs(this).edit().putLong("manualEnd",end).apply();
                BlockManager.refresh(this);
                BlockManager.showBlock(this);
                new android.os.Handler(getMainLooper()).postDelayed(()->BlockManager.lockNow(this),1500);
            })
            .setNegativeButton("Zrusit",null).show();
    }
    void refreshStatus(){
        boolean admin=BlockManager.isAdmin(this);
        long end=BlockManager.blockEndEpoch(this);
        status.setText("\nZamykani: "+(admin?"zapnute":"VYPNUTE - zapni bod 1")
            +(end>System.currentTimeMillis()
                ? "\nBlokace bezi, zbyva "+BlockManager.fmtRemaining(end-System.currentTimeMillis())
                : "\nBlokace ted nebezi."));
    }
    protected void onResume(){ super.onResume(); refreshStatus(); }
}
