package io.github.zhejianglin.hyperveil;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class Main extends Activity {
    private static final int INK = 0xff143d40, MUTED = 0xff526d70, GREEN = 0xff006d5b;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String,String> apps = new LinkedHashMap<>();
    private final List<String> rows = new ArrayList<>();
    private final Set<String> hidden = new HashSet<>();
    private final AppAdapter adapter = new AppAdapter();
    private TextView status, nativeStatus;
    private EditText search;
    private Button filter;
    private boolean onlyHidden, connected, busy;
    private int sequence;

    private int dp(int x) { return Math.round(x * getResources().getDisplayMetrics().density); }
    private LinearLayout line() {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    private TextView label(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(color);
        t.setTextSize(size);
        return t;
    }
    private Button button(String value, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextColor(GREEN);
        b.setTextSize(14);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(12),0,dp(12),0);
        b.setBackgroundResource(android.R.drawable.list_selector_background);
        b.setOnClickListener(action);
        return b;
    }
    private LinearLayout.LayoutParams fill() {
        return new LinearLayout.LayoutParams(0, -2, 1);
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = line();
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xfff6faf9);
        getWindow().setDecorFitsSystemWindows(false);
        getWindow().getDecorView();
        getWindow().getInsetsController().setSystemBarsAppearance(
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
        root.setOnApplyWindowInsetsListener((v,w) -> {
            android.graphics.Insets i = w.getInsets(WindowInsets.Type.systemBars() |
                    WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(i.left+dp(16), i.top+dp(12), i.right+dp(16), i.bottom);
            return w;
        });
        LinearLayout header = line();
        TextView title = label("HyperVeil", 29, INK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, fill());
        header.addView(button("刷新", v -> { if (!busy) { load(); request(null, false); } }));
        root.addView(header);
        status = label("正在连接系统桌面…", 14, MUTED);
        status.setPadding(0,dp(6),0,dp(14));
        nativeStatus = label("v0.1.3 · 检查桌面原生入口…", 14, GREEN);
        root.addView(nativeStatus);
        root.addView(status);
        LinearLayout tools = line();
        search = new EditText(this);
        search.setSingleLine();
        search.setHint("搜索名称或包名");
        search.setTextSize(15);
        search.setTextColor(INK);
        search.setHintTextColor(MUTED);
        search.setPadding(dp(12),0,dp(12),0);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xffe4efec);
        bg.setCornerRadius(dp(14));
        search.setBackground(bg);
        tools.addView(search, new LinearLayout.LayoutParams(0,dp(46),1));
        filter = button("只看已隐藏", v -> { onlyHidden = !onlyHidden; render(); });
        tools.addView(filter);
        root.addView(tools);
        ListView list = new ListView(this);
        list.setDivider(null);
        list.setAdapter(adapter);
        root.addView(list, new LinearLayout.LayoutParams(-1,0,1));
        TextView empty = label("没有匹配的应用", 16, MUTED);
        empty.setGravity(Gravity.CENTER);
        root.addView(empty, new LinearLayout.LayoutParams(-1,0,1));
        list.setEmptyView(empty);
        setContentView(root);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int a,int b,int c) {}
            public void onTextChanged(CharSequence s,int a,int b,int c) {}
            public void afterTextChanged(Editable s) { render(); }
        });
        load();
    }

    private void load() {
        PackageManager pm = getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        new Thread(() -> {
            Map<String,String> found = new HashMap<>();
            for (ResolveInfo r : pm.queryIntentActivities(query, 0)) {
                String pkg = r.activityInfo.packageName;
                if (Protocol.allowed(pkg)) found.put(pkg, r.loadLabel(pm).toString());
            }
            List<String> sorted = new ArrayList<>(found.keySet());
            java.text.Collator order = java.text.Collator.getInstance(Locale.CHINA);
            sorted.sort((a,b) -> order.compare(found.get(a), found.get(b)));
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                apps.clear();
                for (String pkg : sorted) apps.put(pkg, found.get(pkg));
                render();
            });
        }).start();
    }

    @Override protected void onResume() {
        super.onResume();
        if (!busy && (sequence == 0 || connected)) request(null, false);
    }

    private void request(String pkg, boolean hide) {
        if (busy || (pkg != null && !connected)) return;
        busy = true;
        int id = ++sequence;
        if (pkg == null) {
            nativeStatus.setText("v0.1.3 · 检查桌面原生入口…");
            new Thread(() -> {
                String result = NativeStatus.read(getPackageManager());
                handler.post(() -> {
                    if (!isDestroyed() && id == sequence) nativeStatus.setText("v0.1.3 · " + result);
                });
            }, "HyperVeilStatus").start();
        }
        status.setText(pkg == null ? "v0.1.3 · 正在读取系统名单…" : "正在更新并核对系统名单…");
        render();
        Intent i = new Intent(Protocol.ACTION).setPackage(Protocol.HOME)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_RECEIVER_REGISTERED_ONLY);
        if (pkg != null) i.putExtra("pkg", pkg).putExtra("hide", hide);
        if (checkSelfPermission(Protocol.PERMISSION) != PackageManager.PERMISSION_GRANTED) {
            finishRequest(id, null, "本机签名权限检查失败，请核对安装版本");
            return;
        }
        class Reply extends ResultReceiver {
            boolean received;
            Reply() { super(handler); }
            @Override protected void onReceiveResult(int code, Bundle data) {
                if (isDestroyed() || id != sequence || !busy) return;
                if (code == 0) {
                    received = true;
                    status.setText("桌面已收到请求，等待系统返回…");
                } else if (code == 1 && data != null) {
                    finishRequest(id, data.getStringArrayList("names"), "桌面返回的名单无效");
                } else {
                    finishRequest(id, null, data == null ? "桌面返回异常" : data.getString("error"));
                }
            }
        }
        Reply reply = new Reply();
        // The launcher can load the framework ResultReceiver, not our local Reply subclass.
        Parcel parcel = Parcel.obtain();
        try {
            reply.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            i.putExtra("reply", ResultReceiver.CREATOR.createFromParcel(parcel));
        } finally {
            parcel.recycle();
        }
        handler.postDelayed(() -> finishRequest(id, null, reply.received ?
                "桌面已收到请求，系统结果超时。请刷新核对。" :
                "隐藏名单未连接，隐藏和恢复暂不可用。"), 6000);
        try {
            sendBroadcast(i);
        } catch (RuntimeException e) {
            finishRequest(id, null, "连接失败 · " + e.getClass().getSimpleName());
        }
    }

    private void finishRequest(int id, List<String> names, String error) {
        if (isDestroyed() || id != sequence || !busy) return;
        busy = false;
        connected = names != null;
        hidden.clear();
        if (connected) {
            for (String pkg : names) if (Protocol.allowed(pkg)) hidden.add(pkg);
            status.setText("系统桌面已连接  ·  隐藏图标不会锁定应用");
        } else {
            onlyHidden = false;
            status.setText(error != null ? error :
                    "桌面未响应。请在 LSPosed 启用 HyperVeil，勾选「系统桌面」，重启桌面后点刷新。");
        }
        render();
    }

    private void render() {
        filter.setEnabled(connected && !busy);
        filter.setText(onlyHidden ? "查看全部" : "只看已隐藏");
        String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        rows.clear();
        Set<String> all = new LinkedHashSet<>(hidden);
        all.addAll(apps.keySet());
        for (String p : all) {
            if (onlyHidden && !hidden.contains(p)) continue;
            if ((apps.getOrDefault(p,"") + " " + p).toLowerCase(Locale.ROOT).contains(q)) rows.add(p);
        }
        adapter.notifyDataSetChanged();
    }

    private void open(String pkg) {
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) throw new ActivityNotFoundException();
            startActivity(i);
        } catch (RuntimeException e) {
            Toast.makeText(this, "无法打开，请检查应用是否可用", Toast.LENGTH_SHORT).show();
        }
    }

    private final class AppAdapter extends BaseAdapter {
        public int getCount() { return rows.size(); }
        public String getItem(int pos) { return rows.get(pos); }
        public long getItemId(int pos) { return pos; }
        public View getView(int pos, View recycled, ViewGroup parent) {
            String pkg = getItem(pos);
            String name = apps.getOrDefault(pkg, pkg);
            boolean hide = !hidden.contains(pkg);
            LinearLayout row = line();
            row.setPadding(0,dp(13),0,dp(13));
            ImageView icon = new ImageView(Main.this);
            try { icon.setImageDrawable(getPackageManager().getApplicationIcon(pkg)); }
            catch (PackageManager.NameNotFoundException ignored) {}
            row.addView(icon, dp(40), dp(40));
            LinearLayout info = line();
            info.setOrientation(LinearLayout.VERTICAL);
            info.setPadding(dp(10),0,0,0);
            TextView title = label(name, 16, INK);
            TextView detail = label(hide ? pkg : "已隐藏 · " + pkg, 12, hide ? MUTED : GREEN);
            for (TextView text : new TextView[]{title,detail}) {
                text.setSingleLine();
                text.setEllipsize(TextUtils.TruncateAt.END);
                info.addView(text);
            }
            row.addView(info, fill());
            row.addView(button("打开", v -> open(pkg)));
            Button change = button(hide ? "隐藏" : "恢复", v ->
                new AlertDialog.Builder(Main.this)
                    .setTitle((hide ? "隐藏" : "恢复") + "「" + name + "」的图标？")
                    .setMessage(pkg + (hide ? "\n隐藏后仍可在这里打开。卸载模块前请先恢复图标。" :
                            "\n恢复后，系统桌面将重新显示此应用。"))
                    .setNegativeButton("取消", null)
                    .setPositiveButton("确定", (d,w) -> request(pkg,hide)).show());
            change.setEnabled(connected && !busy);
            change.setAlpha(change.isEnabled() ? 1f : .35f);
            row.addView(change);
            return row;
        }
    }
}
