package app.reticle;

import android.content.Context;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 第二档：AGP 8.x 那套，Gradle 8.14 ＋ platform 36，2026-11-15 立（R4 产品化）。
 *
 * 【为什么单列】Chain 只管一档（AGP 9.x 线）。二档只多两件料与一个启动器，
 *   硬塞进 Chain 的 if-else 链不如单列一个类，Chain 只看 key 转进来。
 *
 * 【边界】料仍走 Chain 的 It／sha256／收件箱那一套，这里只出脚本与启动器，不另立规矩。
 *   二档必须传 -Pandroid.aapt2FromMavenOverride：AGP 8.13.2 自带的 aapt2 是 x86_64 跑不了（11-15 实测）。
 */
final class Tier2 {

    static final String PKG36 = "PD94bWwgdmVyc2lvbj0iMS4wIiBlbmNvZGluZz0iVVRGLTgiIHN0YW5kYWxvbmU9InllcyI/PjxuczI6cmVwb3NpdG9yeSB4bWxuczpuczI9Imh0dHA6Ly9zY2hlbWFzLmFuZHJvaWQuY29tL3JlcG9zaXRvcnkvYW5kcm9pZC9jb21tb24vMDIiIHhtbG5zOm5zMz0iaHR0cDovL3NjaGVtYXMuYW5kcm9pZC5jb20vcmVwb3NpdG9yeS9hbmRyb2lkL2NvbW1vbi8wMSIgeG1sbnM6bnM0PSJodHRwOi8vc2NoZW1hcy5hbmRyb2lkLmNvbS9yZXBvc2l0b3J5L2FuZHJvaWQvZ2VuZXJpYy8wMSIgeG1sbnM6bnM1PSJodHRwOi8vc2NoZW1hcy5hbmRyb2lkLmNvbS9yZXBvc2l0b3J5L2FuZHJvaWQvZ2VuZXJpYy8wMiIgeG1sbnM6bnM2PSJodHRwOi8vc2NoZW1hcy5hbmRyb2lkLmNvbS9zZGsvYW5kcm9pZC9yZXBvL3JlcG9zaXRvcnkyLzAxIiB4bWxuczpuczc9Imh0dHA6Ly9zY2hlbWFzLmFuZHJvaWQuY29tL3Nkay9hbmRyb2lkL3JlcG8vcmVwb3NpdG9yeTIvMDIiIHhtbG5zOm5zOD0iaHR0cDovL3NjaGVtYXMuYW5kcm9pZC5jb20vc2RrL2FuZHJvaWQvcmVwby9yZXBvc2l0b3J5Mi8wMyIgeG1sbnM6bnM5PSJodHRwOi8vc2NoZW1hcy5hbmRyb2lkLmNvbS9zZGsvYW5kcm9pZC9yZXBvL2FkZG9uMi8wMSIgeG1sbnM6bnMxMD0iaHR0cDovL3NjaGVtYXMuYW5kcm9pZC5jb20vc2RrL2FuZHJvaWQvcmVwby9hZGRvbjIvMDIiIHhtbG5zOm5zMTE9Imh0dHA6Ly9zY2hlbWFzLmFuZHJvaWQuY29tL3Nkay9hbmRyb2lkL3JlcG8vYWRkb24yLzAzIiB4bWxuczpuczEyPSJodHRwOi8vc2NoZW1hcy5hbmRyb2lkLmNvbS9zZGsvYW5kcm9pZC9yZXBvL3N5cy1pbWcyLzA0IiB4bWxuczpuczEzPSJodHRwOi8vc2NoZW1hcy5hbmRyb2lkLmNvbS9zZGsvYW5kcm9pZC9yZXBvL3N5cy1pbWcyLzAzIiB4bWxuczpuczE0PSJodHRwOi8vc2NoZW1hcy5hbmRyb2lkLmNvbS9zZGsvYW5kcm9pZC9yZXBvL3N5cy1pbWcyLzAyIiB4bWxuczpuczE1PSJodHRwOi8vc2NoZW1hcy5hbmRyb2lkLmNvbS9zZGsvYW5kcm9pZC9yZXBvL3N5cy1pbWcyLzAxIj48bGljZW5zZSBpZD0ibGljZW5zZS0yODAyQjYyMyIgdHlwZT0idGV4dCIvPjxsb2NhbFBhY2thZ2UgcGF0aD0icGxhdGZvcm1zO2FuZHJvaWQtMzYiIG9ic29sZXRlPSJmYWxzZSI+PHR5cGUtZGV0YWlscyB4bWxuczp4c2k9Imh0dHA6Ly93d3cudzMub3JnLzIwMDEvWE1MU2NoZW1hLWluc3RhbmNlIiB4c2k6dHlwZT0ibnM4OnBsYXRmb3JtRGV0YWlsc1R5cGUiPjxhcGktbGV2ZWw+MzY8L2FwaS1sZXZlbD48ZXh0ZW5zaW9uLWxldmVsPjE3PC9leHRlbnNpb24tbGV2ZWw+PGJhc2UtZXh0ZW5zaW9uPnRydWU8L2Jhc2UtZXh0ZW5zaW9uPjxsYXlvdXRsaWIgYXBpPSIxNSIvPjwvdHlwZS1kZXRhaWxzPjxyZXZpc2lvbj48bWFqb3I+MjwvbWFqb3I+PC9yZXZpc2lvbj48ZGlzcGxheS1uYW1lPkFuZHJvaWQgU0RLIFBsYXRmb3JtIDM2LjAsIHJldiAyPC9kaXNwbGF5LW5hbWU+PHVzZXMtbGljZW5zZSByZWY9ImxpY2Vuc2UtMjgwMkI2MjMiLz48ZGVwZW5kZW5jaWVzPjxkZXBlbmRlbmN5IHBhdGg9InRvb2xzIj48bWluLXJldmlzaW9uPjxtYWpvcj4yMjwvbWFqb3I+PC9taW4tcmV2aXNpb24+PC9kZXBlbmRlbmN5PjwvZGVwZW5kZW5jaWVzPjwvbG9jYWxQYWNrYWdlPjwvbnMyOnJlcG9zaXRvcnk+";

