package cz.kubayz.kuboblok;
import android.content.*;
public class BootReceiver extends BroadcastReceiver {
    public void onReceive(Context c, Intent i){
        // Restart blokaci nezruší: po zapnutí telefonu se znovu naplánuje / pokračuje.
        BlockManager.refresh(c);
        if(BlockManager.isBlocking(c)) BlockManager.lockNow(c);
    }
}
