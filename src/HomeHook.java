package io.github.zhejianglin.hyperveil;

import android.app.AndroidAppHelper;
import android.content.*;
import android.net.Uri;
import android.os.*;

import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;
import java.util.ArrayList;
import miui.security.SecurityManager;

public final class HomeHook implements IXposedHookLoadPackage {
    private static boolean ready;

    private static void log(String message) {
        XposedBridge.log("HyperVeil 0.1.1 | " + message);
    }

    private static synchronized void register(Context app, String source) {
        if (ready || app == null || !Protocol.HOME.equals(app.getPackageName())) return;
        try {
            app.registerReceiver(new Bridge(), new IntentFilter(Protocol.ACTION),
                    Protocol.PERMISSION, null, Context.RECEIVER_EXPORTED);
            ready = true;
            log("02 接收器已注册 · " + source);
        } catch (Throwable e) {
            log("02 注册失败 · " + e.getClass().getSimpleName());
        }
    }

    public void handleLoadPackage(LoadPackageParam p) {
        if (!Protocol.HOME.equals(p.packageName)) return;
        log("01 模块加载 · " + p.processName);
        if (!Protocol.HOME.equals(p.processName) || android.os.Process.myUid() >= 100000) {
            log("跳过辅助进程或非主用户");
            return;
        }
        // Run after the current application bind finishes, independently of Launcher methods.
        new Handler(Looper.getMainLooper()).post(() -> {
            try {
                Context app = AndroidAppHelper.currentApplication();
                if (app == null) log("应用上下文尚未就绪");
                else register(app, "Application");
            } catch (Throwable e) {
                log("获取桌面上下文失败 · " + e.getClass().getSimpleName());
            }
        });
        try {
            XposedHelpers.findAndHookMethod("com.miui.home.launcher.Launcher", p.classLoader,
                    "registerBroadcastReceivers", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        register(((Context) param.thisObject).getApplicationContext(), "Launcher");
                    } catch (Throwable e) {
                        log("桌面回调失败 · " + e.getClass().getSimpleName());
                    }
                }
            });
        } catch (Throwable e) {
            log("桌面注册方法不可用 · " + e.getClass().getSimpleName());
        }
    }

    private static final class Bridge extends BroadcastReceiver {
        private static void fail(ResultReceiver reply, String error) {
            log(error);
            Bundle data = new Bundle();
            data.putString("error", error);
            reply.send(2, data);
        }

        @Override public void onReceive(Context context, Intent intent) {
            if (!Protocol.ACTION.equals(intent.getAction())) return;
            ResultReceiver reply = intent.getParcelableExtra("reply", ResultReceiver.class);
            if (reply == null) return;
            log("03 收到请求");
            reply.send(0, null);
            String step = "读取隐藏名单";
            try {
                SecurityManager service = (SecurityManager) context.getSystemService("security");
                String pkg = intent.getStringExtra("pkg");
                boolean hide = intent.getBooleanExtra("hide", false);
                if (pkg != null && (!Protocol.allowed(pkg) || !intent.hasExtra("hide")
                        || (hide && context.getPackageManager().getLaunchIntentForPackage(pkg) == null))) {
                    fail(reply, "此应用不支持操作");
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
                    fail(reply, "系统名单未更新，请刷新核对");
                    return;
                }
                Bundle result = new Bundle();
                result.putStringArrayList("names", names);
                reply.send(1, result);
                log(pkg == null ? "04 已返回名单" : "04 已核对变更");
            } catch (Throwable e) {
                fail(reply, step + "失败 · " + e.getClass().getSimpleName());
            }
        }
    }
}