    /** Gradle 8.14 启动器，与一档同构，只换料仓目录与缺料提示。 */
    static String launcher(String C) {
        return "#!/system/bin/sh\n"
             + "# Reticle chain 生成，install/repair 会覆盖，别手改\n"
             + "T=" + Chain.TMP + "\n"
             + "export JAVA_HOME=$T/jvm\n"
             + "export PATH=$T/bin:$JAVA_HOME/bin:/system/bin\n"
             + "export HOME=$T/home\n"
             + "export ANDROID_HOME=$T/sdk\n"
             + "export ANDROID_SDK_ROOT=$T/sdk\n"
             + "export LD_LIBRARY_PATH=$JAVA_HOME/lib:$JAVA_HOME/lib/server:$T/lib\n"
             + "export GRADLE_USER_HOME=${GUH:-$T/home/.gradle}\n"
             + "JAR=$(ls " + Chain.q(C) + "/gradle8/lib/gradle-gradle-cli-main-*.jar 2>/dev/null | head -1)\n"
             + "if [ -z \"$JAR\" ]; then echo \"Reticle：料仓里没有 Gradle 8.14，先跑 chain install name=arch2\" >&2; exit 3; fi\n"
             + "case \" $* \" in\n"
             + "  *aapt2FromMavenOverride*) ;;\n"
             + "  *--version*|*-v*) ;;\n"
             + "  *) [ -x $T/bin/aapt2 ] && set -- \"$@\" \"-Pandroid.aapt2FromMavenOverride=$T/bin/aapt2\" ;;\n"
             + "esac\n"
             + "exec $JAVA_HOME/bin/java -Xmx64m -Xms64m -Djava.io.tmpdir=$T/tmp -Dorg.gradle.appname=gradle -jar \"$JAR\" \"$@\"\n";
    }

