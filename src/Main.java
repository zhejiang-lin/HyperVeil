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
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import java.util.*;

public final class Main extends Activity {
    private static final int INK = 0xff143d40, MUTED = 0xff526d70, GREEN = 0xff006d5b;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String,String> apps = new LinkedHashMap<>();
    private final List<String> rows = new ArrayList<>();
    private final Set<String> hidden = new HashSet<>();
    private static final String SETTINGS = "de.robv.android.xposed.category.MODULE_SETTINGS";
    private final Map<String,AppGroup> groups = new HashMap<>();
    private final Map<String,ComponentName> settingsOnly = new HashMap<>();
    private final Map<AppGroup,Button> tabs = new EnumMap<>(AppGroup.class);
    private AppGroup selected = AppGroup.ALL;
    private ListView list;
    private volatile int scan;
    private final Set<String> noIcon = new HashSet<>();
    private Map<String,Long> versions = Collections.emptyMap();
    private Map<String,AppGroup> cached = Collections.emptyMap();
    private final Runnable reload = () -> {
        load();
        updateStates();
    };
    private final BroadcastReceiver changes = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            handler.removeCallbacks(reload);
            handler.postDelayed(reload, 350);
        }
    };
    private final AppAdapter adapter = new AppAdapter();
    private TextView status;
    private EditText search;
    private Button filter;
    private boolean onlyHidden, connected, busy;
    private int sequence;
    private LinearLayout moduleBar;
    private Button stateButton;
    private TextView summary, systemWarning;
    private Set<String> protectedApps = Collections.emptySet();
    private Map<String,Boolean> states = Collections.emptyMap();
    private boolean reading, readFailed;
    private SharedPreferences prefs;

    private void updateStates() {
        if (reading || !prefs.getBoolean("moduleStatus", false)) return;
        reading = true;
        readFailed = false;
        render();
        String apk = getApplicationInfo().sourceDir;
        new Thread(() -> {
            Map<String,Boolean> result = null;
            try {
                result = ModuleState.read(apk);
            } catch (Exception ignored) {
                // An unreadable database is not evidence that a module is disabled.
            }
            Map<String,Boolean> loaded = result;
            handler.post(() -> {
                if (isDestroyed()) return;
                reading = false;
                readFailed = loaded == null;
                states = loaded != null && prefs.getBoolean("moduleStatus", false)
                        ? loaded : Collections.emptyMap();
                render();
            });
        }, "ModuleStatus").start();
    }

    private void toggleStatus() {
        if (prefs.getBoolean("moduleStatus", false)) {
            prefs.edit().putBoolean("moduleStatus", false).apply();
            states = Collections.emptyMap();
            readFailed = false;
            render();
            return;
        }
        new AlertDialog.Builder(this).setTitle("读取 LSPosed 启用状态？")
                .setMessage("需要在 KernelSU 中授权 HyperVeil。仅在本机读取模块包名和启用开关，不修改配置。关闭读取后可在 KernelSU 撤销授权。")
                .setNegativeButton("取消", null)
                .setPositiveButton("开启读取", (d,w) -> {
                    prefs.edit().putBoolean("moduleStatus", true).apply();
                    updateStates();
                }).show();
    }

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
    private LinearLayout appPage;
    private About aboutPage;
    private TextView appsTab, aboutTab;
    private final OnBackInvokedCallback backToApps = () -> showAbout(false);

    private TextView navItem(String title, String iconName, boolean about) {
        TextView item = label(title, 12, MUTED);
        item.setGravity(Gravity.CENTER);
        item.setMinHeight(dp(54));
        item.setPadding(0,dp(5),0,dp(5));
        item.setCompoundDrawablePadding(dp(2));
        int icon = getResources().getIdentifier(iconName, "drawable", getPackageName());
        item.setCompoundDrawablesWithIntrinsicBounds(0,icon,0,0);
        item.setFocusable(true);
        item.setOnClickListener(v -> showAbout(about));
        return item;
    }

    private void markTab(TextView item, boolean active) {
        item.setSelected(active);
        item.setTextColor(active ? GREEN : MUTED);
        item.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        item.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(active ? GREEN : MUTED));
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(18));
        background.setColor(active ? 0xffddf3eb : 0x00000000);
        item.setBackground(background);
    }

    private void showAbout(boolean about) {
        if (about == (aboutPage.getVisibility() == View.VISIBLE)) return;
        if (about) {
            search.clearFocus();
            getWindow().getInsetsController().hide(WindowInsets.Type.ime());
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, backToApps);
        } else {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backToApps);
        }
        appPage.setVisibility(about ? View.INVISIBLE : View.VISIBLE);
        aboutPage.setVisibility(about ? View.VISIBLE : View.INVISIBLE);
        markTab(appsTab, !about);
        markTab(aboutTab, about);
    }

    private void attachPages(LinearLayout apps, boolean startAbout) {
        appPage = apps;
        aboutPage = new About(this);
        aboutPage.setVisibility(View.INVISIBLE);
        FrameLayout pages = new FrameLayout(this);
        pages.addView(appPage);
        pages.addView(aboutPage);
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(0xfff6faf9);
        shell.addView(pages, new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bar = line();
        bar.setBackgroundColor(0xffffffff);
        bar.setElevation(dp(4));
        appsTab = navItem("应用", "nav_apps", false);
        aboutTab = navItem("关于", "nav_info", true);
        bar.addView(appsTab,fill());
        bar.addView(aboutTab,fill());
        shell.addView(bar,-1,-2);
        shell.setOnApplyWindowInsetsListener((v,w) -> {
            android.graphics.Insets i = w.getInsets(WindowInsets.Type.systemBars() |
                    WindowInsets.Type.displayCutout());
            boolean typing = w.isVisible(WindowInsets.Type.ime());
            v.setPadding(i.left, i.top, i.right, typing ? w.getInsets(WindowInsets.Type.ime()).bottom : 0);
            bar.setVisibility(typing ? View.GONE : View.VISIBLE);
            bar.setPadding(dp(18),dp(6),dp(18),i.bottom+dp(6));
            return w;
        });
        markTab(appsTab, true);
        markTab(aboutTab, false);
        setContentView(shell);
        if (startAbout) showAbout(true);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("about", aboutTab.isSelected());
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
        root.setPadding(dp(16),dp(12),dp(16),0);
        LinearLayout header = line();
        TextView title = label("HyperVeil", 29, INK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, fill());
        header.addView(button("刷新", v -> { if (!busy) { cached = Collections.emptyMap(); load(); updateStates(); request(null, false); } }));
        root.addView(header);
        status = label("正在连接手机管家…", 14, MUTED);
        status.setPadding(0,dp(6),0,dp(14));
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
        LinearLayout categories = line();
        categories.setPadding(0,dp(10),0,dp(6));
        for (AppGroup group : AppGroup.values()) {
            Button tab = button(group.title, v -> {
                selected = group;
                render();
                list.setSelection(0);
            });
            tab.setPadding(0,0,0,0);
            tab.setAllCaps(false);
            tab.setTextSize(13);
            tab.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,-2,1);
            params.setMargins(dp(2),0,dp(2),0);
            categories.addView(tab, params);
            tabs.put(group, tab);
        }
        root.addView(categories);
        prefs = getSharedPreferences("display", MODE_PRIVATE);
        moduleBar = line();
        summary = label("", 13, MUTED);
        moduleBar.addView(summary, fill());
        stateButton = button("读取状态", v -> toggleStatus());
        moduleBar.addView(stateButton);
        root.addView(moduleBar);
        moduleBar.setVisibility(View.GONE);
        systemWarning = label("系统应用已保护 · 卸载可能导致系统功能异常，已禁用卸载。", 13, 0xff815619);
        systemWarning.setPadding(dp(10),dp(10),dp(10),dp(10));
        GradientDrawable notice = new GradientDrawable();
        notice.setColor(0xfffff2d9);
        notice.setCornerRadius(dp(12));
        systemWarning.setBackground(notice);
        systemWarning.setVisibility(View.GONE);
        root.addView(systemWarning);
        list = new ListView(this);
        list.setDivider(null);
        list.setAdapter(adapter);
        root.addView(list, new LinearLayout.LayoutParams(-1,0,1));
        TextView empty = label("没有匹配的应用", 16, MUTED);
        empty.setGravity(Gravity.CENTER);
        root.addView(empty, new LinearLayout.LayoutParams(-1,0,1));
        list.setEmptyView(empty);
        attachPages(root, state != null && state.getBoolean("about"));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int a,int b,int c) {}
            public void onTextChanged(CharSequence s,int a,int b,int c) {}
            public void afterTextChanged(Editable s) { render(); }
        });
    }

    @Override protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filter.addDataScheme("package");
        registerReceiver(changes, filter, Context.RECEIVER_NOT_EXPORTED);
        load();
    }

    @Override protected void onStop() {
        unregisterReceiver(changes);
        handler.removeCallbacks(reload);
        ++scan;
        super.onStop();
    }

    // HyperOS ships removable preloads here, without FLAG_SYSTEM after installation.
    private static Set<String> preloads;
    private static synchronized Set<String> preloadNames(PackageManager pm) {
        if (preloads != null) return preloads;
        Set<String> names = new HashSet<>();
        java.io.File[] dirs = new java.io.File("/product/data-app").listFiles();
        if (dirs != null) for (java.io.File dir : dirs) {
            java.io.File[] apks = dir.listFiles((d, name) -> name.endsWith(".apk"));
            if (apks == null) continue;
            for (java.io.File apk : apks) {
                try {
                    PackageInfo info = pm.getPackageArchiveInfo(apk.getPath(), 0);
                    if (info != null) names.add(info.packageName);
                } catch (RuntimeException ignored) {
                    // A vendor archive may be inaccessible to third-party apps.
                }
            }
        }
        return preloads = Collections.unmodifiableSet(names);
    }

    private void load() {
        PackageManager pm = getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        int generation = ++scan;
        Map<String,Long> last = versions;
        Map<String,AppGroup> prior = cached;
        new Thread(() -> {
            Set<String> factory = preloadNames(pm);
            Set<String> protectedSet = new HashSet<>(factory);
            Map<String,String> found = new HashMap<>();
            Map<String,AppGroup> kinds = new HashMap<>();
            Map<String,Long> updates = new HashMap<>();
            Map<String,ComponentName> extra = new HashMap<>();
            Set<String> headless = new HashSet<>();
            Intent settings = new Intent(Intent.ACTION_MAIN).addCategory(SETTINGS);
            for (ResolveInfo r : pm.queryIntentActivities(settings, 0)) {
                ActivityInfo info = r.activityInfo;
                if (Protocol.allowed(info.packageName) && info.exported)
                    extra.put(info.packageName, new ComponentName(info.packageName, info.name));
            }
            Map<String,ApplicationInfo> visible = new HashMap<>();
            for (ResolveInfo r : pm.queryIntentActivities(query, PackageManager.GET_META_DATA)) {
                String pkg = r.activityInfo.packageName;
                if (!Protocol.allowed(pkg)) continue;
                found.putIfAbsent(pkg, r.loadLabel(pm).toString());
                visible.put(pkg, r.activityInfo.applicationInfo);
                if (isSystem(r.activityInfo.applicationInfo)) protectedSet.add(pkg);
            }
            for (PackageInfo info : pm.getInstalledPackages(PackageManager.GET_META_DATA)) {
                if (generation != scan) return;
                String pkg = info.packageName;
                ApplicationInfo app = info.applicationInfo;
                if (app == null || !Protocol.allowed(pkg)) continue;
                if (isSystem(app)) protectedSet.add(pkg);
                AppGroup kind = Objects.equals(last.get(pkg), info.lastUpdateTime) ? prior.get(pkg) : null;
                if (kind == null) kind = category(app, factory.contains(pkg));
                if (extra.containsKey(pkg)) kind = AppGroup.MODULE;
                kinds.put(pkg, kind);
                updates.put(pkg, info.lastUpdateTime);
                if (found.containsKey(pkg)) extra.remove(pkg);
                else if (kind == AppGroup.MODULE) {
                    headless.add(pkg);
                    found.put(pkg, app.loadLabel(pm).toString());
                }
            }
            // Some ROMs expose fewer packages in the inventory than in launcher queries.
            for (String pkg : visible.keySet()) {
                if (!kinds.containsKey(pkg)) {
                    boolean module = extra.remove(pkg) != null;
                    kinds.put(pkg, module ? AppGroup.MODULE : category(visible.get(pkg), factory.contains(pkg)));
                }
            }
            List<String> sorted = new ArrayList<>(found.keySet());
            java.text.Collator order = java.text.Collator.getInstance(Locale.CHINA);
            sorted.sort((a,b) -> order.compare(found.get(a), found.get(b)));
            runOnUiThread(() -> {
                if (isDestroyed() || generation != scan) return;
                protectedApps = protectedSet;
                versions = updates;
                cached = kinds;
                noIcon.clear();
                noIcon.addAll(headless);
                groups.clear();
                groups.putAll(kinds);
                settingsOnly.clear();
                settingsOnly.putAll(extra);
                apps.clear();
                for (String pkg : sorted) apps.put(pkg, found.get(pkg));
                render();
            });
        }).start();
    }

    private static boolean isSystem(ApplicationInfo app) {
        return (app.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
    }

    private static AppGroup category(ApplicationInfo app, boolean preinstalled) {
        boolean system = preinstalled || isSystem(app);
        boolean module = (app.metaData != null && app.metaData.getBoolean("xposedmodule"))
                || AppGroup.hasEntry(app.publicSourceDir);
        if (!module && app.splitPublicSourceDirs != null) {
            for (String path : app.splitPublicSourceDirs) {
                if (AppGroup.hasEntry(path)) { module = true; break; }
            }
        }
        return AppGroup.classify(module, system);
    }

    @Override protected void onResume() {
        super.onResume();
        updateStates();
        if (!busy && (sequence == 0 || connected)) request(null, false);
    }

    private void request(String pkg, boolean hide) {
        if (busy || (pkg != null && !connected)) return;
        busy = true;
        int id = ++sequence;
        status.setText(pkg == null ? "v0.1.7 · 正在读取系统名单…" : "正在更新并核对系统名单…");
        render();
        Intent i = new Intent(Protocol.ACTION).setPackage(Protocol.CENTER)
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
                    status.setText("手机管家已收到请求，等待系统返回…");
                } else if (code == 1 && data != null) {
                    finishRequest(id, data.getStringArrayList("names"), "手机管家返回的名单无效");
                } else {
                    finishRequest(id, null, data == null ? "手机管家返回异常" : data.getString("error"));
                }
            }
        }
        Reply reply = new Reply();
        // The receiver can load the framework ResultReceiver, not our local Reply subclass.
        Parcel parcel = Parcel.obtain();
        try {
            reply.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            i.putExtra("reply", ResultReceiver.CREATOR.createFromParcel(parcel));
        } finally {
            parcel.recycle();
        }
        handler.postDelayed(() -> finishRequest(id, null, reply.received ?
                "手机管家已收到请求，系统结果超时。请刷新核对。" :
                "未收到手机管家回执。请检查 LSPosed 中的手机管家作用域，打开手机管家后再刷新。"), 6000);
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
            status.setText("手机管家已连接  ·  隐藏图标不会锁定应用");
        } else {
            onlyHidden = false;
            status.setText(error != null ? error :
                    "手机管家未响应，请检查模块作用域。");
        }
        render();
    }

    private void render() {
        filter.setEnabled(connected && !busy);
        filter.setText(onlyHidden ? "取消筛选" : "只看已隐藏");
        String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        rows.clear();
        Set<String> all = new LinkedHashSet<>(hidden);
        all.addAll(apps.keySet());
        int[] counts = new int[AppGroup.values().length];
        for (String p : all) {
            AppGroup kind = groups.get(p);
            if (!AppGroup.ALL.matches(kind, apps.getOrDefault(p,""), p, q, onlyHidden, hidden.contains(p))) continue;
            counts[AppGroup.ALL.ordinal()]++;
            if (kind != null) counts[kind.ordinal()]++;
            if (selected == AppGroup.ALL || selected == kind) rows.add(p);
        }
        for (AppGroup group : AppGroup.values()) {
            Button tab = tabs.get(group);
            boolean active = selected == group;
            tab.setText(group.title + "\n" + counts[group.ordinal()]);
            tab.setSelected(active);
            tab.setTextColor(active ? 0xffffffff : INK);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(active ? GREEN : 0xffe4efec);
            bg.setCornerRadius(dp(12));
            tab.setBackground(bg);
        }
        systemWarning.setVisibility(selected == AppGroup.SYSTEM ? View.VISIBLE : View.GONE);
        moduleBar.setVisibility(selected == AppGroup.MODULE ? View.VISIBLE : View.GONE);
        if (selected == AppGroup.MODULE) {
            boolean enabled = prefs.getBoolean("moduleStatus", false);
            stateButton.setText(enabled ? "关闭读取" : "读取状态");
            int on = 0, off = 0;
            for (String pkg : rows) {
                Boolean state = states.get(pkg);
                if (state != null) { if (state) on++; else off++; }
            }
            summary.setText(!enabled ? "启用状态需 Root 读取" : reading ? "正在读取模块开关…" :
                    readFailed ? "读取失败，请检查 Root 授权后刷新" :
                    "已启用 " + on + " · 未启用 " + off + " · 未知 " + (rows.size()-on-off));
        }
        adapter.notifyDataSetChanged();
    }

    private void open(String pkg) {
        try {
            ComponentName settings = settingsOnly.get(pkg);
            Intent i = settings == null ? getPackageManager().getLaunchIntentForPackage(pkg) :
                    new Intent(Intent.ACTION_MAIN).addCategory(SETTINGS).setComponent(settings);
            if (i == null) throw new ActivityNotFoundException();
            startActivity(i);
        } catch (RuntimeException e) {
            Toast.makeText(this, "无法打开，请检查应用是否可用", Toast.LENGTH_SHORT).show();
        }
    }

    private void uninstall(String pkg) {
        if (!Protocol.allowed(pkg) || !groups.containsKey(pkg) || protectedApps.contains(pkg)) return;
        android.net.Uri uri = android.net.Uri.fromParts("package", pkg, null);
        try {
            ApplicationInfo app = getPackageManager().getApplicationInfo(pkg, 0);
            if (isSystem(app) || preloadNames(getPackageManager()).contains(pkg)) return;
            Intent details = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri);
            Intent remove = new Intent(Intent.ACTION_DELETE, uri);
            if (remove.resolveActivity(getPackageManager()) == null) startActivity(details);
            else startActivity(remove);
        } catch (PackageManager.NameNotFoundException e) {
            load();
        } catch (RuntimeException e) {
            Toast.makeText(this, "无法打开系统卸载页，请在应用管理中查看", Toast.LENGTH_SHORT).show();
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
            if (groups.get(pkg) == AppGroup.MODULE) {
                Boolean enabled = states.get(pkg);
                String text = enabled == null ? "状态未知" : enabled ? "已启用" : "未启用";
                TextView badge = label(text, 12, Boolean.TRUE.equals(enabled) ? GREEN : MUTED);
                badge.setTypeface(Typeface.DEFAULT_BOLD);
                info.addView(badge);
            }
            boolean locked = protectedApps.contains(pkg) || !groups.containsKey(pkg);
            if (protectedApps.contains(pkg)) info.addView(label("系统应用 · 已保护", 12, MUTED));
            row.addView(info, fill());
            boolean noEntry = noIcon.contains(pkg);
            if (!noEntry || settingsOnly.containsKey(pkg))
                row.addView(button(noEntry ? "设置" : "打开", v -> open(pkg)));
            Button change = button(hide ? "隐藏" : "恢复", v ->
                new AlertDialog.Builder(Main.this)
                    .setTitle((hide ? "隐藏" : "恢复") + "「" + name + "」的图标？")
                    .setMessage(pkg + (hide ? "\n隐藏后仍可在这里打开。卸载模块前请先恢复图标。" :
                            "\n恢复后，系统桌面将重新显示此应用。"))
                    .setNegativeButton("取消", null)
                    .setPositiveButton("确定", (d,w) -> request(pkg,hide)).show());
            boolean noIcon = hide && noEntry;
            if (noIcon) change.setText("无图标");
            change.setEnabled(!noIcon && connected && !busy);
            change.setAlpha(change.isEnabled() ? 1f : .35f);
            row.addView(change);
            Button remove = button("卸载", v -> uninstall(pkg));
            remove.setEnabled(!locked);
            remove.setTextColor(locked ? 0xffa4b1b0 : 0xffa63834);
            remove.setContentDescription((locked ? "已保护，禁止卸载 " : "卸载 ") + name);
            for (int i = 2; i < row.getChildCount(); i++) {
                row.getChildAt(i).setPadding(dp(8),0,dp(8),0);
            }
            remove.setPadding(dp(8),0,dp(8),0);
            row.addView(remove);
            return row;
        }
    }
}
