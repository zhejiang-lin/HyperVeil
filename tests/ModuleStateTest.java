package io.github.zhejianglin.hyperveil;

import java.util.Map;
import java.io.*;

public class ModuleStateTest {
    private static Map<String,Boolean> parse(String input) throws IOException {
        return ModuleState.parse(new BufferedReader(new StringReader(input)));
    }

    public static void main(String[] args) throws Exception {
        Map<String,Boolean> values = parse("diagnostic\nHV 1 a.b\nHV 0 c.d\nHV DONE\n");
        assert values.get("a.b");
        assert !values.get("c.d");
        assert values.get("new.module") == null;
        for (String bad : new String[]{"HV 0 a.b\n", "HV 1 a.b\nHV 0 a.b\nHV DONE\n", "denied"}) {
            try {
                parse(bad);
                throw new AssertionError("Unreliable module state accepted");
            } catch (IOException expected) {}
        }
        System.out.println("Module status tests passed");
    }
}
