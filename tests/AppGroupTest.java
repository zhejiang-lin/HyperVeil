package io.github.zhejianglin.hyperveil;

import java.nio.file.*;
import java.util.zip.*;

public class AppGroupTest {
    public static void main(String[] args) throws Exception {
        Path apk = Files.createTempFile("hv-module-", ".apk");
        try {
            for (String marker : new String[]{"assets/xposed_init", "assets/native_init",
                    "META-INF/xposed/java_init.list", "META-INF/xposed/native_init.list",
                    "assets/random.txt"}) {
                try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(apk))) {
                    out.putNextEntry(new ZipEntry(marker));
                    out.write(1);
                }
                assert AppGroup.hasEntry(apk.toString()) == !marker.endsWith(".txt");
            }
        } finally {
            Files.deleteIfExists(apk);
        }
        assert !AppGroup.hasEntry(apk.toString());
        assert AppGroup.classify(true, true) == AppGroup.MODULE;
        assert AppGroup.classify(false, true) == AppGroup.SYSTEM;
        assert AppGroup.classify(false, false) == AppGroup.USER;
        assert AppGroup.MODULE.matches(AppGroup.MODULE, "Example", "any.new.app", "new", true, true);
        assert !AppGroup.SYSTEM.matches(AppGroup.MODULE, "Example", "any.new.app", "", false, false);
        assert !AppGroup.ALL.matches(AppGroup.MODULE, "Example", "any.new.app", "", true, false);
        System.out.println("App group tests passed");
    }
}
