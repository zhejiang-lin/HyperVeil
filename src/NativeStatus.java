package io.github.zhejianglin.hyperveil;

import android.content.pm.PackageManager;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

final class NativeStatus {
    private static final byte[] EXPECTED = "HyperVeil/0.1.3\n".getBytes(StandardCharsets.US_ASCII);

    static String read(PackageManager pm) {
        try (LocalSocket socket = new LocalSocket()) {
            int uid = pm.getPackageUid(Protocol.HOME, 0);
            socket.connect(new LocalSocketAddress(Protocol.APP + ".status.1",
                    LocalSocketAddress.Namespace.ABSTRACT));
            socket.setSoTimeout(1200);
            if (socket.getPeerCredentials().getUid() != uid) return "原生连接身份不符";
            byte[] data = new byte[EXPECTED.length];
            new DataInputStream(socket.getInputStream()).readFully(data);
            return Arrays.equals(EXPECTED, data) ? "桌面原生入口已连接" : "桌面原生版本不匹配";
        } catch (PackageManager.NameNotFoundException e) {
            return "找不到小米系统桌面";
        } catch (IOException | SecurityException e) {
            return "未确认原生连接，请查 HyperVeilNative 日志";
        }
    }
}
