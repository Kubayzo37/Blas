package cz.kubayz.kuboblok;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class BlockActivity extends Activity {
    TextView big; Handler h=new Handler(Looper.getMainLooper());
    Runnable tick=new Runnable(){ public void run(){
        long end=BlockManager.blockEndEpoch(BlockActivity.this);
        if(end<=System.currentTimeMillis()){ finish(); BlockManager.refresh(BlockActivity.this); return; }
        big.setText(BlockManager.fmtRemaining(end-System.currentTimeMillis()));
        h.postDelayed(this,500);
    }};
    protected void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER); root.setBackgroundColor(Color.BLACK); root.setPadding(48,48,48,48);
        TextView t=new TextView(this); t.setText("TELEFON JE ZABLOKOVANY"); t.setTextColor(Color.rgb(225,6,0));
        t.setTextSize(26); t.setGravity(Gravity.CENTER); root.addView(t);
        big=new TextView(this); big.setTextColor(Color.WHITE); big.setTextSize(72);
        big.setGravity(Gravity.CENTER); root.addView(big);
        TextView sub=new TextView(this); sub.setText("Vydrz, Kubo. Po konci se telefon sam odblokuje.");
        sub.setTextColor(Color.LTGRAY); sub.setTextSize(17); sub.setGravity(Gravity.CENTER); root.addView(sub);
        Button call=new Button(this); call.setText("Nouzovy hovor");
        call.setOnClickListener(v->{
            Intent i=new Intent(Intent.ACTION_DIAL,Uri.parse("tel:112"));
            try{ startActivity(i); }catch(Exception ignored){}
        });
        root.addView(call);
        setContentView(root);
    }
    protected void onResume(){ super.onResume(); h.post(tick); }
    protected void onPause(){ super.onPause(); h.removeCallbacks(tick); }
    public void onBackPressed(){ /* zpet blokaci nerusi */ }
}
