package app.reticle;

/**
 * 构建机器的说明书与三个脚本，全产品唯一一份（2026-12-03 立）。
 *
 * 【是什么】gradle 工具部署环境时，往运行时目录铺四样东西：
 *   bin/run         起一次构建并立刻返回
 *   bin/run.worker  真跑 gradle 的那个，被 run 后台拉起
 *   bin/st          看一眼状态，--wait N 先等 N 秒（MCP 单条 60 秒，轮询用它）
 *   README.md       给 AI 看的说明书
 *
 * 【为什么是脚本不是 Java】这四样是环境的一部分，用户能看能改，改坏了重调一次 gradle 就重铺。
 *   构建本身不该塞回应用里做成第二个 build 工具，那正是 12-03 砍掉的那条路。
 *
 * 【边界】只写文本，不碰料仓、不判定。判定与部署在 Env.java。
 */
public class EnvDoc {

    /** 给 AI 的说明书。里面出现的路径都由参数给，不写死包名，三包各铺各的。 */
    static String readme(String C, String guh) {
        return "<!-- env v20261203c -->\n# Reticle 构建机器\n"
            + "\n"
            + "运行时 /data/local/tmp/reticle　料仓 " + C + "\n"
            + "这份是给 AI 看的。构建相关的东西都在这儿，不用去查别处。\n"
            + "\n"
            + "## 一 三步开工\n"
            + "\n"
            + "1 起。立刻返回，不等编译。\n"
            + "\n"
            + "    sh /data/local/tmp/reticle/bin/run /sdcard/你的工程 assembleDebug\n"
            + "\n"
            + "2 轮。一条一轮，sleep 由脚本自己睡。**timeout_ms 必须写 59000**，默认 30 秒会掐断。\n"
            + "\n"
            + "    shell timeout_ms=59000 sh /data/local/tmp/reticle/bin/st --wait 55\n"
            + "\n"
            + "3 读。三种回答，看见 DONE 或 FAIL 就停。\n"
            + "\n"
            + "    RUNNING 72s task=assembleDebug\n"
            + "    DONE 68s /sdcard/工程/app/build/outputs/apk/debug/app-debug.apk\n"
            + "    FAIL 41s exit=1 log=…（附最多三行错误关键行）\n"
            + "\n"
            + "编译期间别 force-stop 应用，会连着构建一起没。\n"
            + "这一节要是跑不通，先看 $T/bin 里有没有 run 与 st。没有就是部署还没铺完，\n"
            + "调一次空的 gradle 让它补；还补不上就报「缺哪几项」，别自己拼命令硬扛。\n"
            + "\n"
            + "## 二 两个套餐\n"
            + "\n"
            + "| 工程写的 AGP | 用哪个启动器 | SDK |\n"
            + "|---|---|---|\n"
            + "| 9.x | /data/local/tmp/reticle/bin/gradle（Gradle 9.9.1） | platform 37 |\n"
            + "| 8.4~8.x | /data/local/tmp/reticle/bin/gradle8（Gradle 8.14） | platform 36 |\n"
            + "| 低于 8.4 | 编不了 | — |\n"
            + "\n"
            + "bin/run 会自己读工程里的 AGP 版本选档。读不到就按一档走，要强制二档就手工调\n"
            + "`bin/gradle8` 或改 bin/run 里的 TIER。\n"
            + "\n"
            + "## 三 环境变量（启动器里已经设好，自己裸调 gradle 时要照设）\n"
            + "\n"
            + "    JAVA_HOME=/data/local/tmp/reticle/jvm\n"
            + "    ANDROID_HOME=/data/local/tmp/reticle/sdk\n"
            + "    ANDROID_SDK_ROOT=/data/local/tmp/reticle/sdk\n"
            + "    GRADLE_USER_HOME=" + guh + "\n"
            + "    LD_LIBRARY_PATH=$JAVA_HOME/lib:$JAVA_HOME/lib/server:/data/local/tmp/reticle/lib\n"
            + "\n"
            + "aapt2 必须顶掉 AGP 自带的（官方版是 x86_64，跑不了）：\n"
            + "\n"
            + "    -Pandroid.aapt2FromMavenOverride=/data/local/tmp/reticle/bin/aapt2\n"
            + "\n"
            + "bin/gradle 已经自动加了这条，别重复写。\n"
            + "\n"
            + "## 四 依赖与离线\n"
            + "\n"
            + "带 `--offline` 编，缓存里有就成，缺料立刻停，不会偷偷下 167 MB。\n"
            + "要联网灌依赖就去掉 --offline，第一次会下载，之后都离线。\n"
            + "依赖缓存在 GRADLE_USER_HOME 里，三包各一份，互不影响。\n"
            + "\n"
            + "料仓 " + C + "/.inbox 是自由投料口：自己下的 zip 扔进去，重调一次 gradle 工具，\n"
            + "按字节数与 sha256 认领，文件名随便。\n"
            + "\n"
            + "## 五 会撞的坑\n"
            + "\n"
            + "1 `/system/bin/aidl` 是 x86_64，exec 不了。工程开 aidl 就关掉 buildFeatures.aidl，或手写桩。\n"
            + "2 Room 的 schema 校验在 arm64 Android 上找不到 SQLite 原生库。症状是编到 :app:ksp*Kotlin 就炸，\n"
            + "  报 `No native library found for os.name=Linux, os.arch=aarch64`。它要 bionic 编的那份（native/Linux-Android/aarch64），\n"
            + "  用 -Dorg.sqlite.lib.path=<目录> 指过去，这个 -D 能传进 AGP 的 KSP worker。\n"
            + "3 platform 少了 package.xml，AGP 不认「已装」，会自己再下一份 167 MB。部署时已经补好，别删。\n"
            + "4 daemon 会常驻几个 GB。要杀就两个进程一起杀（gradle cli 和它 fork 的 daemon），只杀前者会留常驻。\n"
            + "5 内存紧张时编到一半会被系统杀。先 force-stop 别的应用，再重跑。\n"
            + "8 工程与料仓都在 /sdcard（fuse）上，`sed -i` 会留下 `原名XXXXXX` 的 0 字节垃圾，\n"
            + "  被 AGP 当资源扫进去就报 The file name must end with .xml。改文件整文件重写，别用 sed -i。\n"
            + "6 首次拉 AGP 是静默的，八分钟里日志可能只有一行。判存活别看日志，看\n"
            + "  /proc/<pid>/io 的 wchar 有没有涨；没涨再杀，别按「没输出」就重来。\n"
            + "7 jvm 下所有二进制都要 LD_LIBRARY_PATH，不只是 gradle。裸调 javac 会报\n"
            + "  library \"libz.so.1\" not found，把第三节那串环境变量照设一遍就好。\n"
            + "\n"
            + "## 六 目录\n"
            + "\n"
            + "    /data/local/tmp/reticle/bin       启动器与脚本，可改，重调 gradle 会重铺\n"
            + "    /data/local/tmp/reticle/jvm       JDK 21\n"
            + "    /data/local/tmp/reticle/sdk       platform 37 / 36，build-tools 36，platform-tools\n"
            + "    /data/local/tmp/reticle/log       构建日志与 run.state\n"
            + "    /data/local/tmp/reticle/home      GRADLE_USER_HOME 与 HOME\n"
            + "    " + C + "      料仓，大件都在这儿，可备份可迁移\n"
            + "    " + C + "/.inbox            自己投的料放这儿\n"
            + "\n"
            + "料仓里的东西可以整个换掉：换 Gradle 版本就把发行版解开到 " + C + "/gradle，\n"
            + "换 platform 就换 " + C + "/sdk/platforms 下的目录。换完重调一次 gradle 工具，能跑就算数。\n";
    }

