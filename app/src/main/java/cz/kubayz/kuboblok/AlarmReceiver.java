package cz.kubayz.kuboblok;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
public class AlarmReceiver extends BroadcastReceiver {
    public void onReceive(Context c, Intent i){
        BlockManager.refresh(c);
        if(BlockManager.isBlocking(c)){ BlockManager.showBlock(c); BlockManager.lockNow(c); }
    }
}
