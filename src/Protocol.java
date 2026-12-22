package io.github.zhejianglin.hyperveil;

import java.util.Set;

final class Protocol {
    static final String APP = "io.github.zhejianglin.hyperveil";
    static final String HOME = "com.miui.home";
    static final String CENTER = "com.miui.securitycenter";
    static final String ACTION = APP + ".MANAGE";
    static final String PERMISSION = APP + ".CONTROL";
    static final Set<String> BLOCKED = Set.of(APP, HOME, "android", "com.android.systemui",
            "com.android.settings", CENTER, "com.android.permissioncontroller",
            "com.google.android.permissioncontroller", "org.lsposed.manager", "com.miui.packageinstaller");

    static boolean allowed(String pkg) {
        return pkg != null && !pkg.isEmpty() && !BLOCKED.contains(pkg);
    }
}