    /**
     * doc=1 的返回：先五行提要，再全本。
     * 手册是运行时产物，环境没装时磁盘上没有这个文件，所以这一路不读盘、不出手，纯拼字符串。
     */
    static String brief(String C, String guh) {
        return "【提要】完整手册在下面。先记这五条，细节往下找。\n"
            + "1 两档：AGP 9.x 走 bin/gradle（Gradle 9.9.1）＋platform 37；8.4~8.x 走 bin/gradle8（8.14）＋36；低于 8.4 编不了。\n"
            + "2 aapt2 恒为 /data/local/tmp/reticle/bin/aapt2，换 build-tools 不动它。\n"
            + "3 换件要落位：Gradle 换 lib 目录（两档是两个目录）、platform 要带 package.xml。\n"
            + "4 「就位」只查文件在不在，不跑编译；绿灯不等于能编。\n"
            + "5 起构建三步在第一节，撞墙看第五节。\n"
            + "\n── 以下为完整手册 ──\n"
            + readme(C, guh);
    }

    /** 起一次构建：查重、选档、后台拉起、写状态、立刻返回。 */
    static String runSh() {
        return "#!/system/bin/sh\n"
            + "# env v20261203c\n"
            + "# Reticle 构建包装。改坏了删掉，重调 gradle 工具会重铺。\n"
            + "T=/data/local/tmp/reticle\n"
            + "D=\"$1\"\n"
            + "if [ -z \"$D\" ]; then echo \"用法：sh $T/bin/run <工程目录> [task]\"; exit 2; fi\n"
            + "if [ ! -d \"$D\" ]; then echo \"没有这个目录：$D\"; exit 2; fi\n"
            + "TSK=\"${2:-assembleDebug}\"\n"
            + "mkdir -p $T/log 2>/dev/null\n"
            + "ST=$T/log/run.state\n"
            + "if [ -f \"$ST\" ]; then\n"
            + "  P=$(cut -d'|' -f1 \"$ST\")\n"
            + "  S=$(cut -d'|' -f5 \"$ST\")\n"
            + "  if [ \"$S\" = RUN ] && kill -0 \"$P\" 2>/dev/null; then\n"
            + "    T0=$(cut -d'|' -f2 \"$ST\")\n"
            + "    echo \"RUNNING pid=$P $(( $(date +%s) - T0 ))s 已在跑，不重开\"\n"
            + "    echo \"log=$(cut -d'|' -f6 \"$ST\")\"\n"
            + "    exit 0\n"
            + "  fi\n"
            + "fi\n"
            + "TIER=1\n"
            + "AGP=$(grep -rhoE 'com[.]android[.](application|library).{0,6}version.{0,3}[0-9]+[.][0-9]+' \"$D/build.gradle.kts\" \"$D/build.gradle\" \"$D/app/build.gradle.kts\" \"$D/app/build.gradle\" \"$D/gradle/libs.versions.toml\" 2>/dev/null | grep -oE '[0-9]+[.][0-9]+$' | head -1)\n"
            + "if [ -z \"$AGP\" ]; then echo \"！没读到 AGP 版本，按一档（Gradle 9.9.1 + platform 37）跑\"; echo \"  工程若是 8.x，把版本写成 id 'com.android.application' version '8.13.2' 再起\"; fi\n"
            + "case \"$AGP\" in 8.*) TIER=2;; esac\n"
            + "BIN=$T/bin/gradle\n"
            + "if [ \"$TIER\" = 2 ] && [ -x $T/bin/gradle8 ]; then BIN=$T/bin/gradle8; fi\n"
            + "if [ ! -x \"$BIN\" ]; then echo \"环境不全：$BIN 不存在或不执行，先调 gradle 工具\"; exit 3; fi\n"
            + "LOG=$T/log/run.$(date +%m%d-%H%M%S).log\n"
            + "nohup sh $T/bin/run.worker \"$D\" \"$TSK\" \"$BIN\" \"$ST\" \"$LOG\" > /dev/null 2>&1 &\n"
            + "P=$!\n"
            + "echo \"$P|$(date +%s)|$TSK|$D|RUN|$LOG||\" > \"$ST\"\n"
            + "echo \"RUNNING pid=$P task=$TSK tier=$TIER agp=${AGP:-未读到}\"\n"
            + "echo \"log=$LOG\"\n";
    }

