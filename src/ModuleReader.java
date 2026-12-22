package io.github.zhejianglin.hyperveil;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

// Invoked only by the optional, read-only root helper. No caller-supplied SQL or paths.
public final class ModuleReader {
    public static void main(String[] args) {
        String dbPath = "/data/adb/lspd/config/modules_config.db";
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(dbPath, null,
                SQLiteDatabase.OPEN_READONLY | SQLiteDatabase.NO_LOCALIZED_COLLATORS,
                broken -> { /* Never attempt repair or deletion. */ })) {
            if (!db.isReadOnly()) throw new IllegalStateException();
            String table;
            try (Cursor tables = db.rawQuery("SELECT name FROM sqlite_master " +
                    "WHERE name IN ('modules_state','modules') ORDER BY name DESC", null)) {
                if (!tables.moveToFirst()) throw new IllegalStateException();
                table = tables.getString(0);
            }
            if (!table.equals("modules_state") && !table.equals("modules")) throw new IllegalStateException();
            try (Cursor rows = db.rawQuery("SELECT module_pkg_name, enabled FROM " + table +
                    " WHERE module_pkg_name != 'lspd'", null)) {
                while (rows.moveToNext()) {
                    String pkg = rows.getString(0);
                    String enabled = rows.getString(1);
                    if (pkg != null && pkg.matches("[a-zA-Z0-9_.]+") &&
                            ("0".equals(enabled) || "1".equals(enabled)))
                        System.out.println("HV " + enabled + " " + pkg);
                }
            }
            System.out.println("HV DONE");
        } catch (RuntimeException e) {
            System.out.println("HV ERROR " + e.getClass().getSimpleName());
            System.exit(1);
        }
    }
}
