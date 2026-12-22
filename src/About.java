package io.github.zhejianglin.hyperveil;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import java.time.ZoneId;

import android.view.*;
import android.widget.*;

final class About extends ScrollView {
    private final Activity host;
    private static final int INK = 0xff143d40, MUTED = 0xff526d70, GREEN = 0xff006d5b;
    private final SharedPreferences cache;
    private final TextView result, details, notes;
    private final Button check, release, expand;
    private final LinearLayout info;
    private final String installed;
    private ReleaseInfo latest;
    private boolean expanded;
    private static final int PREVIEW_LINES = 7;

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(host);
        t.setText(value);
        t.setTextColor(color);
        t.setTextSize(size);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private LinearLayout column() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }

    private Button action(String title, View.OnClickListener listener) {
        Button b = new Button(host);
        b.setAllCaps(false);
        b.setText(title);
        b.setTextSize(15);
        b.setTextColor(GREEN);
        b.setMinHeight(dp(48));
        b.setBackground(rounded(0xffddf3eb,28));
        b.setOnClickListener(listener);
        return b;
    }

    private void copy(String url) {
        host.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("GitHub", url));
    }

    private void open(String url) {
        try {
            host.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException | SecurityException e) {
            copy(url);
            Toast.makeText(host, "无法打开链接，地址已复制", Toast.LENGTH_SHORT).show();
        }
    }

    private LinearLayout link(String title, String detail, String url) {
        LinearLayout row = new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16),dp(14),dp(16),dp(14));
        row.setBackground(rounded(0xffffffff,16));
        LinearLayout labels = column();
        labels.addView(text(title,16,INK,true));
        TextView subtitle = text(detail,13,MUTED,false);
        subtitle.setPadding(0,dp(3),0,0);
        labels.addView(subtitle);
        row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        row.addView(text("↗",21,GREEN,false));
        row.setOnClickListener(v -> open(url));
        row.setOnLongClickListener(v -> { copy(url); return true; });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.topMargin = dp(9);
        row.setLayoutParams(p);
        return row;
    }

    About(Activity host) {
        super(host);
        this.host = host;
        cache = host.getSharedPreferences("release",Context.MODE_PRIVATE);
        long build;
        try {
            android.content.pm.PackageInfo pkg = host.getPackageManager().getPackageInfo(host.getPackageName(), 0);
            installed = pkg.versionName;
            build = pkg.getLongVersionCode();
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException(e);
        }
        setPadding(dp(16),dp(12),dp(16),0);
        LinearLayout body = column();
        body.setPadding(0,0,0,dp(20));
        addView(body);
        LinearLayout header = new LinearLayout(host);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(text("HyperVeil",21,INK,true),new LinearLayout.LayoutParams(0,-2,1));
        Button follow = action("关注我",v -> open(ReleaseCheck.PROFILE));
        follow.setContentDescription("在 GitHub 关注 @zhejiang-lin");
        follow.setOnLongClickListener(v -> { copy(ReleaseCheck.PROFILE); return true; });
        header.addView(follow);
        body.addView(header);
        TextView heading = text("关于",28,INK,true);
        heading.setPadding(dp(3),dp(14),0,dp(16));
        body.addView(heading);

        LinearLayout card = column();
        card.setBackground(rounded(0xffffffff,22));
        card.setPadding(dp(18),dp(19),dp(18),dp(16));
        TextView version = text("当前版本  v" + installed + "  (" + build + ")",15,INK,false);
        version.setPadding(0,0,0,dp(14));
        card.addView(version);
        check = action("检查更新",v -> checkUpdate());
        card.addView(check);
        result = text("点击检查 GitHub 最新正式版",14,MUTED,false);
        result.setPadding(0,dp(10),0,dp(3));
        result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        card.addView(result);
        info = column();
        details = text("",14,MUTED,false);
        details.setLineSpacing(dp(3),1);
        info.addView(details);
        TextView logTitle = text("更新日志",15,INK,true);
        logTitle.setPadding(0,dp(16),0,dp(6));
        info.addView(logTitle);
        notes = text("",14,MUTED,false);
        notes.setLineSpacing(dp(3),1);
        notes.setMaxLines(PREVIEW_LINES);
        notes.setEllipsize(android.text.TextUtils.TruncateAt.END);
        notes.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
            android.text.Layout layout = notes.getLayout();
            if (layout == null || layout.getLineCount() == 0) return;
            int last = layout.getLineCount()-1;
            boolean overflow = last >= PREVIEW_LINES || layout.getEllipsisCount(last) > 0
                    || layout.getLineEnd(last) < notes.length();
            expandVisibility(overflow);
        });
        info.addView(notes);
        expand = action("展开完整日志",v -> toggleNotes(!expanded));
        expand.setBackgroundResource(android.R.drawable.list_selector_background);
        expand.setVisibility(View.GONE);
        info.addView(expand);
        info.setVisibility(View.GONE);
        card.addView(info);
        release = action("打开 Release 页面",v -> open(latest == null
                ? ReleaseCheck.RELEASES + "/latest" : ReleaseCheck.RELEASES + "/tag/" + latest.tag));
        LinearLayout.LayoutParams margins = new LinearLayout.LayoutParams(-1,-2);
        margins.topMargin = dp(12);
        card.addView(release,margins);
        body.addView(card);
        if (cache.contains("tag")) {
            try {
                showRelease(new ReleaseInfo(cache.getString("tag",""), cache.getString("name",""),
                        cache.getString("time",""), cache.getString("notes","")),true);
            } catch (IllegalArgumentException ignored) {
                cache.edit().clear().apply();
            }
        }
        TextView links = text("GitHub",16,INK,true);
        links.setPadding(dp(4),dp(20),0,0);
        body.addView(links);
        body.addView(link("作者主页", "@zhejiang-lin", ReleaseCheck.PROFILE));
        body.addView(link("项目仓库", "github.com/zhejiang-lin/HyperVeil", ReleaseCheck.REPO));
        body.addView(link("历史版本", "查看更新记录和安装包", ReleaseCheck.RELEASES));
        TextView hint = text("点击打开 GitHub，长按复制链接",12,MUTED,false);
        hint.setPadding(0,dp(14),0,0);
        hint.setGravity(Gravity.CENTER);
        body.addView(hint);
    }

    private void expandVisibility(boolean overflow) {
        expand.setVisibility(expanded || overflow ? View.VISIBLE : View.GONE);
    }

    private void toggleNotes(boolean full) {
        expanded = full;
        notes.setMaxLines(full ? Integer.MAX_VALUE : PREVIEW_LINES);
        notes.setEllipsize(full ? null : android.text.TextUtils.TruncateAt.END);
        expand.setText(full ? "收起日志" : "展开完整日志");
    }

    private void showRelease(ReleaseInfo value, boolean cached) {
        int comparison = Version.compare(value.tag,installed);
        latest = value;
        String message = comparison > 0 ? "发现新版本 " + value.tag :
                comparison == 0 ? "当前已是最新正式版" : "当前版本高于最新正式版";
        result.setText(cached ? "上次检查 · " + message : message);
        result.setTextColor(cached ? MUTED : GREEN);
        details.setText("最新版本  " + value.tag + "\n发布时间  " + value.localDate(ZoneId.systemDefault())
                + "\n" + value.title);
        toggleNotes(false);
        notes.setText(value.changelog());
        info.setVisibility(View.VISIBLE);
        check.setText("重新检查");
        if (!cached) {
            cache.edit().putString("tag",value.tag).putString("name",value.title)
                    .putString("time",value.published).putString("notes",value.notes).apply();
        }
    }

    private void checkUpdate() {
        if (!check.isEnabled()) return;
        check.setEnabled(false);
        check.setText("正在检查…");
        result.setText("正在连接 GitHub…");
        new Thread(() -> {
            try {
                ReleaseInfo value = ReleaseCheck.latest();
                host.runOnUiThread(() -> {
                    if (host.isDestroyed() || host.isFinishing()) return;
                    showRelease(value,false);
                    check.setEnabled(true);
                });
            } catch (Exception e) {
                String reason = e instanceof ReleaseCheck.Limited ? "GitHub 暂时限制访问" :
                        e instanceof IllegalArgumentException ? "无法识别版本号" : "检查失败，请稍后重试";
                host.runOnUiThread(() -> {
                    if (host.isDestroyed() || host.isFinishing()) return;
                    result.setTextColor(0xff915516);
                    result.setText(reason + (latest == null ? "" : "，下方为上次检查结果"));
                    check.setText("重新检查");
                    check.setEnabled(true);
                });
            }
        }, "HyperVeilUpdate").start();
    }
}
