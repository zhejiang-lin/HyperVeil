package io.github.zhejianglin.hyperveil;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

final class ModuleState {
    static Map<String,Boolean> parse(BufferedReader input) throws IOException {
        Map<String,Boolean> values = new HashMap<>();
        String line;
        while ((line = input.readLine()) != null) {
            if ("HV DONE".equals(line)) return values;
            if (line.matches("HV [01] [A-Za-z0-9_.]+")) {
                String pkg = line.substring(5);
                boolean enabled = line.charAt(3) == '1';
                Boolean old = values.put(pkg, enabled);
                if (old != null && old != enabled) throw new IOException("Conflicting module status");
            }
        }
        throw new IOException("Incomplete status");
    }

    static Map<String,Boolean> read(String apk) throws IOException, InterruptedException {
        if (!apk.startsWith("/") || apk.contains("'")) throw new IOException("Invalid APK path");
        String cmd = "CLASSPATH='" + apk + "' /system/bin/app_process / " +
                "io.github.zhejianglin.hyperveil.ModuleReader";
        Process process = new ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start();
        try {
            process.getOutputStream().close();
            FutureTask<Map<String,Boolean>> read = new FutureTask<>(() -> {
                try (BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    return parse(input);
                }
            });
            Thread drain = new Thread(read, "ModuleStatusResult");
            drain.setDaemon(true);
            drain.start();
            if (!process.waitFor(15, TimeUnit.SECONDS) || process.exitValue() != 0)
                throw new IOException("Root or database unavailable");
            return read.get(1, TimeUnit.SECONDS);
        } catch (ExecutionException | TimeoutException e) {
            throw new IOException(e);
        } finally {
            process.destroy();
        }
    }
}