    /** 真跑编译的那个。被 run 用 nohup 拉起，与调用方脱钩，否则 MCP 60 秒一掐就断。 */
    static String workerSh(String guh) {
        return "#!/system/bin/sh\n"
            + "# env v20261203c\n"
            + "D=\"$1\"; TSK=\"$2\"; BIN=\"$3\"; ST=\"$4\"; LOG=\"$5\"\n"
            + "T=/data/local/tmp/reticle\n"
            + "export JAVA_HOME=$T/jvm\n"
            + "export ANDROID_HOME=$T/sdk\n"
            + "export ANDROID_SDK_ROOT=$T/sdk\n"
            + "export HOME=$T/home\n"
            + "export GRADLE_USER_HOME=${GRADLE_USER_HOME:-" + guh + "}\n"
            + "export PATH=$T/bin:$T/jvm/bin:/system/bin\n"
            + "export LD_LIBRARY_PATH=$T/jvm/lib:$T/jvm/lib/server:$T/lib\n"
            + "P=$(cut -d'|' -f1 \"$ST\" 2>/dev/null)\n"
            + "T0=$(cut -d'|' -f2 \"$ST\" 2>/dev/null)\n"
            + "now=$(date +%s)\n"
            + "if ! cd \"$D\" 2>/dev/null; then echo \"$P|$T0|$TSK|$D|FAIL|$LOG||9\" > \"$ST\"; exit 9; fi\n"
            + "\"$BIN\" --console=plain --stacktrace -Dorg.gradle.jvmargs=-Xmx3072m -Dorg.gradle.daemon.idletimeout=300000 \"$TSK\" > \"$LOG\" 2>&1\n"
            + "E=$?\n"
            + "T1=$(date +%s)\n"
            + "APK=$(ls -t \"$D\"/app/build/outputs/apk/*/*.apk \"$D\"/*/build/outputs/apk/*/*.apk 2>/dev/null | head -1)\n"
            + "if [ $E -eq 0 ]; then S=DONE; else S=FAIL; fi\n"
            + "echo \"$P|$T0|$TSK|$D|$S|$LOG|$APK|$E\" > \"$ST\"\n"
            + "echo \"[$S] $(date) exit=$E ${APK}\" >> \"$LOG\"\n";
    }

