package io.github.zhejianglin.hyperveil;

import android.app.Application;
import android.app.Instrumentation;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import io.github.libxposed.api.XposedModule;
import java.util.ArrayList;
import miui.security.SecurityManager;

public final class HomeHook extends XposedModule {
    private boolean ready;
    private String process;

    private void trace(String message) {
        log(Log.INFO, "HyperVeil", "HyperVeil 0.1.3 | " + message);
    }

    @Override public void onModuleLoaded(ModuleLoadedParam param) {
        process = param.getProcessName();
        trace("00 模块入口 · " + process);
    }

    @Override public void onPackageReady(PackageReadyParam param) {
        if (!Protocol.HOME.equals(param.getPackageName())) return;
        trace("01 桌面包已就绪 · " + process);
        if (!Protocol.HOME.equals(process) || android.os.Process.myUid() >= 100000) {
            trace("跳过辅助进程或非主用户");
            return;
        }
        try {
            Class<?> launcher = param.getClassLoader().loadClass("com.miui.home.launcher.Launcher");
            hook(launcher.getDeclaredMethod("registerBroadcastReceivers")).intercept(chain -> {
                Object result = chain.proceed();
                register((Context) chain.getThisObject(), "Launcher");
                return result;
            });
        } catch (Throwable e) {
            trace("桌面注册方法不可用 · " + e.getClass().getSimpleName());
        }
        try {
            hook(Instrumentation.class.getDeclaredMethod("callApplicationOnCreate", Application.class))
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        register((Application) chain.getArg(0), "Application");
                        return result;
                    });
        } catch (Throwable e) {
            trace("应用启动回调不可用 · " + e.getClass().getSimpleName());
        }
    }

    private synchronized void register(Context context, String source) {
        if (ready || context == null) return;
        try {
            Context app = context.getApplicationContext();
            if (app == null || !Protocol.HOME.equals(app.getPackageName())) return;
            app.registerReceiver(new Bridge(), new IntentFilter(Protocol.ACTION),
                    Protocol.PERMISSION, null, Context.RECEIVER_EXPORTED);
            ready = true;
            trace("02 接收器已注册 · " + source);
        } catch (Throwable e) {
            trace("02 注册失败 · " + e.getClass().getSimpleName());
        }
    }

    private final class Bridge extends BroadcastReceiver {
        private void fail(ResultReceiver reply, String error) {
            trace(error);
            Bundle data = new Bundle();
            data.putString("error", error);
            reply.send(2, data);
        }

        @Override public void onReceive(Context context, Intent intent) {
            if (!Protocol.ACTION.equals(intent.getAction())) return;
            ResultReceiver reply = intent.getParcelableExtra("reply", ResultReceiver.class);
            if (reply == null) return;
            trace("03 收到请求");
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
                trace(pkg == null ? "04 已返回名单" : "04 已核对变更");
            } catch (Throwable e) {
                fail(reply, step + "失败 · " + e.getClass().getSimpleName());
            }
        }
    }
}
