package app.reticle;
import app.reticle.Ui.GlassCard;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.io.InputStream;
import java.util.ArrayList;

/**
 * 47 号单（2026-10-12）· 单页文档页（12-05 起只剩这一种）
 *
 * 12-05：旧「详细说明」十章的目录／章节两级全删了——那套内容早就对不上应用，入口也撤了。
 * 现在只画 Docs 里的三页：开源许可／关于作者／使用手册，正文由 renderMd 那套 markdown 块渲染。
 * 命令行直达（验收／回归）：am start -n app.reticle/.ManualActivity --es doc lic|author|manual
 */
public class ManualActivity extends AppCompatActivity {

    /** 12-04：单页文档（Docs.LIC／AUTHOR／MANUAL），不切章，复用同一套 markdown 渲染 */
    public static final String EXTRA_DOC = "doc";
    static final String K_DOC = "docKind";

    LinearLayout root, col, head, pin;   // pin＝固定区（12-05）：作者页立绘卡钉在这，不进滚动
    ScrollView body;
    TextView tvTitle, tvSub;
    MaterialButton backBtn;
    String docKind = "";        // 非空＝单页文档模式

    /** 12-04：打开单页文档（关于 Reticle 那三页），布局与手册页同一套 */
    public static void openDoc(Context c, String kind) {
        try {
            Intent i = new Intent(c, ManualActivity.class);
            i.putExtra(EXTRA_DOC, kind);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            c.startActivity(i);
        } catch (Throwable t) { }
    }

    @Override protected void onCreate(Bundle b) {
        setTheme(OnboardActivity.themeResOf(this));   // 与引导／主界面同一套三固定主题
        super.onCreate(b);
        buildRoot();
        setContentView(root);
        hookInsets();   // 45 号单：避开状态栏／导航条
        try {
            if (b != null) { docKind = b.getString(K_DOC, ""); }
            else if (getIntent() != null) {
                docKind = getIntent().getStringExtra(EXTRA_DOC);
                if (docKind == null) docKind = "";
            }
        } catch (Throwable t) { }
        if (docKind.length() == 0) docKind = Docs.LIC;   // 12-05：只剩单页文档，没点名就落到开源许可
        renderDoc();
    }

