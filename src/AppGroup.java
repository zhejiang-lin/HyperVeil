package io.github.zhejianglin.hyperveil;

import java.io.IOException;
import java.util.Locale;
import java.util.zip.ZipFile;

enum AppGroup {
    ALL("全部"), USER("普通应用"), MODULE("LSP 模块"), SYSTEM("系统应用");

    final String title;
    AppGroup(String title) { this.title = title; }

    static boolean hasEntry(String path) {
        if (path == null) return false;
        try (ZipFile apk = new ZipFile(path)) {
            return apk.getEntry("assets/xposed_init") != null
                    || apk.getEntry("assets/native_init") != null
                    || apk.getEntry("META-INF/xposed/java_init.list") != null
                    || apk.getEntry("META-INF/xposed/native_init.list") != null;
        } catch (IOException | SecurityException ignored) {
            return false;
        }
    }

    static AppGroup classify(boolean module, boolean system) {
        if (module) return MODULE;
        return system ? SYSTEM : USER;
    }

    boolean matches(AppGroup kind, String name, String pkg, String query,
                    boolean hiddenOnly, boolean hidden) {
        return (this == ALL || this == kind) && (!hiddenOnly || hidden)
                && (query.isEmpty() || (name + " " + pkg).toLowerCase(Locale.ROOT).contains(query));
    }
}
