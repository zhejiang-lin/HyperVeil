package io.github.zhejianglin.hyperveil;

import java.util.*;

public class PrivacyTest {
    static class Fake extends miui.security.SecurityManager {
        List<String> names = new ArrayList<>(List.of("existing.app"));
        int writes, refreshes;
        boolean ignore;
        public List<String> getAllPrivacyApps(int user) {
            assert user == 0;
            return names;
        }
        public void setPrivacyApp(String pkg, int user, boolean hide) {
            assert user == 0;
            writes++;
            if (ignore) return;
            if (hide) names.add(pkg);
            else names.remove(pkg);
        }
    }

    public static void main(String[] args) {
        Fake fake = new Fake();
        Privacy op = new Privacy(fake, () -> fake.refreshes++);
        assert op.apply(null, false).equals(List.of("existing.app"));
        assert op.apply("demo.app", true).contains("demo.app");
        op.apply("demo.app", true);
        assert fake.writes == 1 && fake.refreshes == 1;
        assert op.apply("demo.app", false).equals(List.of("existing.app"));
        for (String pkg : Protocol.BLOCKED) {
            try {
                op.apply(pkg, true);
                throw new AssertionError(pkg);
            } catch (IllegalArgumentException expected) {}
        }
        assert fake.writes == 2;
        fake.ignore = true;
        assert op.apply("demo.app", true) == null;
        System.out.println("Privacy tests passed");
    }
}