    /** 两件料的落位脚本。规矩与 Chain.script 一致：数据进料仓，可执行的进 tmp，大件用软链。 */
    static String script(String key, String C, String src) {
        StringBuilder b = new StringBuilder();
        b.append("set -u; C=").append(Chain.q(C)).append("; T=").append(Chain.q(Chain.TMP))
         .append("; SRC=").append(Chain.q(src))
         .append("; SC=").append(Chain.q(C + "/.stage/" + key))
         .append("; ST=").append(Chain.q(Chain.TMP + "/.stage/" + key))
         .append("; rm -rf $SC $ST; mkdir -p $SC $ST || exit 2; ");
        if (key.equals("gradle8")) {
            b.append("unzip -o -q $SRC -d $SC || exit 81; ");
            b.append("D=$SC/gradle-8.14; [ -d $D/lib ] || D=$(ls -d $SC/gradle-* 2>/dev/null | head -1); [ -d $D/lib ] || exit 82; ");
            b.append("mkdir -p $C/gradle8; rm -rf $C/gradle8/lib.old; [ -d $C/gradle8/lib ] && mv $C/gradle8/lib $C/gradle8/lib.old; ");
            b.append("mv $D/lib $C/gradle8/lib || exit 83; rm -rf $C/gradle8/lib.old; ");
        } else if (key.equals("plat36")) {
            b.append("unzip -o -q $SRC -d $SC || exit 91; ");
            b.append("D=$SC/android-36; [ -d $D ] || D=$(ls -d $SC/android-* 2>/dev/null | head -1); [ -f $D/android.jar ] || exit 92; ");
            b.append("mkdir -p $C/sdk/platforms $T/sdk/platforms $T/sdk/licenses; ");
            b.append("rm -rf $C/sdk/platforms/android-36; mv $D $C/sdk/platforms/android-36 || exit 93; ");
            b.append("printf '%s' '").append(PKG36).append("' | base64 -d > $C/sdk/platforms/android-36/package.xml || exit 94; ");
            b.append("ln -sfn $C/sdk/platforms/android-36 $T/sdk/platforms/android-36; ");
            b.append("printf '24333f8a63b6825ea9c5514f83c2829b004d1fee\\n84831b9409646a918e30573bab4c9c91346d8abd\\n' > $T/sdk/licenses/android-sdk-license; ");
        }
        b.append("rm -rf $SC $ST; rmdir $C/.stage 2>/dev/null; rmdir $T/.stage 2>/dev/null; echo done");
        return b.toString();
    }

    /** 一次装两件，走 Chain 的排队与日志，省得用户跑两遍。 */
    static String install(Context c, JSONObject a, File root) {
        List<Chain.It> todo = new ArrayList<Chain.It>();
        for (int i = 0; i < Chain.ARCH2.length; i++) {
            Chain.It it = Chain.find(Chain.ARCH2[i]);
            if (it != null) todo.add(it);
        }
        if (todo.size() == 0) return String.format(Locale.ROOT, Words.RC_BAD_NAME, "arch2");
        if (!rikka.shizuku.Shizuku.pingBinder()) return Words.RC_ERR_SHX;
        if (a.optInt("dry", 0) == 1) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < todo.size(); i++) sb.append(String.format(Locale.ROOT, Words.RC_INST_DRY, todo.get(i).label));
            return sb.toString();
        }
        if (Chain.BUSY) {
            return String.format(Locale.ROOT, Words.RC_BUSY,
                Long.valueOf((System.currentTimeMillis() - Chain.BUSY_AT) / 1000));
        }
        StringBuilder plan = new StringBuilder();
        for (int i = 0; i < todo.size(); i++) {
            if (plan.length() > 0) plan.append("、");
            plan.append(todo.get(i).label);
        }
        Chain.BUSY = true;
        Chain.BUSY_AT = System.currentTimeMillis();
        final Context ac = c.getApplicationContext();
        final JSONObject fa = a;
        final File fr = root;
        final List<Chain.It> fj = todo;
        try {
            new Thread(new Runnable() {
                public void run() {
                    try { Chain.runInstall(ac, fa, fr, fj, true); }
                    catch (Throwable t) { Chain.logf(ac, "！炸了：" + t); }
                    finally { Chain.BUSY = false; }
                }
            }).start();
        } catch (Throwable t) {
            Chain.BUSY = false;
            return String.format(Locale.ROOT, Words.RC_ERR_STEP, "起线程", Integer.valueOf(-1), String.valueOf(t));
        }
        return String.format(Locale.ROOT, Words.RC_INST_START, plan.toString());
    }
}
