package app.reticle;
import app.reticle.Ui.GlassCard;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.Locale;

/**
 * 1.1.51 · PDF 字体库（配置页 → PDF 字体 → 打开字体库）
 *
 * 这一页管三件事：把成对的静态 TrueType 字体装进本机、决定助手默认用哪一套、删掉不要的。
 * 库里每套独占 fonts/lib/<key>/，可选多套并存；字体给助手当备选，不是把应用锁死成一种。
 *
 * 文案口径：说明文，写清「是什么、为什么、怎么选」，不用口语，也不用感叹句。
 */
public class FontActivity extends AppCompatActivity {

    static final int REQ_REG = 71, REQ_BOLD = 72;

    public static void open(Context c) {
        try {
            Intent i = new Intent(c, FontActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            c.startActivity(i);
        } catch (Throwable t) { }
    }

    LinearLayout root, head, col;
    TextView tvState;
    final TextView[] tvPick = new TextView[Fonts.PRESETS.length];
    final MaterialButton[] btAct = new MaterialButton[Fonts.PRESETS.length];
    final MaterialButton[] btDel = new MaterialButton[Fonts.PRESETS.length];

    @Override protected void onCreate(Bundle b) {
        setTheme(OnboardActivity.themeResOf(this));
        super.onCreate(b);
        Fonts.migrate(this);          // 1.1.50 及以前只有 fonts/pdf.ttf 一套，对得上就搬进库里
        buildRoot();
        setContentView(root);
        hookInsets();
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
        hTimer.removeCallbacks(tick);
        hTimer.postDelayed(tick, 1500);
    }

    void hookInsets() {
        try {
            ViewCompat.setOnApplyWindowInsetsListener(root, new OnApplyWindowInsetsListener() {
                public WindowInsetsCompat onApplyWindowInsets(View v, WindowInsetsCompat ins) {
                    try {
                        Insets bars = ins.getInsets(WindowInsetsCompat.Type.systemBars());
                        if (head != null) head.setPadding(dp(20), dp(16) + bars.top, dp(20), dp(6));
                        if (col != null) col.setPadding(dp(18), dp(4), dp(18), dp(28) + bars.bottom);
                    } catch (Throwable t) { }
                    return ins;
                }
            });
            root.requestApplyInsets();
        } catch (Throwable t) { }
    }

    void buildRoot() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        Ui.paint(root);

        head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        head.setPadding(dp(20), dp(16), dp(20), dp(6));

        MaterialButton back = new MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle);
        Ui.pill(back, false);
        back.setText(Words.CF_LIB_BACK);
        back.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        back.setPadding(0, 0, 0, 0);
        back.setMinWidth(0);
        back.setMinimumWidth(0);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        head.addView(back);

