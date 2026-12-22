package io.github.zhejianglin.hyperveil;

import java.util.ArrayList;
import miui.security.SecurityManager;

final class Privacy {
    private final SecurityManager service;
    private final Runnable refresh;
    String step = "读取隐藏名单";

    Privacy(SecurityManager service, Runnable refresh) {
        this.service = service;
        this.refresh = refresh;
    }

    ArrayList<String> apply(String pkg, boolean hide) {
        step = "读取隐藏名单";
        ArrayList<String> names = new ArrayList<>(service.getAllPrivacyApps(0));
        if (pkg == null || names.contains(pkg) == hide) return names;
        if (!Protocol.allowed(pkg)) throw new IllegalArgumentException();
        step = "写入系统名单";
        service.setPrivacyApp(pkg, 0, hide);
        step = "通知桌面刷新";
        refresh.run();
        step = "核对系统名单";
        names = new ArrayList<>(service.getAllPrivacyApps(0));
        return names.contains(pkg) == hide ? names : null;
    }
}
