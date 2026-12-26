package cz.kubayz.kuboblok;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
public class BlockAccessibilityService extends AccessibilityService {
    long last=0;
    public void onAccessibilityEvent(AccessibilityEvent e){
        if(e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if(!BlockManager.isBlocking(this)) return;
        CharSequence p=e.getPackageName(); if(p==null) return;
        String pkg=p.toString();
        // Povolené: vlastní appka, systémové UI (zámek/hovory), telefon pro nouzový hovor
        if(pkg.equals(getPackageName()) || pkg.equals("com.android.systemui")
            || pkg.contains("dialer") || pkg.contains("incallui")) return;
        long now=System.currentTimeMillis();
        if(now-last<1500) return; last=now;
        BlockManager.showBlock(this);
    }
    public void onInterrupt(){}
}