    /** 47.5 号单：复用栈内实例时（singleTop／CLEAR_TOP）走到这里——换页再画，避免「点了没反应」 */
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        try { setIntent(intent); } catch (Throwable t) { }
        try {
            String dk = (intent == null) ? null : intent.getStringExtra(EXTRA_DOC);
            if (dk != null && dk.length() > 0) docKind = dk;
            renderDoc();
        } catch (Throwable t) { }
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        try { b.putString(K_DOC, docKind); } catch (Throwable t) { }
    }

    /** 12-05：手册子页的返回键先回目录，其余照旧退出 */
    @Override public void onBackPressed() {
        if (Docs.manualChild(docKind)) { backToToc(); return; }
        super.onBackPressed();
    }

    /** 45 号单：targetSdk 35 强制 edge-to-edge → 自己按 insets 避开状态栏／导航条 */
    void hookInsets() {
        try {
            ViewCompat.setOnApplyWindowInsetsListener(root, new OnApplyWindowInsetsListener() {
                public WindowInsetsCompat onApplyWindowInsets(View v, WindowInsetsCompat ins) {
                    try {
                        Insets bars = ins.getInsets(WindowInsetsCompat.Type.systemBars());
                        if (head != null) head.setPadding(dp(20), dp(20) + bars.top, dp(20), dp(6));
                        if (col != null) col.setPadding(dp(18), dp(4), dp(18), dp(28) + bars.bottom);
                    } catch (Throwable t) { }
                    return ins;
                }
            });
            root.requestApplyInsets();
        } catch (Throwable t) { }
    }

    // ───────── 骨架 ─────────
    void buildRoot() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        Ui.paint(root);

        head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        head.setPadding(dp(20), dp(20), dp(20), dp(6));

        backBtn = new MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle);
        Ui.pill(backBtn, false);
        backBtn.setText(Words.MN_BACK_DIR);
        backBtn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        backBtn.setPadding(0, 0, 0, 0);
        backBtn.setMinWidth(0);
        backBtn.setMinimumWidth(0);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
        blp.bottomMargin = dp(2);
        backBtn.setLayoutParams(blp);
        backBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { onBackPressed(); }
        });
        backBtn.setVisibility(View.GONE);
        head.addView(backBtn);

        tvTitle = tv("", 28, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        head.addView(tvTitle);

        tvSub = tv("", 13, colVariant());
        tvSub.setPadding(0, dp(6), 0, 0);
        tvSub.setLineSpacing(dp(3), 1f);
        tvSub.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        head.addView(tvSub);
        root.addView(head);

        // 12-05：固定区。作者页把「作者」小标题＋立绘卡＋头像放在这里——
        // 它在 ScrollView 之外，所以卡片不随正文上滚，也不会被滚动区截掉一截；
        // 页面那条截断线自然落到立绘卡下方。
        pin = new LinearLayout(this);
        pin.setOrientation(LinearLayout.VERTICAL);
        pin.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        pin.setPadding(dp(18), 0, dp(18), dp(2));
        pin.setVisibility(View.GONE);
        root.addView(pin);

        body = new ScrollView(this);
        Ui.fade(body, 72);
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new ScrollView.LayoutParams(-1, -2));
        col.setPadding(dp(18), dp(4), dp(18), dp(28));
        body.addView(col);
    }

    /** 12-04：单页文档——标题、副标、整篇 md，不切章 */
    void renderDoc() {
        if (col == null) return;
        col.removeAllViews();
        pin.removeAllViews();
        pin.setVisibility(View.GONE);
        col.setAlpha(1f);
        col.setTranslationX(0f);
        tvTitle.setText(Docs.title(docKind));
        boolean au = Docs.AUTHOR.equals(docKind);
        // 12-05：三页文档一律给返回——手册子页是「← 目录」，顶层三页是「← 返回」（直接退出本页）
        boolean child = Docs.manualChild(docKind);
        backBtn.setVisibility(View.VISIBLE);
        backBtn.setText(child ? Words.MN_BACK_DIR : Words.MN_BACK_UP);
        String v = verTail();
        String sub = Docs.sub(docKind);
        // 12-05：作者页不要副标（「谁在做…·应用版本 v…」），标题下面直接上立绘卡
        tvSub.setVisibility((au || sub.length() == 0) ? View.GONE : View.VISIBLE);
        tvSub.setText(sub + (v.length() == 0 ? "" : " · " + v));
        if (au) buildAuthorPin();
        if (Docs.MANUAL.equals(docKind)) buildToc(); else renderMd(Docs.md(docKind));
        body.post(new Runnable() { public void run() { try { body.scrollTo(0, 0); } catch (Throwable t) { } } });
    }

    /** 12-05：手册目录。三个胶囊，前两个进子页，第三个占位——点一下只说一句这不是 bug。 */
    void buildToc() {
        addTocItem(Words.MN_TOC_INTRO_T, Words.MN_TOC_INTRO_D, Docs.MANUAL_INTRO, true);
        addTocItem(String.format(java.util.Locale.ROOT, Words.MN_TOC_TOOLS_T, ToolTags.clusterToolCount()), Words.MN_TOC_TOOLS_D, Docs.MANUAL_TOOLS, true);
        addTocItem(Words.MN_TOC_FIX_T, Words.MN_TOC_FIX_D, null, false);
    }

    void addTocItem(String title, String desc, final String go, boolean on) {
        GlassCard c = card(true);
        LinearLayout in = new LinearLayout(this);
        in.setOrientation(LinearLayout.HORIZONTAL);
        in.setGravity(Gravity.CENTER_VERTICAL);
        in.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        in.setPadding(dp(16), dp(15), dp(14), dp(15));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

        TextView t = tv(title, 15, on ? col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6) : colVariant());
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        box.addView(t);

        TextView d = tv(desc, 12, colVariant());
        d.setPadding(0, dp(3), 0, 0);
        d.setLineSpacing(dp(2), 1f);
        d.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        box.addView(d);
        in.addView(box);

        ImageView arrow = new ImageView(this);
        arrow.setImageResource(R.drawable.ic_chevron);
        arrow.setImageTintList(ColorStateList.valueOf(colVariant()));
        arrow.setAlpha(on ? 1f : 0.35f);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(20), dp(20));
        alp.leftMargin = dp(10);
        arrow.setLayoutParams(alp);
        in.addView(arrow);

        c.addView(in);
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (go == null) {
                    try { Toast.makeText(ManualActivity.this, Words.MN_FIX_OFF, Toast.LENGTH_SHORT).show(); } catch (Throwable t) { }
                    return;
                }
                docKind = go;
                renderDoc();
            }
        });
        col.addView(c);
    }

    /** 子页返回目录：不重开 Activity，直接换 kind 重画 */
    void backToToc() {
        if (!Docs.manualChild(docKind)) return;
        docKind = Docs.MANUAL;
        renderDoc();
    }

    /**
     * 12-05：作者页顶上那一整块，钉在滚动区之外——
     * 「作者」小标题 → 立绘卡 → 头像圆片＋昵称 → 出处一行。
     * 带 try 兜底：这一块画不出来也不能把整页拖黑。
     */
    void buildAuthorPin() {
        try {
            pin.setVisibility(View.VISIBLE);
            pin.addView(secTitle(Docs.AUTHOR_HEAD));

            final AuthorHero h = new AuthorHero(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(2);
            lp.bottomMargin = dp(16);
            h.setLayoutParams(lp);
            pin.addView(h);
            h.post(new Runnable() { public void run() { try { h.still(); } catch (Throwable t) { } } });

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
            row.setPadding(dp(6), 0, dp(6), 0);

            Avatar av = new Avatar(this);
            av.setLayoutParams(new LinearLayout.LayoutParams(dp(56), dp(56)));
            av.setBitmap(avatarBitmap());
            row.addView(av);

            TextView nick = tv(Docs.AUTHOR_NAME, 18, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
            nick.setTypeface(null, Typeface.BOLD);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1f);
            nlp.leftMargin = dp(14);
            nick.setLayoutParams(nlp);
            row.addView(nick);
            pin.addView(row);

            TextView by = tv(Docs.AUTHOR_BY, 12, colVariant());
            by.setPadding(dp(6), dp(10), dp(6), dp(2));
            by.setLineSpacing(dp(3), 1f);
            by.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
            pin.addView(by);
        } catch (Throwable t) { pin.setVisibility(View.GONE); }
    }

    /** 头像原图 2048px，采 1/4 解出来给 56dp 的圆片够用，整张位图别扛进内存 */
    Bitmap avatarBitmap() {
        try (InputStream in = getAssets().open("author-avatar.jpg")) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 4;
            return BitmapFactory.decodeStream(in, null, o);
        } catch (Throwable t) { return null; }
    }

    /** 12-05：圆形头像——Shader 居中裁成正方再画圆裁切；底图缺失就是个空圆，不崩 */
    static class Avatar extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Matrix m = new Matrix();
        Bitmap bmp;

        Avatar(Context c) {
            super(c);
            boolean light = Ui.tone(c) == Ui.LIGHT;
            p.setColor(light ? 0xFFE8EBF2 : 0xFF232732);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(getResources().getDisplayMetrics().density);
            ring.setColor(light ? 0x1A000000 : 0x26FFFFFF);
        }

        void setBitmap(Bitmap b) { bmp = b; fit(); invalidate(); }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            fit();
        }

        void fit() {
            int w = getWidth(), h = getHeight();
            if (bmp == null || w == 0 || h == 0) return;
            float s = Math.max(w / (float) bmp.getWidth(), h / (float) bmp.getHeight());
            m.reset();
            m.setScale(s, s);
            m.postTranslate((w - bmp.getWidth() * s) / 2f, (h - bmp.getHeight() * s) / 2f);
            BitmapShader sh = new BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            sh.setLocalMatrix(m);
            p.setShader(sh);
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            float r = Math.min(w, h) / 2f;
            c.drawCircle(w / 2f, h / 2f, r, p);
            c.drawCircle(w / 2f, h / 2f, r - ring.getStrokeWidth() / 2f, ring);
        }
    }

    // ═════════ 47 号单 · markdown 块渲染（小节标题／段落／列表／表格／提示块） ═════════

    void renderMd(String md) {
        if (md == null) return;
        String[] ln = md.split("\n", -1);
        int i = 0;
        while (i < ln.length) {
            String raw = ln[i];
            String s = raw.trim();
            if (s.length() == 0) { i++; continue; }
            if (raw.startsWith("## ")) { i++; continue; }            // 章标题＝页面标题，正文不重复
            if (raw.startsWith("### ")) { addSecTitle(raw.substring(4).trim()); i++; continue; }
            if (s.startsWith("---")) { i++; continue; }
            if (s.startsWith(">")) {                                  // 提示块（可多行）
                StringBuilder q = new StringBuilder();
                while (i < ln.length) {
                    String t = ln[i].trim();
                    if (!t.startsWith(">")) break;
                    t = t.substring(1).trim();
                    if (t.length() > 0) { if (q.length() > 0) q.append("\n"); q.append(t); }
                    i++;
                }
                addQuote(q.toString());
                continue;
            }
            if (s.startsWith("|")) {                                  // 表格
                ArrayList<String[]> rows = new ArrayList<String[]>();
                while (i < ln.length && ln[i].trim().startsWith("|")) { rows.add(Manual.cells(ln[i].trim())); i++; }
                addTable(rows);
                continue;
            }
            if (s.startsWith("- ") || s.startsWith("* ")) {            // 无序列表（保留缩进＝层级）
                ArrayList<String> its = new ArrayList<String>();
                while (i < ln.length) {
                    String t = ln[i].trim();
                    if (!(t.startsWith("- ") || t.startsWith("* "))) break;
                    its.add(ln[i]);
                    i++;
                }
                addList(its, false);
                continue;
            }
            if (isOrdered(s)) {                                       // 有序列表（原文自带编号）
                ArrayList<String> its = new ArrayList<String>();
                while (i < ln.length && isOrdered(ln[i].trim())) { its.add(ln[i]); i++; }
                addList(its, true);
                continue;
            }
            StringBuilder p = new StringBuilder();                    // 段落
            while (i < ln.length) {
                String t = ln[i].trim();
                if (t.length() == 0 || t.startsWith("#") || t.startsWith("|") || t.startsWith(">")
                        || t.startsWith("- ") || t.startsWith("* ") || t.startsWith("---") || isOrdered(t)) break;
                if (p.length() > 0) p.append("\n");
                p.append(t);
                i++;
            }
            if (p.length() > 0) addPara(p.toString());
        }
    }

    void addPara(String s) {
        TextView t = tv(inline(s), 14, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
        t.setLineSpacing(dp(6), 1f);
        t.setPadding(dp(4), dp(2), dp(4), dp(8));
        t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        col.addView(t);
    }

    void addSecTitle(String s) { col.addView(secTitle(s)); }

    /** 琥珀橙小标题本体（12-05 抽出来，固定区也要用同一个样式） */
    TextView secTitle(String s) {
        TextView t = tv(inline(s), 16, prim());
        t.setTypeface(null, Typeface.BOLD);
        t.setPadding(dp(4), dp(18), dp(4), dp(6));
        t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return t;
    }

    void addQuote(String text) {
        GlassCard c = new GlassCard(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(2);
        lp.bottomMargin = dp(10);
        c.setLayoutParams(lp);
        LinearLayout in = new LinearLayout(this);
        in.setOrientation(LinearLayout.VERTICAL);
        in.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        in.setPadding(dp(14), dp(12), dp(14), dp(12));
        TextView t = tv(inline(text), 13, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
        t.setLineSpacing(dp(5), 1f);
        t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        in.addView(t);
        c.addView(in);
        col.addView(c);
    }

    void addList(ArrayList<String> its, boolean ordered) {
        for (int i = 0; i < its.size(); i++) {
            String raw = its.get(i);
            int lead = 0;
            while (lead < raw.length() && raw.charAt(lead) == ' ') lead++;
            String item = raw.trim();
            if (item.startsWith("- ") || item.startsWith("* ")) item = item.substring(2).trim();

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
            row.setPadding(dp(4) + (lead >= 2 ? dp(14) : 0), dp(2), dp(4), dp(2));
            if (!ordered) {
                TextView dot = tv("·", 14, prim());
                dot.setTypeface(null, Typeface.BOLD);
                dot.setLayoutParams(new LinearLayout.LayoutParams(dp(14), -2));
                row.addView(dot);
            }
            TextView t = tv(inline(item), 14, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
            t.setLineSpacing(dp(5), 1f);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(t);
            col.addView(row);
        }
    }

    /**
     * 表格（47 号单：窄屏可读优先，两种形态都保住「表格语义」）
     *   · 两列＝「字段名 ＋ 值」网格：左格窄、右格宽，长文自动换行（不横向溢出）；
     *   · 三列及以上＝一条记录一块：首列当小标题，其余按「列名：值」逐行。
     * 两种都不让竖线露面、也不拍平成一段话。
     */
    void addTable(ArrayList<String[]> rows) {
        ArrayList<String[]> rs = new ArrayList<String[]>();
        for (int i = 0; i < rows.size(); i++) {
            String[] r = rows.get(i);
            boolean sep = r.length > 0;
            for (int j = 0; j < r.length; j++) if (r[j].indexOf("--") < 0) sep = false;
            if (sep) continue;                                   // 丢开「|---|---|」分隔行
            rs.add(r);
        }
        if (rs.size() == 0) return;
        int cols = 0;
        for (int i = 0; i < rs.size(); i++) cols = Math.max(cols, rs.get(i).length);
        String[] head = rs.get(0);

        GlassCard c = card(false);
        LinearLayout in = new LinearLayout(this);
        in.setOrientation(LinearLayout.VERTICAL);
        in.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        in.setPadding(dp(14), dp(12), dp(14), dp(12));
        c.addView(in);

        if (cols <= 2) {
            final boolean narrowCol = isIndexHead(head.length > 0 ? head[0] : "");   // 「# ｜ 事项」这类序号列才用窄列
            for (int i = 0; i < rs.size(); i++) {
                String[] r = rs.get(i);
                final boolean isHead = (i == 0);

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));   // ★显式宽：否则 weight 不生效
                row.setPadding(0, dp(4), 0, dp(4));

                TextView lt = tv(inline(r.length > 0 ? r[0] : ""), isHead ? 12 : 13,
                        isHead ? colVariant() : prim());
                if (!isHead) lt.setTypeface(null, Typeface.BOLD);
                lt.setLineSpacing(dp(4), 1f);
                lt.setLayoutParams(narrowCol ? new LinearLayout.LayoutParams(dp(36), -2)
                        : new LinearLayout.LayoutParams(0, -2, 0.34f));
                row.addView(lt);

                TextView vt = tv(inline(r.length > 1 ? r[1] : ""), 13, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
                vt.setLineSpacing(dp(4), 1f);
                if (isHead) vt.setTextColor(colVariant());
                LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, -2, narrowCol ? 1f : 0.66f);
                vlp.leftMargin = dp(10);
                vt.setLayoutParams(vlp);
                row.addView(vt);
                in.addView(row);

                if (isHead) {                                    // 表头下一条淡线
                    View line = new View(this);
                    line.setBackgroundColor(col(com.google.android.material.R.attr.colorOutline, 0x339AA0A6));
                    LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
                    llp.topMargin = dp(2);
                    llp.bottomMargin = dp(2);
                    line.setLayoutParams(llp);
                    in.addView(line);
                }
            }
        } else {
            for (int i = 1; i < rs.size(); i++) {                 // ★跳过表头行（列名用来做「列名：值」）
                String[] r = rs.get(i);
                if (i > 1) {
                    View line = new View(this);
                    line.setBackgroundColor(col(com.google.android.material.R.attr.colorOutline, 0x339AA0A6));
                    LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
                    llp.topMargin = dp(9);
                    llp.bottomMargin = dp(2);
                    line.setLayoutParams(llp);
                    in.addView(line);
                }
                TextView lt = tv(inline(r.length > 0 ? r[0] : ""), 14, prim());
                lt.setTypeface(null, Typeface.BOLD);
                lt.setPadding(0, dp(3), 0, dp(3));
                lt.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
                in.addView(lt);
                for (int j = 1; j < r.length; j++) {
                    String key = (j < head.length ? head[j] : "");
                    String val = (j < r.length ? r[j] : "");
                    StringBuilder sb = new StringBuilder();
                    if (key.length() > 0) sb.append(key).append("：");
                    sb.append(val);
                    TextView vt = tv(inline(sb.toString()), 13, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
                    vt.setLineSpacing(dp(4), 1f);
                    vt.setPadding(dp(2), dp(2), dp(2), dp(3));
                    vt.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
                    in.addView(vt);
                }
            }
        }
        col.addView(c);
    }

    /** 行内 markdown：**粗体**、`代码`（等宽＋主色）；其余原样 */
    CharSequence inline(String s) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        if (s == null) return out;
        int i = 0;
        while (i < s.length()) {
            if (s.startsWith("**", i)) {
                int e = s.indexOf("**", i + 2);
                if (e < 0) { out.append(s.substring(i)); break; }
                int st = out.length();
                out.append(s.substring(i + 2, e));
                out.setSpan(new StyleSpan(Typeface.BOLD), st, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                i = e + 2;
            } else if (s.charAt(i) == '`') {
                int e = s.indexOf('`', i + 1);
                if (e < 0) { out.append(s.substring(i)); break; }
                int st = out.length();
                out.append(s.substring(i + 1, e));
                out.setSpan(new TypefaceSpan("monospace"), st, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new ForegroundColorSpan(prim()), st, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                i = e + 1;
            } else { out.append(s.charAt(i)); i++; }
        }
        return out;
    }

    /** 表头首格是不是「序号列」（如 #、1、2）：只有它才用窄列；中文词（工具／组件／版本）走权重列 */
    static boolean isIndexHead(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.length() == 0 || t.length() > 2) return false;
        for (int i = 0; i < t.length(); i++) {
            if (t.charAt(i) >= 0x2E80) return false;      // 含汉字／全角字符 → 不是序号列
        }
        return true;
    }

    /** 「1. 」这种有序列表行 */
    static boolean isOrdered(String s) {
        int i = 0;
        while (i < s.length() && s.charAt(i) >= '0' && s.charAt(i) <= '9') i++;
        return i > 0 && s.startsWith(". ", i);
    }

    // ───────── 小零件 ─────────
    String verTail() {
        String v = "";
        try { v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Throwable t) { }
        return v.length() == 0 ? "" : "应用版本 v" + v;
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

    TextView quiet(String s) {
        TextView t = tv(s, 12, colVariant());
        t.setPadding(dp(4), dp(10), dp(4), dp(8));
        t.setLineSpacing(dp(3), 1f);
        t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return t;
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
