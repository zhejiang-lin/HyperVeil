package io.github.zhejianglin.hyperveil;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class ReleaseInfo {
    final String tag, title, published, notes;

    ReleaseInfo(String tag, String title, String published, String notes) {
        Version.compare(tag, tag);
        this.tag = tag;
        this.title = title.trim().isEmpty() ? "HyperVeil " + tag : title.trim();
        this.published = published;
        this.notes = notes;
    }

    String localDate(ZoneId zone) {
        try {
            return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'GMT'xxx", Locale.ROOT)
                    .withZone(zone).format(Instant.parse(published));
        } catch (java.time.DateTimeException e) {
            return "未提供";
        }
    }

    String changelog() {
        String clean = notes.replace("\r", "")
                .replaceAll("(?m)^SHA-256[ \\t]+`?[0-9a-fA-F]{64}`?[ \\t]*$", "")
                .replaceAll("(?m)^#{1,6} +", "")
                .replaceAll("(?m)^[-*] +", "•  ")
                .replace("**", "").replace("`", "")
                .replaceAll("\n{3,}", "\n\n").trim();
        return clean.isEmpty() ? "此版本未提供更新日志" : clean;
    }
}
