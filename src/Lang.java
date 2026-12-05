package app.reticle;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 语言 · 中文与英文（2026-12-04 英文适配）
 *
 * 做法：文案仍是一处一份（Words.java 存中文），英文在 文档/文案/英文.tsv；出包时 文案.sh 生成
 * WordsLang.java，把两套值都写成赋值。切语言＝把 Words 的字段原地换掉，界面代码一句不用改。
 * 开屏第一帧之前就落定（App.onCreate 读设置；首启由开屏的语言轮在选完之后立刻换）。
 */
public final class Lang {

    public static final String ZH = "zh";
    public static final String EN = "en";

    private static final String SP = "settings";
    private static final String KEY = "lang";

    /** 当前语言；没选过就是中文 */
    private static volatile String cur = ZH;

    private Lang() { }

    /** 进程启动读一次，把 Words 上的字段落到该语言 */
    public static void load(Context c) {
        String v = ZH;
        try {
            v = c.getSharedPreferences(SP, Context.MODE_PRIVATE).getString(KEY, "");
        } catch (Throwable t) { }
        cur = EN.equals(v) ? EN : ZH;
        apply();
    }

    /** 换语言并落盘；界面上已建好的字要重建才变（开屏在第一帧前换，不用重建） */
    public static void set(Context c, String code) {
        cur = EN.equals(code) ? EN : ZH;
        try {
            c.getSharedPreferences(SP, Context.MODE_PRIVATE).edit().putString(KEY, cur).apply();
        } catch (Throwable t) { }
        apply();
    }

    /** 用户还没选过语言：开屏要停住让他滚一次 */
    public static boolean unchosen(Context c) {
        try {
            String v = c.getSharedPreferences(SP, Context.MODE_PRIVATE).getString(KEY, "");
            return v == null || v.length() == 0;
        } catch (Throwable t) { return true; }
    }

    public static String code() { return cur; }

    public static boolean en() { return EN.equals(cur); }

    public static void apply() {
        try {
            if (EN.equals(cur)) WordsLang.en(); else WordsLang.zh();
        } catch (Throwable t) {
            android.util.Log.e("ReticleLang", "文案切换失败", t);
        }
    }
}
