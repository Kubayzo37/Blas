package cz.kubayz.kuboblok;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
public class BootReceiver extends BroadcastReceiver {
    public void onReceive(Context c, Intent i){
        // Restart blokaci nezrusi: po zapnuti telefonu se znovu naplanuje / pokracuje.
        BlockManager.refresh(c);
        if(BlockManager.isBlocking(c)) BlockManager.lockNow(c);
    }
}
