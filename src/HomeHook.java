package io.github.zhejianglin.hyperveil;

import android.content.*;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;
import java.util.ArrayList;
import miui.security.SecurityManager;

public final class HomeHook implements IXposedHookLoadPackage {
    private static boolean ready;

    public void handleLoadPackage(LoadPackageParam p) {
        if (!Protocol.HOME.equals(p.packageName) || !Protocol.HOME.equals(p.processName)
                || android.os.Process.myUid() >= 100000) return;
        Log.i("HyperVeil", "Launcher module loaded");
        try {
            XposedHelpers.findAndHookMethod("com.miui.home.launcher.Launcher", p.classLoader,
                    "registerBroadcastReceivers", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam param) {
                    if (ready) return;
                    try {
                        Context app = ((Context) param.thisObject).getApplicationContext();
                        app.registerReceiver(new Bridge(), new IntentFilter(Protocol.ACTION),
                                Protocol.PERMISSION, null, Context.RECEIVER_EXPORTED);
                        ready = true;
                        Log.i("HyperVeil", "Receiver ready");
                    } catch (Throwable e) {
                        Log.e("HyperVeil", "Registration failed", e);
                    }
                }
            });
        } catch (Throwable e) {
            Log.e("HyperVeil", "Launcher hook unavailable", e);
        }
    }

    private static final class Bridge extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) {
            if (!isOrderedBroadcast() || !Protocol.ACTION.equals(intent.getAction())) return;
            String step = "读取隐藏名单";
            try {
                SecurityManager service = (SecurityManager) context.getSystemService("security");
                String pkg = intent.getStringExtra("pkg");
                boolean hide = intent.getBooleanExtra("hide", false);
                if (pkg != null && (!Protocol.allowed(pkg) || !intent.hasExtra("hide")
                        || (hide && context.getPackageManager().getLaunchIntentForPackage(pkg) == null))) {
                    setResult(2, "此应用不支持操作", null);
                    return;
                }
                Privacy operation = new Privacy(service, () -> context.getContentResolver().notifyChange(
                        Uri.parse("content://com.miui.securitycenter.provider/update_privacyapps_icon"), null));
                ArrayList<String> names;
                try {
                    names = operation.apply(pkg, hide);
                } finally {
                    step = operation.step;
                }
                if (names == null) {
                    setResult(2, "系统名单未更新，请刷新核对", null);
                    return;
                }
                Bundle result = new Bundle();
                result.putStringArrayList("names", names);
                setResult(1, null, result);
                Log.i("HyperVeil", pkg == null ? "List read" : "Change verified");
            } catch (Throwable e) {
                Log.e("HyperVeil", step, e);
                setResult(2, step + "失败 · " + e.getClass().getSimpleName(), null);
            }
        }
    }
}