    /** 看状态。--wait N 先睡 N 秒再答，配合 MCP 的 60 秒上限用。 */
    static String stSh() {
        return "#!/system/bin/sh\n"
            + "# env v20261203c\n"
            + "T=/data/local/tmp/reticle\n"
            + "ST=$T/log/run.state\n"
            + "W=0\n"
            + "if [ \"$1\" = \"--wait\" ]; then W=\"$2\"; fi\n"
            + "[ -n \"$W\" ] || W=0\n"
            + "echo \"$W\" | grep -qE '^[0-9]+$' || W=0\n"
            + "if [ \"$W\" -gt 0 ]; then sleep \"$W\"; fi\n"
            + "if [ ! -f \"$ST\" ]; then echo \"IDLE 没跑过构建。起：sh $T/bin/run <工程目录> [task]\"; exit 0; fi\n"
            + "L=$(cat \"$ST\")\n"
            + "P=$(echo \"$L\" | cut -d'|' -f1)\n"
            + "T0=$(echo \"$L\" | cut -d'|' -f2)\n"
            + "TSK=$(echo \"$L\" | cut -d'|' -f3)\n"
            + "S=$(echo \"$L\" | cut -d'|' -f5)\n"
            + "LOG=$(echo \"$L\" | cut -d'|' -f6)\n"
            + "APK=$(echo \"$L\" | cut -d'|' -f7)\n"
            + "E=$(echo \"$L\" | cut -d'|' -f8)\n"
            + "NOW=$(date +%s)\n"
            + "EL=$((NOW-T0))\n"
            + "if [ \"$S\" = RUN ]; then\n"
            + "  if kill -0 \"$P\" 2>/dev/null; then\n"
            + "    echo \"RUNNING ${EL}s task=$TSK\"\n"
            + "    echo \"log=$LOG\"\n"
            + "    exit 0\n"
            + "  fi\n"
            + "  S=FAIL; E=-1\n"
            + "fi\n"
            + "if [ \"$S\" = DONE ]; then\n"
            + "  echo \"DONE ${EL}s $APK\"\n"
            + "else\n"
            + "  echo \"FAIL ${EL}s exit=$E log=$LOG\"\n"
            + "  awk '/What went wrong/{f=1} f{print; if(/Try:/) exit}' \"$LOG\" 2>/dev/null | head -16\n"
            + "  grep -m1 -E '^(e: |error: )' \"$LOG\" 2>/dev/null\n"
            + "fi\n";
    }
}
