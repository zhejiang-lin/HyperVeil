package io.github.zhejianglin.hyperveil;

import org.json.JSONObject;
import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

final class ReleaseCheck {
    static final String PROFILE = "https://github.com/zhejiang-lin";
    static final String REPO = PROFILE + "/HyperVeil";
    static final String RELEASES = REPO + "/releases";
    private static final String API = "https://api.github.com/repos/zhejiang-lin/HyperVeil/releases/latest";

    static final class Limited extends IOException {}

    static ReleaseInfo latest() throws Exception {
        HttpsURLConnection connection = (HttpsURLConnection) new URL(API).openConnection();
        try {
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setUseCaches(false);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "HyperVeil-Android");
            int code = connection.getResponseCode();
            if (code == 403 || code == 429) throw new Limited();
            if (code != 200) throw new IOException("HTTP " + code);
            try (InputStream in = connection.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) != -1) {
                    if (out.size() + n > 1048576) throw new IOException("Response too large");
                    out.write(buf, 0, n);
                }
                JSONObject release = new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
                if (release.getBoolean("draft") || release.getBoolean("prerelease"))
                    throw new IOException("Not a stable release");
                return new ReleaseInfo(release.getString("tag_name"), release.optString("name", ""),
                        release.optString("published_at", ""), release.optString("body", ""));
            }
        } finally {
            connection.disconnect();
        }
    }
}
