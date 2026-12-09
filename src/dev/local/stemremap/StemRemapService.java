package dev.local.stemremap;

import android.accessibilityservice.AccessibilityService;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Opens Google Wallet when the bottom key (KEYCODE_STEM_PRIMARY) is held.
 *
 * The system's own long press opens Samsung Wallet; with that package disabled
 * the system does nothing, so this service owns the gesture. Key events are
 * never consumed, so the short press keeps working as "back".
 */
public class StemRemapService extends AccessibilityService {
    private static final String TAG = "StemRemap";

    /** Same threshold the system uses for the stem long press (measured: 500 ms). */
    private static final long LONG_PRESS_MS = 500;

    private static final String WALLET_PKG = "com.google.android.apps.walletnfcrel";
    private static final String WALLET_ACTIVITY =
            "com.google.commerce.tapandpay.wear.cardlist.WalletThemedWearCardListActivity";

    private final Handler handler = new Handler(Looper.getMainLooper());
    // Anonymous class instead of a method reference: javac -bootclasspath android.jar
    // has no LambdaMetafactory to link lambdas against.
    private final Runnable launchWallet = new Runnable() {
        @Override
        public void run() {
            launchWallet();
        }
    };

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_STEM_PRIMARY) {
            return false;
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            handler.postDelayed(launchWallet, LONG_PRESS_MS);
        } else if (event.getAction() == KeyEvent.ACTION_UP) {
            handler.removeCallbacks(launchWallet);
        }
        return false;
    }

    private void launchWallet() {
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .setComponent(new ComponentName(WALLET_PKG, WALLET_ACTIVITY))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            // Wallet renamed its activity in an update: fall back to its launcher entry.
            Intent fallback = getPackageManager().getLaunchIntentForPackage(WALLET_PKG);
            if (fallback == null) {
                Log.w(TAG, "Google Wallet not installed");
                return;
            }
            startActivity(fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
        Log.i(TAG, "long press -> Google Wallet");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
        handler.removeCallbacks(launchWallet);
    }
}
