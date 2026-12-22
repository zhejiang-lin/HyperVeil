package io.github.zhejianglin.hyperveil;

final class Version {
    private static String[] parts(String value) {
        if (!value.matches("[vV]?[0-9]{1,9}([.][0-9]{1,9}){2}"))
            throw new IllegalArgumentException("Unexpected version");
        return value.replaceFirst("^[vV]", "").split("[.]");
    }

    static int compare(String remote, String installed) {
        String[] a = parts(remote), b = parts(installed);
        for (int i = 0; i < a.length; i++) {
            int delta = Integer.compare(Integer.parseInt(a[i]), Integer.parseInt(b[i]));
            if (delta != 0) return delta;
        }
        return 0;
    }
}