        TextView t = tv(Words.CF_LIB_T, 26, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
        t.setTypeface(null, Typeface.BOLD);
        t.setPadding(0, dp(2), 0, dp(4));
        head.addView(t);

        TextView s = tv(Words.CF_LIB_SUB, 12, colVariant());
        s.setLineSpacing(dp(4), 1f);
        head.addView(s);

        ScrollView sv = new ScrollView(this);
        Ui.fade(sv, 72);
        sv.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(4), dp(18), dp(28));
        sv.addView(col);
        root.addView(head);
        root.addView(sv);
    }

    void render() {
        col.removeAllViews();

        // ── 当前默认 ──
        GlassCard sc = card(false);
        LinearLayout in = new LinearLayout(this);
        in.setOrientation(LinearLayout.VERTICAL);
        in.setPadding(dp(16), dp(14), dp(16), dp(14));
        tvState = tv(Fonts.status(this), 13, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
        tvState.setLineSpacing(dp(5), 1f);
        in.addView(tvState);
        sc.addView(in);
        col.addView(sc);

        // ── 说明三段，说明文口径 ──
        col.addView(para(Words.CF_LIB_INTRO_1));
        col.addView(para(Words.CF_LIB_INTRO_2));
        col.addView(para(Words.CF_LIB_INTRO_3));

        // ── 预置字体 ──
        col.addView(sectionTitle(Words.CF_LIB_SEC_PRESET));
        for (int i = 0; i < Fonts.PRESETS.length; i++) col.addView(presetCard(i));

        // ── 自定义字体 ──
        col.addView(sectionTitle(Words.CF_LIB_SEC_IMPORT));
        col.addView(para(Words.CF_LIB_CUSTOM_LEAD));
        col.addView(row(Words.CF_LIB_IMPORT_REG, REQ_REG));
        col.addView(row(Words.CF_LIB_IMPORT_BOLD, REQ_BOLD));
        if (Fonts.reg(this).isFile() || Fonts.bold(this).isFile()) col.addView(row(Words.CF_LIB_CUSTOM_DEL, 0));

        // ── 收录口径 ──
        col.addView(para(Words.CF_LIB_NOTE));

        refresh();
    }

    View presetCard(final int idx) {
        final Fonts.Preset p = Fonts.PRESETS[idx];
        GlassCard c = card(false);
        LinearLayout in = new LinearLayout(this);
        in.setOrientation(LinearLayout.VERTICAL);
        in.setPadding(dp(16), dp(14), dp(16), dp(12));

        LinearLayout hr = new LinearLayout(this);
        hr.setOrientation(LinearLayout.HORIZONTAL);
        hr.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = tv(p.name, 16, prim());
        name.setTypeface(null, Typeface.BOLD);
        hr.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView st = tv("", 11, colVariant());
        hr.addView(st);
        tvPick[idx] = st;
        in.addView(hr);

        TextView desc = tv(p.desc, 13, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
        desc.setPadding(0, dp(4), 0, 0);
        desc.setLineSpacing(dp(3), 1f);
        in.addView(desc);

        TextView meta = tv(String.format(Locale.ROOT, Words.CF_LIB_META_FMT,
                Fonts.human(p.szReg), Fonts.human(p.szBold)), 12, colVariant());
        meta.setPadding(0, dp(8), 0, 0);
        in.addView(meta);

        TextView lic = tv(String.format(Locale.ROOT, Words.CF_LIB_LIC_FMT, p.license)
                + " · " + String.format(Locale.ROOT, Words.CF_LIB_KEY_FMT, p.key), 11, colVariant());
        lic.setPadding(0, dp(2), 0, dp(10));
        in.addView(lic);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setGravity(Gravity.START);

        MaterialButton act = new MaterialButton(this);
        Ui.pill(act, true);
        act.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (!Fonts.have(FontActivity.this, p)) applyAsync(p, v);
                else { toast(Fonts.usePreset(FontActivity.this, p)); render(); }
            }
        });
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0, -2, 1f);
        act.setLayoutParams(alp);
        btns.addView(act);
        btAct[idx] = act;

        MaterialButton del = new MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle);
        Ui.pill(del, false);
        del.setText(Words.CF_LIB_BTN_DEL);
        del.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                toast(Fonts.deletePreset(FontActivity.this, p));
                render();
            }
        });
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-2, -2);
        dlp.leftMargin = dp(6);
        del.setLayoutParams(dlp);
        btns.addView(del);
        btDel[idx] = del;

        in.addView(btns);
        c.addView(in);
        return c;
    }

    /** 一条可点的行：导入常规／导入粗体／删除自定义（req=0 走删除） */
    View row(final String title, final int req) {
        GlassCard c = card(true);
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (req == 0) { toast(Fonts.clear(FontActivity.this)); render(); }
                else pickFont(req == REQ_BOLD);
            }
        });
        TextView t = tv(title, 15, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
        t.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.addView(t);
        return c;
    }

    void pickFont(boolean boldFile) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try { startActivityForResult(i, boldFile ? REQ_BOLD : REQ_REG); }
        catch (Throwable t) { toast(Words.CF_FONT_FAIL_PICK); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_REG && req != REQ_BOLD) return;
        boolean ok = res == RESULT_OK && data != null && data.getData() != null;
        String msg = ok ? Fonts.install(this, data.getData(), req == REQ_BOLD) : Words.CF_FONT_CANCELLED;
        if (ok) Fonts.setDefault(this, Fonts.CUSTOM);
        toast(msg);
        render();
    }

    /** 状态刷新：只改文字与可用性，不重建页面，滚动位置不动 */
    void refresh() {
        try {
            if (tvState != null) tvState.setText(Fonts.status(this));
            for (int i = 0; i < Fonts.PRESETS.length; i++) {
                Fonts.Preset p = Fonts.PRESETS[i];
                boolean has = Fonts.have(this, p);
                boolean def = Fonts.isDefault(this, p);
                if (tvPick[i] != null) {
                    tvPick[i].setText(def ? Words.CF_LIB_STATE_ON
                            : (has ? Words.CF_LIB_STATE_READY : Words.CF_LIB_STATE_OFF));
                    tvPick[i].setTextColor(def ? prim() : colVariant());
                }
                if (btAct[i] != null) {
                    btAct[i].setText(!has ? Words.CF_LIB_BTN_DL
                            : (def ? Words.CF_LIB_STATE_ON : Words.CF_LIB_BTN_USE));
                    btAct[i].setEnabled(!def);
                }
                if (btDel[i] != null) btDel[i].setVisibility(has ? View.VISIBLE : View.GONE);
            }
        } catch (Throwable t) { }
    }

    /** 下载探测走网络，不能待在主线程：1.1.50 实测主线程直调报 NetworkOnMainThreadException */
    void applyAsync(final Fonts.Preset p, final View btn) {
        if (btn != null) btn.setEnabled(false);
        new Thread(new Runnable() { public void run() {
            final String msg = Fonts.applyPreset(FontActivity.this, p);
            runOnUiThread(new Runnable() { public void run() {
                toast(msg);
                refresh();
            } });
        } }).start();
    }

    /** 后台下载在跑时页面自己刷，不用退出去再进来；只读文件体积，代价很小 */
    final android.os.Handler hTimer = new android.os.Handler(android.os.Looper.getMainLooper());
    final Runnable tick = new Runnable() {
        public void run() {
            refresh();
            hTimer.postDelayed(this, 1500);
        }
    };

    @Override protected void onPause() {
        super.onPause();
        hTimer.removeCallbacks(tick);
    }

    // ───────── 小零件，与手册页同一套观感 ─────────
    TextView sectionTitle(String s) {
        TextView t = tv(s, 16, prim());
        t.setTypeface(null, Typeface.BOLD);
        t.setPadding(dp(4), dp(20), dp(4), dp(8));
        t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return t;
    }

    /** 说明段落：比 quiet 更松，一行一行读 */
    TextView para(String s) {
        TextView t = tv(s, 12, colVariant());
        t.setPadding(dp(4), dp(6), dp(4), dp(6));
        t.setLineSpacing(dp(4), 1f);
        t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return t;
    }

    GlassCard card(boolean clickable) {
        GlassCard c = new GlassCard(this);
        if (clickable) c.pressable();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(8);
        c.setLayoutParams(lp);
        return c;
    }

    void ripple(View v) {
        try {
            android.util.TypedValue tv = new android.util.TypedValue();
            if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true) && tv.resourceId != 0) {
                v.setForeground(getDrawable(tv.resourceId));
            }
        } catch (Throwable t) { }
    }

    void toast(String s) {
        try { android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable t) { }
    }

    TextView tv(CharSequence s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    int colVariant() { return col(com.google.android.material.R.attr.colorOnSurfaceVariant, 0xFF9AA0A6); }

    int prim() { return col(com.google.android.material.R.attr.colorPrimary, 0xFF6C8CFF); }

    int col(int attr, int fallback) {
        try {
            android.util.TypedValue tv = new android.util.TypedValue();
            if (getTheme().resolveAttribute(attr, tv, true)) {
                if (tv.resourceId != 0) return getResources().getColor(tv.resourceId, getTheme());
                if (tv.data != 0) return tv.data;
            }
        } catch (Throwable t) { }
        return fallback;
    }
}
