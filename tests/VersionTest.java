package io.github.zhejianglin.hyperveil;

public class VersionTest {
    public static void main(String[] args) {
        assert Version.compare("v0.1.7","0.1.7") == 0;
        assert Version.compare("v0.1.6","0.1.7") < 0;
        assert Version.compare("v0.1.10","0.1.9") > 0;
        assert Version.compare("0.2.0","0.1.99") > 0;
        assert Version.compare("v1.0.0","0.99.99") > 0;
        for (String tag : new String[]{"v0.1.8-beta","v0.1.7/other","", "v0.1"}) {
            try {
                Version.compare(tag, "0.1.7");
                throw new AssertionError(tag);
            } catch (IllegalArgumentException expected) {}
        }
        ReleaseInfo sample = new ReleaseInfo("v0.1.6","", "2026-12-22T04:50:53Z",
                "## 标题\r\n- **示例**\n\nSHA-256 `" + "a".repeat(64) + "`");
        assert sample.localDate(java.time.ZoneId.of("Asia/Shanghai")).equals("2026-12-22 12:50 GMT+08:00");
        assert sample.changelog().equals("标题\n•  示例");
        assert sample.title.equals("HyperVeil v0.1.6");
        assert new ReleaseInfo("v1.0.0","","","").changelog().contains("未提供");
        System.out.println("Version tests passed");
    }
}
