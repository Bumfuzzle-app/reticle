package app.reticle;

/**
 * 31 号单（2026-10-08）· 全部面向用户文案的唯一集中地（阶段二起，散落的文案都收到这里）。
 * 口径：说人话、够用就好；不出现命令／端口／日志／版本号这类词。
 * 命名：OB_ = 引导页；MA_ = 主界面（首页／配置页／高级页／底部导航）；NT_ = 通知与通知栏；
 *       CF_ = 配置页条目；WD_ = 看门狗那句话；TL_ = 给助手的工具说明；ST_ = 系统里露出的名字；
 *       RP_ = 给助手的回话（工具返回的那句话，界面上看不到）。
 * 改文案只改这一个文件。
 */
public class Words {

    // ═══════════ 开屏 · 首启（2026-11-27） ═══════════
    public static volatile String SPLASH_TIP = "点击进入引导页";
    // 2026-12-04 英文适配：副标题与语言轮的小字（原来硬写在 SplashSpec 里）
    public static volatile String SPLASH_SLOGAN = "让我们开始吧";
    // 2026-12-04：配置页的语言胶囊。标题两行并写，不随语言变（用户口径）
    public static volatile String CF_LANG_T = "Language / 语言";
    public static volatile String CF_LANG_D = "改完立刻生效，界面会重载";
    public static volatile String[] CF_LANG_OPTS = { "中文", "English" };

    // ═══════════ 引导页 · 三页（2026-11-27 起，Compose 版；旧 OB_ 留给旧引导页，不共用） ═══════════
    public static volatile String G_BACK = "返回";
    public static volatile String G_NEXT = "下一步";
    public static volatile String G_SKIP = "先这样，进 Reticle";

    // 第 1 页 · 认识（2026-12-04 文案重写）
    public static volatile String G_P1_MARK = "01 / 03 · 认识";
    public static volatile String G_P1_FOOT = "数据与运算全程驻留本地。";
    public static volatile String G_P1_TITLE = "Reticle 赋予 AI Agent 近乎全面操控手机的能力";
    public static volatile String G_P1_LEAD = "Reticle 在手机本地运行服务，将「屏幕读取、点击、滑动」等交互操作，通过标准协议交由您的 AI 助手执行。";
    public static volatile String G_P1_T1 = "MCP";
    public static volatile String G_P1_N1 = "Model Context Protocol";
    public static volatile String G_P1_D1 = "AI 调用工具的通用标准。兼容此协议的客户端，即可向本服务下发指令。";
    public static volatile String G_P1_T2 = "工具";
    public static volatile String G_P1_N2 = "Tool";
    // %d 是工具数，界面按 ToolTags.count() 填
    public static volatile String G_P1_D2 = "提供 %d 项自动化能力，涵盖截图、点击、滑动、渲染 PDF/PNG，执行 shell 命令，安装 Gradle 构建环境等能力。";
    public static volatile String G_P1_T3 = "本地";
    public static volatile String G_P1_N3 = "Local · 127.0.0.1";
    public static volatile String G_P1_D3 = "所有数据处理均在当前手机端完成，无需经过任何云端服务器。";

    // 第 2 页 · 权限（2026-12-04 文案重写）
    public static volatile String G_P2_MARK = "02 / 03 · 权限";
    public static volatile String G_P2_TITLE = "授予必要的系统权限";
    public static volatile String G_P2_LEAD = "Reticle 需要获取以下四项权限。为保障您的知情权，Reticle 不会代您点击「允许」，而是直接引导至对应的系统设置页面。";
    public static volatile String G_P2_K1 = "屏幕读取与交互";
    public static volatile String G_P2_K1T = "无障碍服务 · Accessibility Service";
    public static volatile String G_P2_K1D = "允许本应用读取屏幕内容并模拟点击、滑动、截屏等操作。";
    public static volatile String G_P2_K2 = "文件存储读写";
    public static volatile String G_P2_K2T = "所有文件访问 · MANAGE_EXTERNAL_STORAGE";
    public static volatile String G_P2_K2D = "获取设备存储空间的读写权限，用于截图保存、图像生成及文件修改。";
    public static volatile String G_P2_K3 = "任务状态通知";
    public static volatile String G_P2_K3T = "通知 · POST_NOTIFICATIONS";
    public static volatile String G_P2_K3D = "用于接收任务执行完毕的提醒及状态栏的实时通知（实况窗）。";
    public static volatile String G_P2_K4 = "核心能力 — 执行 shell 指令";
    public static volatile String G_P2_K4T = "Shizuku · ADB 授权";
    public static volatile String G_P2_K4D = "借助系统的 ADB 权限执行应用安装与命令运行。";
    public static volatile String G_P2_SHZ_0 = "没装";
    public static volatile String G_P2_SHZ_1 = "没在跑";
    public static volatile String G_P2_SHZ_2 = "没授权";
    public static volatile String G_P2_SHZ_GET = "去装";
    public static volatile String G_P2_SHZ_OPEN = "打开";
    public static volatile String G_P2_SHZ_ASK = "授权";
    public static volatile String G_SKIP_T = "您确定要跳过引导吗？";
    public static volatile String G_SKIP_D = "稍后可在配置页继续设置和重跑引导";
    public static volatile String G_SKIP_CANCEL = "取消";
    public static volatile String G_SKIP_OK = "确定";
    public static volatile String G_P2_MUST = "必需";
    public static volatile String G_P2_SOFT = "建议";
    public static volatile String G_P2_NEED = "需 Shizuku";
    public static volatile String G_P2_ON = "已开";
    public static volatile String G_P2_OFF_STATE = "未开";
    public static volatile String G_P2_OFF = "去开启";
    public static volatile String G_P2_GRANT = "去授予";
    public static volatile String G_P2_ALLOW = "允许";
    public static volatile String G_P2_READY = "权限配置就绪。";
    public static volatile String G_P2_RETRY = "开好了，再看一眼";
    public static volatile String G_P2_FOOT = "您随时可以在首页「配置」中调整上述权限。";

    // 第 3 页 · 连接（2026-12-04 文案重写）
    public static volatile String G_P3_MARK = "03 / 03 · 连接";
    public static volatile String G_P3_TITLE = "配置客户端连接";
    public static volatile String G_P3_LEAD = "请在客户端的 MCP 设置中新建一个连接服务，并填入以下信息。";
    public static volatile String G_P3_ETAG = "端点（Endpoint）";
    public static volatile String G_P3_EDESC = "客户端调用的服务地址。127.0.0.1 代表当前设备（手机）的本地回环地址。";
    public static volatile String G_P3_HTAG = "请求头 · Header";
    public static volatile String G_P3_HDESC = "每次请求都要带的一行凭证；Bearer 后面是令牌（Token），这把钥匙的齿。";
    public static volatile String G_P3_HNAME = "请求头名称 ";
    public static volatile String G_P3_NTAG = "请求头名称（Header Name）";
    public static volatile String G_P3_NDESC = "指定携带身份凭证的 HTTP 请求头字段，通常默认为此名称。";
    public static volatile String G_P3_VTAG = "请求头值（Header Value）";
    public static volatile String G_P3_VDESC = "请完整复制整行内容。Bearer 后的字符串为访问令牌（Token），相当于连接验证的密钥。";
    public static volatile String G_P3_WAIT_T = "等待初次连接请求";
    public static volatile String G_P3_WAIT_S = "监听地址：本机 · ";
    public static volatile String G_P3_OK_T = "连上了";
    public static volatile String G_P3_OK_S = "第一次请求来自 ";
    public static volatile String G_P3_COPY = "复制";
    public static volatile String G_P3_COPIED = "已复制";
    public static volatile String G_P3_WAIT = "等着第一次握手（Handshake）……";
    public static volatile String G_P3_OK = "连上了 · 第一次请求来自 ";
    public static volatile String G_P3_DONE = "完成配置，进入 Reticle";
    public static volatile String G_P3_FOOT = "后续您可以在首页「配置 → 连接」中随时查看或修改这些信息。";
    public static volatile String G_P3_UNKNOWN = "未知请求";

    // ═══════════ 引导页 · 通用 ═══════════
    public static volatile String OB_TITLE_C = "Reticle";
    public static volatile String OB_BYE = "Reticle 已就绪。\n重跑引导：配置页「重跑一遍引导」。";
    public static volatile String OB_SUB = "先看它是什么，再开权限、试一试。";
    public static volatile String OB_STEP0 = "是什么";
    public static volatile String OB_STEP1 = "连接 Shizuku";
    public static volatile String OB_STEP2 = "开无障碍";
    public static volatile String OB_STEP3 = "文件访问";
    public static volatile String OB_STEP4 = "试一试";
    public static volatile String OB_NEXT = "下一步";
    public static volatile String OB_DONE = "完成";
    public static volatile String OB_SKIP = "暂不配置，稍后可在配置页重跑。";
    public static volatile String OB_RETRY = "重新检测";

    // ═══════════ 48 号单（2026-10-12）· 引导页 · 第 0 屏：这应用是干嘛的（大白话，先讲清再要权限） ═══════════
    public static volatile String OB_S0_T = "Reticle 是干嘛的";
    public static volatile String OB_S0_P1 = "豆包、Kimi 这类 App 不让外部工具插手。";
    public static volatile String OB_S0_P2 = "Reticle 接能填地址和请求头的 MCP 客户端。\n不绑定某一款。";
    public static volatile String OB_S0_P3 = "配好后，它替 AI 看屏、点屏。\n每一下都由你发起。";
    public static volatile String OB_S0_P4 = "三样权限，给它当手和眼睛。";
    public static volatile String OB_S0_L1 = "Shizuku：让它替你点屏幕、替你跑命令";
    public static volatile String OB_S0_L2 = "无障碍：让它能看见屏幕上的内容、能点";
    public static volatile String OB_S0_L3 = "文件访问：让它能读写手机里的文件";

    // ═══════════ 引导页 · 第 1 步：Shizuku ═══════════
    public static volatile String OB_S1_LEAD = "Shizuku 把系统权限借给 Reticle。\n不用电脑和 root。";

    public static volatile String OB_S1_NONE_T = "尚未安装 Shizuku";
    public static volatile String OB_S1_NONE_D = "先装 Shizuku，再回本页。";
    public static volatile String OB_S1_NONE_B1 = "下载 Shizuku";
    public static volatile String OB_S1_NONE_B2 = "装好了，检测一下";

    public static volatile String OB_S1_OFF_T = "已安装 Shizuku，但服务未运行";
    public static volatile String OB_S1_OFF_D = "点下面按钮打开 Shizuku，按提示启动。\n然后回本页。";
    public static volatile String OB_S1_OFF_B1 = "打开 Shizuku";
    public static volatile String OB_S1_OFF_B2 = "已启动，检测一下";

    public static volatile String OB_S1_NO_T = "最后一步：授权 Reticle";
    public static volatile String OB_S1_NO_D = "点下面按钮，弹窗选「允许」。";
    public static volatile String OB_S1_NO_B1 = "请求授权";
    public static volatile String OB_S1_WAIT = "等授权：弹窗选「允许」。";
    public static volatile String OB_S1_DENY = "没成功。\n再点「请求授权」，选「允许」。";
    public static volatile String OB_S1_NEED_RUN = "Shizuku 没运行。\n先点「打开 Shizuku」再授权。";
    public static volatile String OB_S1_REQ_FAIL = "请求没发出。确认 Shizuku 在运行再点。";
    public static volatile String OB_S1_NO_POPUP = "没弹窗？到 Shizuku 应用管理里手动打开。";

    public static volatile String OB_S1_OK_T = "Shizuku 已连接";
    public static volatile String OB_S1_OK_D = "已获系统权限，点击与命令可用。";

    // ═══════════ 引导页 · 第 2 步：无障碍 ═══════════
    public static volatile String OB_S2_LEAD = "无障碍让 Reticle 读屏、认字、点击。";
    public static volatile String OB_S2_T = "把 Reticle 的开关打开";
    public static volatile String OB_S2_D = "点下面按钮去设置，打开 Reticle 开关。\n然后回本页。";
    public static volatile String OB_S2_FIX = "开关灰色：设置 › 应用 ›\nReticle，点「解除限制」。";
    public static volatile String OB_S2_WD = "部分系统会关掉无障碍。\n本应用可自动恢复，能关。";
    public static volatile String OB_S2_B1 = "去打开";
    public static volatile String OB_S2_NO_T = "尚未检测到无障碍已开启";
    public static volatile String OB_S2_NO_D = "去设置打开无障碍开关，再点「重新检测」。";
    public static volatile String OB_S2_OK_T = "无障碍已开启";
    public static volatile String OB_S2_OK_D = "屏幕读取、文字识别与点击能力已就绪。";

    // ═══════════ 引导页 · 第 3 步：所有文件访问（35 号单） ═══════════
    public static volatile String OB_S3F_LEAD = "命令和结果存在本应用文件夹。\n开「所有文件访问」才能读写。";
    public static volatile String OB_S3F_NO_T = "允许 Reticle 访问其专属文件夹";
    public static volatile String OB_S3F_NO_D = "点下面按钮，开「所有文件访问」。";
    public static volatile String OB_S3F_B1 = "去打开";
    public static volatile String OB_S3F_B2 = "已开启，重新检查";
    public static volatile String OB_S3F_OK_T = "已可访问专属文件夹";
    public static volatile String OB_S3F_OK_D = "此权限已配置完成，无需再次设置。";
    // 45 号单：「收成一份」——这条与 OB_S3F_LEAD 讲的是同一件事，已并入 LEAD，不再单独显示
    public static volatile String OB_S3F_HINT = "找不到？回主界面再点「去打开」，等几秒。";
    public static volatile String OB_S3F_OLD_T = "此系统无需单独开启";
    public static volatile String OB_S3F_OLD_D = "本系统用常规存储权限即可。\n点「下一步」。";

    // ═══════════ 引导页 · 第 4 步：自检 ═══════════
    public static volatile String OB_S3_LEAD = "点「开始自检」，自动检测四项。";
    public static volatile String OB_S3_B1 = "开始自检";
    public static volatile String OB_S3_RUNNING = "正在检测…（约 5 秒）";
    public static volatile String OB_S3_AGAIN = "重新检测";
    public static volatile String OB_S3_ALL_OK = "四项检测全部通过，可以正常使用。";
    public static volatile String OB_S3_SOME_BAD = "有项目没过。\n修好再点「再测一遍」。";

    public static volatile String OB_C1 = "看屏幕";
    public static volatile String OB_C2 = "点屏幕";
    public static volatile String OB_C3 = "认字";
    public static volatile String OB_C4 = "跑命令";

    public static volatile String OB_FIX_A11Y = "修法：回上一步打开无障碍。";
    public static volatile String OB_FIX_SHZ = "修法：回第 1 步启动 Shizuku 并授权。";
    public static volatile String OB_FIX_OCR = "修法：先开无障碍；仍失败就重启。";
    public static volatile String OB_FIX_SHOT = "修法：先打开无障碍。";

    // ═══════════ 引导页 · 第 5 屏：你只需要知道这些（45 号单） ═══════════
    // 标题／副标题／9 条正文都在 Manual.java（唯一数据源＝与「详细说明·上手章」同一份文字）
    public static volatile String OB_MIN_NEXT = "下一步";
    public static volatile String OB_MIN_GO = "知道了，开始用";

    // ═══════════ 详细说明页（45 号单：主界面大标题右边的圆形「?」） ═══════════
    public static volatile String MN_TITLE = "详细说明";
    public static volatile String MN_SUB = "Reticle 是怎么来的、能干什么、干不了什么";
    public static volatile String MN_BACK_DIR = "← 目录";
    public static volatile String MN_BACK_UP = "← 返回";
    public static volatile String MN_TAIL = "这一页随应用一起走：文案只维护一处，改一次、两处（引导与这里）一起变。";
    // 12-05：使用手册改成二级页，目录上三个胶囊
    public static volatile String MN_TOC_SUB = "三块内容，点进去看。";
    public static volatile String MN_TOC_INTRO_T = "Reticle 是什么";
    public static volatile String MN_TOC_INTRO_D = "定位、传输、三件授权与边界";
    // 数字由 ToolTags.clusterToolCount() 填，加工具不用改这里（12-09 从写死的 19 改过来）
    public static volatile String MN_TOC_TOOLS_T = "%d 个工具";
    public static volatile String MN_TOC_TOOLS_D = "每个工具的描述原文、参数与实现依赖";
    public static volatile String MN_TOC_FIX_T = "问题排查";
    public static volatile String MN_TOC_FIX_D = "接入、授权、掉线处理";
    public static volatile String MN_FIX_OFF = "问题排查暂不可用；这不是 bug。";
    public static volatile String MA_HELP_DESC = "详细说明：来历、能干什么、干不了什么。";

    // ═══════════ 引导页 · 弹出来的短提示（toast） ═══════════
    public static volatile String OB_TOAST_STORE = "请先下载并安装 Shizuku。";
    public static volatile String OB_TOAST_SHZ = "无法打开 Shizuku，请从桌面手动启动。";
    public static volatile String OB_TOAST_A11Y = "打不开设置。手动去：\n设置 › 快捷与辅助 › 无障碍。";
    public static volatile String OB_TOAST_FILES = "打不开设置。手动去：\n设置 › 应用 › Reticle，\n点「权限」。";

    // ═══════════ 主界面 · 顶部与首页 ═══════════
    public static volatile String MA_TITLE_A = "Reticle";
    public static volatile String MA_TITLE_B = "Alpha";
    public static volatile String MA_TITLE_DESC_A = "标题 Reticle，点一下切换成 Alpha";
    public static volatile String MA_TITLE_DESC_B = "标题 Alpha，点一下切回 Reticle";
    public static volatile String MA_SUB_TAIL = " · 看屏幕 · 点屏幕 · 认字 · 跑命令";

    public static volatile String MA_SEC_STATUS = "运行状态";
    public static volatile String MA_STAT_MCP = "MCP 服务";
    public static volatile String MA_STAT_BY = "由下列三项权限支撑";
    public static volatile String MA_STAT_A11Y = "无障碍";
    public static volatile String MA_STAT_SHZ = "Shizuku";
    public static volatile String MA_STAT_NOTI = "通知";

    public static volatile String MA_MCP_ON = "运行中";
    public static volatile String MA_MCP_OFF = "未运行";
    public static volatile String MA_A11Y_ON = "在册 ✓";
    public static volatile String MA_A11Y_MAYBE = "疑似在册";
    public static volatile String MA_A11Y_OFF = "不在册";
    public static volatile String MA_A11Y_EMPTY = "读回为空";
    public static volatile String MA_A11Y_ERR = "读取失败";

    // ───────── 53 号单：无障碍「连接态」（★在册 ≠ 能用） ─────────
    public static volatile String MA_A11Y_CONN_OK = "已连接 ✓";
    public static volatile String MA_A11Y_CONN_DISC = "在册未连接";
    public static volatile String MA_A11Y_CONN_NOT = "不在册";
    public static volatile String MA_A11Y_CONN_UNK = "读取失败";
    public static volatile String MA_A11Y_HINT_DISC = "在册但没接上。\n等十几秒，或点「修一次」。";
    public static volatile String MA_A11Y_HINT_NOT = "不在册。看门狗会自动写回；\n写不回就去设置打开。";
    public static volatile String MA_BTN_A11Y_FIX = "修一次（重连无障碍）";
    public static volatile String MA_BTN_A11Y_FIX_D = "把自己那条删掉再写回。\n只动本应用。";
    public static volatile String MA_MSG_A11Y_FIXING = "正在重连无障碍…（约 3~8 秒）";
    public static volatile String MA_MSG_A11Y_FIXED = "无障碍修复：";
    public static volatile String MA_SHZ_OFF = "未运行";
    public static volatile String MA_SHZ_OLD = "版本过旧";
    public static volatile String MA_SHZ_OK = "已授权 ✓";
    public static volatile String MA_SHZ_NO = "未授权";
    public static volatile String MA_SHZ_ERR = "查询异常";
    public static volatile String MA_NOTI_ON = "已开启";
    public static volatile String MA_NOTI_OFF = "未开启";
    public static volatile String MA_NOTI_NA = "无需";

    public static volatile String MA_HINT_TAP_CARD = "轻点任一状态卡片即可刷新";
    public static volatile String MA_HINT_LOCAL_BUILD = "本机可自己打包 App。\n由 AI 调用。";
    public static volatile String MA_MSG_STATUS_REFRESHED = "状态已刷新";

    public static volatile String MA_SEC_TOOLS = "常用";
    public static volatile String MA_TILE_SELFTEST = "一键自检";
    public static volatile String MA_TILE_SELFTEST_D = "一次完成回铃与核心能力检测";
    public static volatile String MA_TILE_RESTART = "重启服务";
    public static volatile String MA_TILE_RESTART_D = "重新启动 MCP 服务";
    public static volatile String MA_TILE_REFRESH = "刷新状态";
    public static volatile String MA_TILE_REFRESH_D = "重新读一遍运行状态";
    public static volatile String MA_MSG_REFRESHED = "已刷新";
    public static volatile String MA_TILE_A11Y_SET = "无障碍设置";
    public static volatile String MA_TILE_A11Y_SET_D = "打开系统的无障碍页";

    public static volatile String MA_MSG_SELFTESTING = "正在自检…（约 5 秒）";
    public static volatile String MA_SELFTEST_HEAD = "自检结果";
    public static volatile String MA_MSG_SELFTEST_ERR = "自检异常：";
    public static volatile String MA_MSG_RESTARTED = "已请求重启，不会重复启动。";
    public static volatile String MA_MSG_RESTART_ERR = "重启失败：";

    // 120 号单（2026-12-01）：功能页换血，界面进 Compose，文案照旧只在这一处
    public static volatile String HF_MCP_LIVE = "在听";
    /** 12-03 夜：收到请求时状态块的标题换成这句 */
    public static volatile String MA_STAT_MCP_BUSY = "MCP 在忙";
    // 自检只说人话：原始 JSON 只给 /selfcheck，界面与 status 走这几句
    public static volatile String ST_CHK_ALL = "%d 项全过";
    public static volatile String ST_CHK_SUM = "%d 项里过了 %d 项，没过的：";
    public static volatile String ST_CHK_UNKNOWN = "有一项没回话";
    public static volatile String ST_CHK_BADTOKEN = "无令牌请求该被拒";
    public static volatile String ST_CHK_INIT = "和客户端握手";
    public static volatile String ST_CHK_LIST = "工具清单";
    public static volatile String ST_CHK_DL = "下载工具";
    public static volatile String ST_CHK_PING = "回声";
    public static volatile String ST_CHK_BUZZ = "震动通路";
    public static volatile String HF_MCP_DEAD = "没在听";
    public static volatile String HF_FIX_NOTE = "只删自己那条再写回。";
    public static volatile String HF_TOOL_LOADING = "工具清单还没读回来。";
    public static volatile String HF_TOOL_NONE = "这一簇现在用不了。";
    public static volatile String HF_NO_PAGE = "打不开系统那一页。";
    public static volatile String HF_NO_SHZ = "这台手机上没有 Shizuku。";
    public static volatile String HF_FOOT_LIVE = "不联网 · 不经服务器 · 全在本机";

    // ★120 号单二修（2026-12-01 夜）：功能页推倒重做，新加的几个词
    public static volatile String HF_BUSY = "在忙";
    // 12-09 第十一轮：功能页的 film 渲染胶囊（独立于工具请求行，可与其它工具并行显示）
    public static volatile String HF_FILM_TAG = "出片";
    public static volatile String HF_FILM_PREP = "准备页面…";
    public static volatile String HF_FILM_FRAMES = "%d/%d 帧";
    public static volatile String HF_FILM_LEFT = "还剩 %s";
    public static volatile String HF_FILM_PREVIEW = "抽帧 %d/%d";
    public static volatile String HF_FILM_PCT = "%d%%";
    public static volatile String HF_T_SEC = "%d 秒";
    public static volatile String HF_T_MIN = "%d 分";
    public static volatile String HF_T_MIN_SEC = "%d 分 %d 秒";
    public static volatile String HF_T_HOUR = "%d 小时";
    public static volatile String HF_COPIED = "已复制";
    public static volatile String HF_TAP_COPY = "点一下复制工具名";
    public static volatile String HF_SEC_ACT = "动作";
    public static volatile String HF_SEC_TOOL = "工具";

    // 12-09：渲染预热（film／render 的窗口预建）
    public static volatile String HF_PREHEAT_CAP = "渲染窗口不在，点这里预热";
    public static volatile String HF_PREHEAT_CAP_D = "预热过程中请不要切换应用，或上滑进入后台等操作";
    public static volatile String HF_PREHEAT_GO = "预热";
    public static volatile String HF_PREHEAT_DLG_T = "正在预热渲染窗口";
    public static volatile String HF_PREHEAT_DLG_M = "加载中（请勿切换应用或上滑进入后台）";
    public static volatile String HF_PREHEAT_DLG_D = "film 与 render 的窗口建好后，这个弹窗会自己关掉。";
    public static volatile String HF_PREHEAT_DONE = "预热完成，film 与 render 可以用了。";
    public static volatile String HF_PREHEAT_FAIL = "预热没完成，稍后再点一次。";

    // 12-03 第三版：状态灯、四张权限卡、工具轮播
    public static volatile String HF_SEC_PERM = "权限";
    public static volatile String HF_PERM_A11Y = "无障碍";
    public static volatile String HF_PERM_SHELL = "Shizuku";
    public static volatile String HF_PERM_NOTI = "通知";
    public static volatile String HF_PERM_FILES = "所有文件";
    public static volatile String HF_PERM_FILES_ON = "已授予";
    public static volatile String HF_PERM_FILES_OFF = "未授予";
    public static volatile String HF_A11Y_AGAIN = "再次点击前往系统无障碍设置页";
    public static volatile String HF_FILES_OK = "所有文件访问已授予";
    public static volatile String HF_FILES_JUMP = "已打开所有文件访问页";
    public static volatile String HF_SHZ_OK = "Shizuku 已授权";
    public static volatile String HF_SHZ_ASK = "已向 Shizuku 申请权限";
    public static volatile String HF_SHZ_DEAD = "Shizuku 没在运行，先把它打开";
    public static volatile String HF_PARAM_POS = "屏幕 0~1 比例坐标；点按／长按用";
    public static volatile String HF_PARAM_POS1 = "滑动起点，屏幕 0~1 比例坐标";
    public static volatile String HF_PARAM_POS2 = "滑动终点，屏幕 0~1 比例坐标";

    // ═══════════ 配置页 ═══════════
    public static volatile String CF_SEC_GUIDE = "引导";
    public static volatile String CF_GUIDE_T = "重跑一遍引导";
    public static volatile String CF_GUIDE_D = "重跑连接、无障碍、文件访问、自检。";
    public static volatile String CF_GUIDE_D_TODO = "「所有文件访问」未开，点这里去开。";

    public static volatile String CF_SEC_CONN = "连接";
    // ═══════════ 50 号单（2026-10-12）· 配置区：三个按钮＝名字即用途，各自写明「粘到哪个框」 ═══════════
    public static volatile String CF_BTN_HNAME = "复制请求头名称";
    public static volatile String CF_BTN_HVALUE = "复制请求头值（令牌）";
    public static volatile String CF_BTN_URL = "复制链接地址";
    public static volatile String CF_HINT_HNAME = "新建服务器后填「请求头 · 名称」。";
    public static volatile String CF_HINT_HVALUE = "同一页填「请求头 · 值」。";
    public static volatile String CF_HINT_URL = "填「服务器地址」，\n类型选 Streamable HTTP。";
    public static volatile String CF_CONN_LEAD = "在客户端新建一条 MCP 服务器（Streamable HTTP）。\n下三个按钮逐个复制、粘贴。\n客户端不限，认地址与请求头的都行。";
    public static volatile String CF_MSG_HNAME_OK_A = "已复制请求头名称：";
    public static volatile String CF_MSG_HNAME_OK_B = "。粘到客户端的「请求头 · 名称」。";
    public static volatile String CF_MSG_HNAME_ERR = "复制请求头名称失败：";
    public static volatile String CF_MSG_HVALUE_OK_A = "已复制请求头值（含 Bearer，共 ";
    public static volatile String CF_MSG_HVALUE_OK_B = " 个字符）。粘到「请求头 · 值」。";
    public static volatile String CF_MSG_HVALUE_ERR = "复制请求头值失败：";
    public static volatile String CF_MSG_URL_OK_A = "已复制链接地址：";
    public static volatile String CF_MSG_URL_OK_B = "。粘到客户端的「服务器地址」。";
    public static volatile String CF_MSG_URL_ERR = "复制链接地址失败：";

    public static volatile String CF_SEC_ADDR = "服务地址";
    public static volatile String CF_ADDR_LINE = "服务地址（仅本机）· 日志更新 ";
    public static volatile String CF_LOG_NONE = "无日志";

    public static volatile String CF_SEC_BEHAV = "行为";
    public static volatile String CF_SW_VIB_T = "静音模式下保留震动提醒";
    public static volatile String CF_SW_VIB_D = "开＝静音时也震。\n关＝跟随系统。都不发声。";
    public static volatile String CF_MSG_VIB_ON = "已开启：静音时也震";
    public static volatile String CF_MSG_VIB_OFF = "已关闭：尊重系统静音";
    // ── 通知块（系统设置入口 ＋ 两条常驻通知各自的开关）──
    public static volatile String CF_SEC_NOTI = "通知";
    public static volatile String CF_FOLD_SUB_NOTI = "系统通知设置 · 两条常驻通知";
    public static volatile String CF_NOTI_OPEN_T = "打开本应用的通知设置";
    public static volatile String CF_NOTI_OPEN_D = "进系统里这一页：权限、渠道、声音。";
    public static volatile String CF_NOTI_OPEN_FAIL = "打不开系统通知设置，去系统设置里找本应用。";
    public static volatile String CF_SW_ONLINE_T = "常驻「助手在线」通知";
    public static volatile String CF_SW_ONLINE_D = "开着：MCP 服务在听的时候，通知栏常驻一条。\n关着：不常驻。";
    public static volatile String CF_SW_WDN_T = "常驻「看门狗」通知";
    public static volatile String CF_SW_WDN_D = "开着：看门狗运行时，通知栏常驻一条。\n关着：不常驻。";
    public static volatile String CF_MSG_ONLINE_ON = "已开：常驻「助手在线」";
    public static volatile String CF_MSG_ONLINE_OFF = "已关：不常驻「助手在线」";
    public static volatile String CF_MSG_WDN_ON = "已开：常驻「看门狗」";
    public static volatile String CF_MSG_WDN_OFF = "已关：不常驻「看门狗」";
    public static volatile String CF_NOTI_NOTE = "两条都关掉，服务照跑，只是通知栏里看不见。\n系统可能因此更早回收后台，连不上时回来把开关打开。";
    public static volatile String CF_NOTI_ST_BOTH = "常驻 2 条";
    public static volatile String CF_NOTI_ST_ONLINE = "助手在线";
    public static volatile String CF_NOTI_ST_WD = "看门狗";
    public static volatile String CF_NOTI_ST_NONE = "不常驻";

    public static volatile String CF_SEC_WD = "无障碍看门狗";
    public static volatile String CF_SW_WD_T = "掉了自动重开";
    public static volatile String CF_SW_WD_D = "被系统关掉后自动重开本应用的无障碍。\n关着：打开 App 时也不改写名单。";
    public static volatile String CF_MSG_WD_ON = "已开启：掉了自动重开";
    public static volatile String CF_MSG_WD_OFF = "已关闭：不再自动重开";
    public static volatile String CF_ITEM_WD_CHECK = "立即检查一次";
    public static volatile String CF_ITEM_WD_CHECK_D = "立即检查；如未开启将自动恢复";
    public static volatile String CF_MSG_CHECKING = "检查中…";
    public static volatile String CF_MSG_WD_PREFIX = "看门狗：";
    public static volatile String CF_MSG_ERR_PREFIX = "异常：";

    public static volatile String CF_SEC_LOOK = "外观";
    public static volatile String CF_THEME_SYS = "跟随系统";
    public static volatile String CF_THEME_LIGHT = "浅色";
    public static volatile String CF_THEME_DARK = "深色";
    public static volatile String CF_BLACK_T = "极夜";
    public static volatile String CF_BLACK_D_ON = "开＝纯黑，OLED 更省电。\n关＝深灰。";
    public static volatile String CF_BLACK_D_OFF = "切换至「深色」主题后可开启此选项";

    // ★1.1.53：手感／缓动的标题与四档曲线名（界面不再硬写中文）
    public static volatile String CF_FEEL_T = "手感";
    public static volatile String CF_CURVE_T = "缓动曲线";
    public static volatile String CF_CURVE_1 = "匀速";
    public static volatile String CF_CURVE_2 = "先快";
    public static volatile String CF_CURVE_3 = "先慢";
    public static volatile String CF_CURVE_4 = "过冲";

    public static volatile String CF_DLG_CANCEL = "取消";
    public static volatile String CF_MSG_DLG_ERR = "弹窗失败：";

    // ═══════════ 高级页 ═══════════
    public static volatile String MA_SEC_TEST = "试验";
    public static volatile String MA_ITEM_ISLAND = "原子岛试验";
    public static volatile String MA_ITEM_ISLAND_D = "在原子岛发一张常驻卡片";
    public static volatile String MA_MSG_ISLAND = "原子岛(创建)：";
    public static volatile String MA_ISLAND_T = "Reticle 试验";
    public static volatile String MA_ISLAND_C = "岛上有我，说明本地方式可行";
    public static volatile String MA_ITEM_LIVE = "实况试验";
    public static volatile String MA_ITEM_LIVE_D = "ProgressStyle 实况通知";
    public static volatile String MA_MSG_LIVE = "实况：";
    public static volatile String MA_LIVE_T = "Reticle·正在处理";
    /** ★120：原子岛胶囊上的短文本（vivo 岛宽左右槽位各固定 208px，长文案会把岛撑到 776px）。 */
    public static volatile String ISLAND_CAP = "截图";
    /** ★144：下载任务的岛胶囊短词，别跟着 ISLAND_CAP 走到「截图」。 */
    public static volatile String ISLAND_CAP_DL = "下载";
    public static volatile String MA_LIVE_C = "实况通知试验（18 号）";
    public static volatile String MA_ITEM_TESTNOTI = "测试通知";
    public static volatile String MA_ITEM_TESTNOTI_D = "发一条普通通知";
    public static volatile String MA_MSG_NOTI = "通知：";
    public static volatile String MA_TESTNOTI_T = "Reticle 测试";
    public static volatile String MA_TESTNOTI_C = "看到此通知，说明通知功能已开启";
    public static volatile String MA_ITEM_ENDTEST = "结束全部试验";
    public static volatile String MA_ITEM_ENDTEST_D = "清掉上面的试验通知";
    public static volatile String MA_MSG_ENDTEST = "已清掉试验通知";

    public static volatile String MA_SEC_DIAG = "诊断";
    public static volatile String MA_DIAG_TOOLS = "MCP 工具（给客户端用）";
    public static volatile String MA_DIAG_LOADING = "读取中…";
    public static volatile String MA_DIAG_FAIL = "（读取失败）";
    public static volatile String MA_DIAG_COUNT_A = "共 ";
    public static volatile String MA_DIAG_COUNT_B = " 个工具";
    public static volatile String MA_DIAG_LOG = "最近日志";
    public static volatile String MA_LOG_NOFILE = "（还没有日志）";
    public static volatile String MA_LOG_EMPTY = "（日志为空）";
    public static volatile String MA_LOG_ERR = "（读日志失败）";

    // ═══════════ 底部导航（三页共用） ═══════════
    public static volatile String NAV_TAB1 = "功能";
    public static volatile String NAV_TAB2 = "配置";
    public static volatile String NAV_TAB3 = "高级";
    public static volatile String NAV_SELECTED = "，已选中";

    // ═══════════ 通知与通知栏 ═══════════
    public static volatile String NT_CH_STAT = "助手在线";
    public static volatile String NT_CH_STAT_D = "MCP 服务与工具调用状态（静默）";
    public static volatile String NT_CH_WD = "看门狗";
    public static volatile String NT_CH_WD_D = "无障碍看门狗运行状态（静默）";
    public static volatile String NT_CH_HOLD = "后台保活";
    public static volatile String NT_CH_HOLD_D = "两条常驻通知都关掉时，用来维持服务存活；不显示";
    public static volatile String NT_CH_TEST = "通知试验";
    public static volatile String NT_CH_TEST_D = "通知与原子岛能力试验（会提醒）";
    public static volatile String NT_CH_LIVE = "助手实况";
    public static volatile String NT_CH_LIVE_D = "实况型通知（试验）";
    public static volatile String NT_DEF_TITLE = "Reticle";
    public static volatile String NT_WD_TITLE = "看门狗";
    public static volatile String NT_WD_TEXT = "无障碍看门狗正常运行";
    public static volatile String NT_HOLD_TITLE = "Reticle";
    public static volatile String NT_HOLD_TEXT = "服务运行中";
    public static volatile String NT_ST_IDLE = "Reticle·待命中";
    public static volatile String NT_ST_WORK = "Reticle·正在";
    public static volatile String NT_ST_OUT = "Reticle·输出中";
    public static volatile String NT_ST_BUSY = "忙";
    public static volatile String NT_BODY_ONLINE = "MCP 服务在听 · 点这里打开";
    public static volatile String MA_A11Y_BACK_OK = "无障碍已自动恢复";
    public static volatile String MA_A11Y_BACK_FAIL = "没恢复。去设置手动打开无障碍。";
    public static volatile String NT_BODY_ONLINE_LAST = "助手在线 · 最近：";
    public static volatile String NT_BODY_LAST = "最近：";
    public static volatile String NT_BODY_WORKED = "已工作 ";

    // ═══════════ 87 号单 · 极简模式（气泡只说人话＋三种状态） ═══════════
    public static volatile String MS_MIN_DONE = "已返回";
    public static volatile String MS_MIN_FAIL = "失败";
    public static volatile String MS_MIN_TIMEOUT = "超时失败";

    // ═══════════ 86 号单 · 大通知的三种结果与守护那行 ═══════════
    public static volatile String NT_R_DONE = "完成";
    public static volatile String NT_R_FAIL = "没成";
    public static volatile String NT_R_TIMEOUT = "超时没成";
    public static volatile String NT_R_BUSY = "进行中";
    public static volatile String NT_GUARD_ON = "守护：在线";
    public static volatile String NT_GUARD_HIDE = "隐藏守护";
    public static volatile String NT_GUARD_SHOW = "显示守护";
    public static volatile String NT_A11Y_LOST = "无障碍掉线了 正在重连";
    public static volatile String NT_A11Y_LOST_SUB = "助手暂时看不见屏幕。接回后消失。";
    public static volatile String NT_BRIDGE_TITLE = "手机控制通道";
    public static volatile String NT_BRIDGE_TEXT = "通道闲置已关闭，重启服务即恢复。";
    // 12-03 · 下载通知（两条下载共用一套话术，编号各自独立）
    public static volatile String NT_BIG_TITLE = "Reticle · 最近几次";
    public static volatile String NT_NOTE_ROW = "　└ %s";
    public static volatile String NT_DL_T_FMT = "下载 · %s";
    public static volatile String NT_DL_DONE_FMT = "下载完成 · %s";
    public static volatile String NT_DL_FAIL_FMT = "下载没成 · %s";
    public static volatile String NT_DL_DONE_LINE_FMT = "%s · 保存到 %s";
    public static volatile String NT_DL_SAVE_FMT = "保存到 %s";
    public static volatile String NT_DL_PCT_FMT = "%d%%";
    public static volatile String NT_DL_SIZE_FMT = "%s / %s";
    public static volatile String NT_DL_SPEED_FMT = "%s/s";
    public static volatile String NT_DL_ETA_FMT = "剩 %s";
    public static volatile String NT_DL_WARN_STALL_FMT = "下载停滞 %d 秒 · %s";
    public static volatile String NT_DL_WARN_SLOW_FMT = "下载过慢 %d 秒 · %s";
    public static volatile String NT_DL_WARN_TAIL = "AI 在等你确认；任务号 ";
    public static volatile String NT_ENV_T = "构建环境 · 正在下载";
    public static volatile String NT_ENV_DONE_T = "构建环境装完了";
    public static volatile String NT_ENV_FAIL_T = "构建环境没装完";
    public static volatile String NT_ENV_ITEM_FMT = "当前件：%s";
    public static volatile String NT_ENV_PART_FMT = "有几件没成：%s";
    public static volatile String NT_JOIN = " · ";
    // 12-09 第十一轮：film 渲染通知（启动就发，一秒一次，带保存路径与预估）
    public static volatile String NT_FILM_T_START = "Reticle 渲染 · %s";
    public static volatile String NT_FILM_T_DONE = "Reticle 渲染完成 · %s";
    public static volatile String NT_FILM_T_FAIL = "Reticle 渲染失败 · %s";
    public static volatile String NT_FILM_T_STOP = "Reticle 渲染已停 · %s";
    public static volatile String NT_FILM_PREP = "准备页面 · 预计 %s";
    public static volatile String NT_FILM_PREP_UNK = "准备页面 · 预计时间未知";
    public static volatile String NT_FILM_FRAME = "%d/%d 帧（%d%%）· 预计还需 %s";
    public static volatile String NT_FILM_FRAME_UNK = "%d/%d 帧（%d%%）· 算不出剩余时间";
    public static volatile String NT_FILM_PREVIEW = "抽帧 %d/%d";
    public static volatile String NT_FILM_SAVE = "保存到 %s";
    public static volatile String NT_FILM_SAVE_PNG = "保存到 %s（逐张 PNG）";
    public static volatile String NT_FILM_DONE = "%s · %d KB\n用时 %s";
    public static volatile String NT_FILM_DONE_PNG = "%s · %d 张 PNG\n用时 %s";
    public static volatile String NT_FILM_FAIL = "原因：%s\n日志：%s";
    public static volatile String NT_FILM_STOP = "停在第 %s 秒，文件：%s";
    public static volatile String NT_T_SEC = "秒";
    public static volatile String NT_T_MIN = "分";
    public static volatile String NT_T_HOUR = "小时";

    // ═══════════ 看门狗那一句（配置页显示） ═══════════
    public static volatile String WD_LINE_OFF = "看门狗：已关闭。不碰系统设置。";
    public static volatile String WD_LINE_PREFIX = "当前状态：";
    public static volatile String WD_A11Y_ON = "无障碍已连接 ✓";
    public static volatile String WD_A11Y_OFF = "无障碍未开启";
    public static volatile String WD_A11Y_DISC = "无障碍在册但没接上";
    public static volatile String WD_DISC_HINT = "；点「修一次」，或关开一次无障碍";
    public static volatile String CF_A11Y_LINK_LEAD = "在册只是有资格，接上才能读屏和点。\n没接上就点「修一次」。";
    public static volatile String WD_FIXES_A = "；已自动恢复 ";
    public static volatile String WD_FIXES_B = " 次";
    public static volatile String WD_FIXES_C = "（最近 ";
    public static volatile String WD_FIXES_D = "）";
    public static volatile String WD_CHECKED = "；最近检查 ";
    public static volatile String WD_FAIL = "；上次恢复失败，请手动打开无障碍";

    // ═══════════ 系统设置里露出的字都放在 res/values/strings.xml（app_name／a11y_desc／a11y_summary／fgs_watchdog_desc） ═══════════

    // ═══════════ 给助手的工具说明（高级页「诊断 → MCP 工具」里也逐条显示） ═══════════
    public static volatile String TL_SHELL = "以 shell 身份跑一条命令，回输出与退出码。pm install 这类装包命令会被拦，要装东西用 install 工具。Android 用的是 toybox 不是 GNU：多模式 grep 要加 -E。";
    public static volatile String TL_SHELL_CMD = "要跑的命令，例如 id、ls /sdcard";
    public static volatile String TL_SHELL_TIMEOUT = "超时毫秒数，默认 30000；命令里有 sleep 时上限 125000，其余上限 60000；长活儿用 nohup 放后台跑";
    /** render 工具（45 号单 · 出图/出文档）：一句话说清「给内容，得成品」。 */
    public static volatile String TL_RENDER = "把 markdown 或 html 渲成 PNG 或 PDF，带中文主题；md 与 html 只能给一个。PNG 走虚拟屏后台出图，只在起窗口时闪一下；PDF 与 html 离屏不出窗。";
    public static volatile String TL_RENDER_STYLE = "PDF 逐项排版覆盖，键名见 help";
    public static volatile String TD_RENDER_STYLE = "style 的键名与取值范围见 style 参数本身，冲突以 schema 为准。只对 format=pdf 生效，传空对象与不传一个样；颜色写 #RRGGBB 或 #AARRGGBB，布尔认 true／false 与 1／0；font 只认静态 ttf；纸张固定 A4，改纸张用 width。";

    // ── 粗体与字体页，1.1.49 ──
    public static volatile String RP_BOLD_FAKE = "假（系统合成加粗）";
    public static volatile String RP_BOLD_REAL_FMT = "真（%s）";
    public static volatile String RP_BOLD_AUTO_ON = "装了用户粗体，自动用真";
    public static volatile String RP_BOLD_SOFT_FMT = "真（%s，不是静态 TrueType，字形仍会退成路径）";
    public static volatile String RP_BOLD_MISS_FMT = "假（粗体路径读不到 %s）";
    public static volatile String RP_BOLD_NONE = "假（没找到粗体字体）";
    public static volatile String RP_BOLD_BAD_FMT = "假（粗体读不进来 %s）";

    public static volatile String CF_SEC_FONT = "PDF 字体";
    public static volatile String CF_FOLD_SUB_FONT = "三套预置与自定义字体，可切换默认";
    public static volatile String CF_FONT_LEAD = "系统字体在 PDF 中以路径绘制，文字不可检索。安装静态 TrueType 字体后，文字以字形表嵌入，可检索、可复制。助手未指定字体时，使用当前默认的一套。";
    public static volatile String CF_FONT_TAG_REG = "常规体";
    public static volatile String CF_FONT_TAG_BOLD = "粗体";
    public static volatile String CF_FONT_NONE = "未设置，用系统字体";
    public static volatile String CF_FONT_KIND_OK = "静态 TrueType";
    public static volatile String CF_FONT_KIND_BAD = "格式不对，PDF 里会退成路径";
    public static volatile String CF_FONT_LINE_FMT = "%s：%s（%s，%s）";
    public static volatile String CF_FONT_LINE_NONE_FMT = "%s：%s";
    public static volatile String CF_FONT_BTN_IMP_REG = "导入常规体";
    public static volatile String CF_FONT_HINT_IMP_REG = "从手机里选一个 .ttf，装成 PDF 的常规体";
    public static volatile String CF_FONT_BTN_IMP_BOLD = "导入粗体";
    public static volatile String CF_FONT_HINT_IMP_BOLD = "从手机里选一个 .ttf，装成 PDF 的粗体";
    public static volatile String CF_FONT_BTN_DL_REG = "下载常规体";
    public static volatile String CF_FONT_HINT_DL_REG = "霞鹜文楷轻便版 13.3 MB，开源可商用，带 sha256 校验";
    public static volatile String CF_FONT_BTN_DL_BOLD = "下载粗体";
    public static volatile String CF_FONT_HINT_DL_BOLD = "同款中等字重 13.2 MB，与常规体同族，配一对最好看";
    public static volatile String CF_FONT_BTN_DEL = "清除已装字体";
    public static volatile String CF_FONT_HINT_DEL = "删掉常规体与粗体，回到系统字体";
    public static volatile String CF_FONT_OK_FMT = "已装好%s：%s（%s）";
    public static volatile String CF_FONT_FAIL_READ = "读不到这个文件";
    public static volatile String CF_FONT_FAIL_SMALL = "文件太小，不像中文字体";
    public static volatile String CF_FONT_FAIL_TTF = "只收静态 TrueType（.ttf），OTF 与 TTC 在 PDF 里会退成路径";
    public static volatile String CF_FONT_FAIL_BIG = "超过 80 MB，不像是字体";
    public static volatile String CF_FONT_FAIL_MOVE = "存不进字体目录，检查所有文件访问权限";
    public static volatile String CF_FONT_FAIL_PICK = "打不开系统的选文件界面";
    public static volatile String CF_FONT_CANCELLED = "没选文件";
    public static volatile String CF_FONT_CLEARED = "已清除，PDF 回到系统字体";
    public static volatile String CF_FONT_CLEAR_NONE = "本来就没装字体";
    public static volatile String CF_FONT_DL_FAIL_FMT = "下载没起来：%s";
    public static volatile String CF_FONT_DL_REG_START = "开始下载常规体，进度看通知，下完回到本页看状态";
    public static volatile String CF_FONT_DL_BOLD_START = "开始下载粗体，进度看通知，下完回到本页看状态";
    public static volatile String TL_RENDER_MD = "Markdown 源码，支持标题、列表、表格、代码、引用、图片";
    public static volatile String TL_RENDER_HTML = "完整 HTML 页面，要精细排版时用；与 md 只能给一个";
    public static volatile String TL_RENDER_FORMAT = "png ／ html ／ pdf；pdf 是 A4，文字可选中";
    public static volatile String TL_RENDER_WIDTH = "输出宽度，单位 px，120 到 2000；默认 794";
    public static volatile String TL_RENDER_SCALE = "缩放倍数，1 到 4";
    public static volatile String TL_RENDER_CROP = "PNG 裁切：none ／ auto ／ x,y,w,h";
    public static volatile String TL_RENDER_OUT = "输出文件名，不带扩展名，落在运行目录的 render 子目录；只收文件名，不收路径；不给就按时间自动起名；要给用户留成品，用 file 的 save";
    public static volatile String TL_RENDER_THEME = "版式：default ／ poster ／ invoice";
    public static volatile String TL_FILM = "把一页网页逐帧录成 mp4；页面源码先写成文件，src 指路径；preview=1 只出抽帧 PNG，几秒看效果；id 查单、recent 列单、stop=1 停单；预计超 90 秒立刻回单号，不到 90 秒的最多同步等 50 秒，没出完也回单号。";
    public static volatile String TL_FILM_SRC = "页面源码文件：先把整页写成 .html（例如 shell 里 cat > 运行目录/src/a.html <<'EOT'），再给这里路径。给绝对路径；只给文件名或相对路径时读运行目录下的 src/。单边 ≤3840、宽高偶数、fps ≤60、时长 ≤120 秒。页面必须声明 window.DEMO = {width,height,fps,duration}、实现 renderAt(t)、资源加载完（fonts 与图片 decode）置 window.__ready = true；禁 rAF 与 Date.now。文件上限 4 MB；估时超四小时直接拒，要硬投给 force=1";
    public static volatile String TL_FILM_OUT = "输出文件名，不带扩展名，落在运行目录的 film 子目录；只收文件名，不收路径；不给就按时间自动起名；preview=1 时只决定 PNG 落在同一目录，不写 mp4；要给用户留成品，用 file 的 save";
    public static volatile String TL_FILM_AUDIO = "是否合成音轨，1 有 0 无";
    public static volatile String TL_FILM_STILLS = "抽帧时间点，秒，逗号分隔，最多 15 个，例如 0,1.5,3；自查给 2 到 3 张就够，每张几百 KB 会占上下文";
    public static volatile String TL_FILM_CANVAS = "页面用 canvas 2D 画图时给 1（软件层，否则逐帧内容不更新）；纯 DOM 与 SVG 不用开";
    public static volatile String TL_FILM_MOTION = "运动模糊：0 关（默认）；2 到 4 是每帧子帧数，越大越糊，耗时成倍";
    public static volatile String TL_FILM_PREVIEW = "1＝只抽帧出 PNG，不建编码器不写 mp4，几秒出图，用来核对自己写的页面渲成什么样；要配 stills，最多 15 个时间点";
    public static volatile String TL_FILM_RANGE = "只渲这一段，写法 开始,结束 两个秒数，例如 60,62；出的是独立小片，PTS 从 0 起，音轨也按这一段裁";
    public static volatile String TL_FILM_ID = "单号，就是 out 的基名（不带 .mp4）；给了只查这一单，不出片";
    public static volatile String TL_FILM_RECENT = "列最近 N 单的状态与片长，N 最多 20；给了只列单，不出片";
    public static volatile String TL_FILM_STOP = "1＝停掉正在出片的单：照常收尾，文件可播，只留已渲那一段；编码器还有缓冲，会多渲十几帧才真停";
    public static volatile String TL_FILM_KEEP = "配 stop 用：0 保留已渲部分（默认），1 连成品文件一起删";
    public static volatile String TL_FILM_FORCE = "1＝跳过估时门硬投；只在你知道要等很久、愿意插电别熄屏时用，preview 不受影响";
    public static volatile String RP_RENDER_NOSTART = "渲染窗口没起来：自起被系统拦，shell 也没起成。把 Reticle 拉到前台（窗口不在就在功能页点预热胶囊），再调 render；只要文档不要图就改用 format=pdf，它离屏渲染不需要窗口。";
    public static volatile String RP_RENDER_NOHOT = "渲染窗口被系统回收了，这一单没法跑。恢复：把 Reticle 拉到前台，点功能页的「渲染窗口不在，点这里预热」胶囊；或在高级页打开「进入应用时自动预热」，再进一次 App。然后重调 render。";
    public static volatile String RP_RENDER_WARM = "渲染实例正在预热，等一秒再调 render。";
    public static volatile String RP_FILM_NOHOT = "出片窗口被系统回收了，这一单没法跑。恢复：把 Reticle 拉到前台，点功能页的「渲染窗口不在，点这里预热」胶囊；或在高级页打开「进入应用时自动预热」，再进一次 App。然后重调 film。";
    public static volatile String RP_RENDER_BUSY = "上一单还在渲染，等它跑完再调。";
    public static volatile String RP_FILM_BUSY = "上一单还在出片，等它跑完再调。";
    public static volatile String RP_FILM_BUSY_JOB = "上一单还在出片：%s。用 film(id=\"%s\") 查进度，或 stop=1 停掉它。";

    // 12-08 第三轮：契约失败分话。每种都说实际值与上限，模型才能自己改页面重试
    public static volatile String RP_FILM_C_READY = "页面 10 秒内没置 window.__ready = true。资源加载完（document.fonts.ready 与图片 decode）再置它。";
    public static volatile String RP_FILM_C_DEMO = "DEMO 不完整：width=%s height=%s fps=%s duration=%s，四个都要正数。";
    public static volatile String RP_FILM_C_SIZE = "页面尺寸 %d×%d 超出上限：单边 ≤3840，宽高都必须是偶数。";
    public static volatile String RP_FILM_C_FPS = "帧率 %d 超出上限 60。";
    public static volatile String RP_FILM_C_DUR = "片长 %.1f 秒超出上限 120 秒。";
    public static volatile String RP_FILM_C_ODD = "页面尺寸 %d×%d 有奇数边：编码器要求宽高都是偶数。";
    public static volatile String RP_FILM_C_RENDERAT = "页面没有 renderAt(t)。契约三样：window.DEMO、window.__ready、renderAt(t)。";
    public static volatile String RP_FILM_C_CODEC = "编码器没有可用档：%d×%d @%d fps 试了 %d 档全挂。";
    public static volatile String RP_FILM_C_ASPECT = "页面尺寸 %d×%d 的短边只有 %d 像素，编码器认不了。高度要到 128 以上，宽度也没有更小的档，把短边提到 128 再试。";
    public static volatile String RP_FILM_C_FAIL = "出片失败，日志见 %s";
    public static volatile String RP_FILM_TAIL = "%s（末 %d 行）";
    public static volatile String RP_FILM_NO_SRC = "没给 src：先把整页写成 .html 文件，再用 src 给路径；只给文件名就读运行目录下的 src/。";
    public static volatile String RP_FILM_HTML_GONE = "html 参数已废：页面源码改成写文件，src 给路径（只给文件名就读运行目录下的 src/）。";
    public static volatile String RP_FILM_SRC_BAD = "读不到源码：%s（%s）。把整页写成一个 .html 再调，或换 src 路径。";
    public static volatile String RP_FILM_SRC_READ = "源码：%s（%s，改于 %s）";
    public static volatile String RP_FILM_SRC_GONE = "这单的源码文件已经不在了";
    public static volatile String RP_FILM_SRC_STALE = "源码在出片后改过（现在 %s，%s）——这单的成品是旧版，要新版就重出一遍";
    public static volatile String RP_FILM_RECENT_SUM = "合计：%s";
    public static volatile String RP_FILM_CLEANED = "单号 %s 的运行记录已清（中间件删掉了），成品与索引还在";
    public static volatile String RP_OUT_NO_PATH = "out 只收文件名，不收路径（收到的是 %s）。成品落在 %s；要搬到别处用 shell，要给用户留成品用 file 的 save。";
    public static volatile String RP_FILM_STILL_SAME = "注意：这 %d 张抽帧一模一样，逐帧内容没变。两处最常见：页面用 canvas 2D 画却没给 canvas=1；或 renderAt(t) 没按 t 改画面（用了 rAF、Date.now()、未播种随机）。";
    public static volatile String RP_FILM_OVERWRITE = "同名文件已存在，已覆盖：%s";
    public static volatile String RP_FILM_TIMEOUT_ID = "。这一单是 %s，用 film(id=\"%s\") 查进度，别重投。";
    public static volatile String RP_FILM_SOFT = "这一单还在渲，已等 %d 秒，先给单号：%s\n已渲 %d/%d 帧，第 %s / %s 秒\n用 film(id=\"%s\") 查进度；别重投，会撞「上一单还在出片」。";
    public static volatile String RP_FILM_NO_DEMO = "页面契约不完整：没有 window.DEMO = {width,height,fps,duration}。";
    public static volatile String RP_FILM_NO_RENDERAT = "页面契约不完整：没有 renderAt(t)。";
    public static volatile String RP_FILM_ENC = "编码：%s %d×%d @%d fps（第 %d/%d 档）";
    public static volatile String RP_FILM_ENC_SCALED = "编码：%s %d×%d（页面 %d×%d，退到第 %d/%d 档）";
    public static volatile String RP_FILM_STILL_SKIP = "抽帧跳过：%s 秒超出片长 %.1f 秒";
    public static volatile String RP_FILM_STILL_PATH = "抽帧：%d 张（回图带前 %d 张）";

    // 12-08 第六轮：preview 只抽帧不编码；stills 上限 3 → 15，超了直接拒并点名
    public static volatile String RP_FILM_STILL_MAX = "stills 给了 %d 个时间点，上限 %d 个；挑关键几秒，自查 2 到 3 张就够。";
    public static volatile String RP_FILM_PREVIEW_NO_STILLS = "preview=1 要看帧，得给 stills，例如 0,1.5,3，最多 15 个时间点。";
    public static volatile String RP_FILM_PREVIEW_HEAD = "预览 %d 张，只抽帧，不写视频";
    public static volatile String RP_FILM_PREVIEW_LINE = "%s 秒 → %s";
    public static volatile String RP_FILM_PREVIEW_SKIP = "预览跳过：%s 秒超出片长 %.1f 秒";
    public static volatile String RP_FILM_PREVIEW_MS = "耗时：%d ms";
    public static volatile String RP_FILM_PREVIEW_NONE = "预览一张都没出来，日志见 %s";

    // 12-08 第七轮：range 只渲一段（音轨按段裁，用户选的 A 案）；出片返回整段搬进 Words，音轨按实际报
    public static volatile String RP_FILM_RANGE_BAD = "range 要写成 开始,结束 两个秒数，例如 60,62；收到的是 %s";
    public static volatile String RP_FILM_RANGE_OOB = "range %s 超出片长 %.1f 秒：开始要 ≥0、结束要大于开始、且不超过片长。";
    public static volatile String RP_FILM_RANGE_LINE = "范围：%s → %s 秒（独立小片，PTS 从 0 起）";
    public static volatile String RP_FILM_ACCEPT = "已开工：%s\n预计 %s（%d×%d / %d fps / %s 秒，motion %d）\n在后台跑，用 film(id=\"%s\") 查进度，stop=1 停掉它";
    public static volatile String RP_FILM_ACCEPT_TIP = "息屏后多数设备会降频 CPU 导致渲染耗时大幅增加，尽量不要息屏。";
    public static volatile String RP_FILM_TOO_LONG = "这单预计 %s，超过上限 4 小时。把时长降到 %s 秒以内，或换更小的尺寸；确实要投就给 force=1。";
    public static volatile String RP_FILM_DONE = "已出片";
    public static volatile String RP_FILM_PATH = "路径：%s";
    public static volatile String RP_FILM_DUR = "时长：%d ms，%d 帧";
    public static volatile String RP_FILM_SIZE = "大小：%d KB";
    public static volatile String RP_FILM_AUDIO_ON = "音轨：有";
    public static volatile String RP_FILM_AUDIO_OFF = "音轨：无";
    public static volatile String RP_FILM_AUDIO_NONE = "音轨：无（页面没给 window.PCM，已跳过）";
    public static volatile String RP_FILM_MS = "耗时：%d ms";

    // 12-08 第八轮：停单与查单
    public static volatile String RP_FILM_STOP_TAKEN = "已受理停机：正在收尾（编码器还有缓冲，会多渲十几帧）。这单跑完会回实际停在第几秒。文件保留：%s";
    public static volatile String RP_FILM_STOP_KEEP = "已受理停机：编码器还有缓冲，会多渲十几帧；成品文件收尾后删掉（%s）";
    public static volatile String RP_FILM_STOP_IDLE = "现在没有在出片的单，没有可停的。";
    public static volatile String RP_FILM_STOP_OTHER = "正在出片的是 %s，不是 %s。要停它就别带 id。";
    public static volatile String RP_FILM_STOPPED_HEAD = "已停在第 %s 秒（第 %d 帧 / 共 %d 帧）";
    public static volatile String RP_FILM_STOPPED_PATH = "路径：%s";
    public static volatile String RP_FILM_STOPPED_SIZE = "大小：%d KB（只含已渲那一段）";
    public static volatile String RP_FILM_STOPPED_DEL = "按 keep=1 删掉了成品：%s";
    public static volatile String RP_FILM_STOPPED_MS = "耗时：%d ms";
    public static volatile String RP_FILM_JOB_RUN = "单号 %s，正在出片";
    public static volatile String RP_FILM_JOB_RUN_LINE = "进度：%d / %d 帧（%d%%），第 %s 秒 / 共 %s 秒";
    public static volatile String RP_FILM_JOB_ETA = "已用：%d 秒，预计还要 %d 秒";
    public static volatile String RP_FILM_JOB_ETA_NONE = "已用：%d 秒（帧还没开始喂，估不出剩余）";
    public static volatile String RP_FILM_JOB_DONE = "单号 %s，已完成";
    public static volatile String RP_FILM_JOB_FAIL = "单号 %s，失败";
    public static volatile String RP_FILM_JOB_FAIL_WHY = "原因：%s";
    public static volatile String RP_FILM_JOB_LOG = "日志：%s";
    public static volatile String RP_FILM_JOB_STOP = "单号 %s，已停在第 %s 秒（第 %d 帧 / 共 %d 帧）";
    public static volatile String RP_FILM_JOB_STOP_GONE = "成品已按 keep=1 删掉";
    public static volatile String RP_FILM_JOB_DEAD = "单号 %s，没有在跑（进程退出或被杀），断点停在第 %s 秒 / 共 %s 秒";
    public static volatile String RP_FILM_JOB_DEAD_WHY = "文件不可播：MediaMuxer 只在正常收尾时写 moov；不做续渲，这一单得重出";
    public static volatile String RP_FILM_JOB_DUR = "时长：%d ms，%d 帧";
    public static volatile String RP_FILM_JOB_SIZE = "大小：%d KB";
    public static volatile String RP_FILM_JOB_STILL = "抽帧：%d 张";
    public static volatile String RP_FILM_JOB_PREVIEW = "这一单是 preview，只出了 PNG，没有 mp4";
    public static volatile String RP_FILM_JOB_STILL_LINE = "  %s 秒 → %s";
    public static volatile String RP_FILM_NOJOB = "没有这单：%s";
    public static volatile String RP_FILM_NOJOB_EMPTY = "。索引里还一单都没有。";
    public static volatile String RP_FILM_NOJOB_LIST = "。最近这几单：";
    public static volatile String RP_FILM_RECENT_HEAD = "最近 %d 单";
    public static volatile String RP_FILM_RECENT_EMPTY = "索引里还一单都没有。出过一单之后 recent 才有东西。";
    public static volatile String RP_FILM_RECENT_RUN = "%s  出片中 %d%%  %s";
    public static volatile String RP_FILM_RECENT_DONE = "%s  完成 %s 秒  %s";
    public static volatile String RP_FILM_RECENT_FAIL = "%s  失败  %s";
    public static volatile String RP_FILM_RECENT_STOP = "%s  停在第 %s 秒  %s";
    public static volatile String RP_FILM_RECENT_DEAD = "%s  中断在第 %s 秒，不可播  %s";
    public static volatile String RP_FILM_RECENT_NOSTATE = "%s  没有状态文件  %s";
    public static volatile String RP_FILM_RECENT_CLEANED = "%s  记录已清，成品还在  %s";
    public static volatile String RP_FILM_RECENT_PREVIEW = "%s  预览 %d 张  %s";
    public static volatile String TL_SHOT = "截当前屏幕，系统级，游戏画面也不黑屏，别和 ocr 同时调，一条一条来";
    public static volatile String TL_ACT = "执行一个手势：点按、长按、滑动或系统按键。坐标一律 0~1 比例。";
    public static volatile String TL_ACT_ACTION = "tap ／ longpress ／ swipe ／ key";
    public static volatile String TL_ACT_MS = "按住或滑动毫秒，tap 默认 60，longpress 默认 800，swipe 默认 300";
    public static volatile String TL_TAP_X = "0 到 1 比例";
    public static volatile String TL_TAP_Y = "0 到 1 比例";
    public static volatile String TL_SWIPE_X1 = "0 到 1 比例";
    public static volatile String TL_SWIPE_Y1 = "0 到 1 比例";
    public static volatile String TL_SWIPE_X2 = "0 到 1 比例";
    public static volatile String TL_SWIPE_Y2 = "0 到 1 比例";
    public static volatile String TL_KEY_VALUE = "back 或 home 或 recents";
    public static volatile String TL_UI = "读当前界面控件，文字，描述，边界，可点";
    public static volatile String TL_UI_MAX = "最多几个，默认 120";
    public static volatile String TL_OCR = "离线中文认字，整屏或指定区域";
    public static volatile String TL_OCR_REGION = "区域，0~1 的 x y w h；不填就是整屏";
    public static volatile String TL_OCR_SRC = "图片路径；不填就现截一张";
    public static volatile String TL_INPUT = "往当前焦点所在的输入框里打字，支持中文";
    public static volatile String TL_INPUT_TEXT = "要输入的文本";
    public static volatile String TL_NOTIFY = "发、更新或撤通知；带 report 时只把那一句写进常驻通知，不另发一条";
    public static volatile String TL_NOTIFY_TITLE = "通知标题";
    public static volatile String TL_NOTIFY_CONTENT = "通知正文";
    public static volatile String TL_NOTIFY_ID = "通知编号，同编号即更新同一条";
    public static volatile String TL_NOTIFY_ONGOING = "1＝不能划掉";
    public static volatile String TL_NOTIFY_CLEAR = "1＝撤掉这条通知";
    public static volatile String TL_NOTIFY_ISLAND = "实况通知的场景名";
    public static volatile String TL_NOTIFY_OP = "实况通知操作，0 建、1 改、2 结束";
    public static volatile String TL_NOTIFY_PROMOTED = "1＝用实况通知样式";
    public static volatile String TL_NOTIFY_PROGRESS = "进度 0~100";
    public static volatile String TL_NOTIFY_REPORT = "把这一句写进常驻通知";
    public static volatile String TL_BUILD = "用内置工具链把一个含 AndroidManifest.xml、res 与 src 的目录构建成 App。不认 build.gradle，Gradle 工程请用 gradle。";
    public static volatile String TL_BUILD_ACTION = "check ／ new ／ start ／ status ／ env ／ help";
    public static volatile String TL_BUILD_NAME = "应用名，action=new 用，默认 我的应用";
    public static volatile String TL_BUILD_PKG = "包名，action=new 用，如 com.example.myapp";
    public static volatile String TL_BUILD_DIR = "含 AndroidManifest.xml 的构建目录";
    public static volatile String TL_BUILD_REL = "1 为出 release 版";
    public static volatile String TL_GRADLE = "确保设备上的构建机器就位：就位给位置与手册，缺件给清单；download=1 开始下载。\ndoc=1 取完整手册（装没装都有），撞墙先看它。";
    public static volatile String TL_GRADLE_ACTION = "check 查环境 ／ adopt 体检陌生工程 ／ new 摊新工程 ／ import 导入源码 ／ rename 改工程身份 ／ start 出包 ／ probe 查缺料 ／ fetch 补料 ／ status 看状态";
    public static volatile String TL_GRADLE_NAME = "应用名，action=new 用，默认 我的应用";
    public static volatile String TL_GRADLE_PKG = "包名，action=new 用，如 com.example.myapp";
    public static volatile String TL_GRADLE_DIR = "料仓目录，默认本包运行目录下的 chain";
    public static volatile String TL_GRADLE_TASK = "Gradle 任务名；默认 assembleDebug，release=1 时默认 assembleRelease";
    public static volatile String TL_GRADLE_REL = "1 为出 release 版（默认任务随之改成 assembleRelease）";
    public static volatile String TL_GRADLE_GUH = "Gradle 缓存目录";
    public static volatile String TL_GRADLE_OUT = "导入后的输出目录，默认在输入目录后加 -gradle";
    public static volatile String TL_GRADLE_AGP = "档位，1＝AGP 9.5.1 ＋ compileSdk 37，2＝AGP 8.13.2 ＋ 36";
    public static volatile String TL_GRADLE_SOURCE = "依赖仓来源，auto ／ aliyun ／ official；只对本次调用生效";
    public static volatile String TL_INSTALL_APK = "APK 路径；不填就取最近一次构建出的那个";

    public static volatile String TL_INSTALL = "装 APK。可能拉起系统安装页并要人确认；装完用 lastUpdateTime 核对。";
    public static volatile String TL_INSTALL_DIR = "工程目录，从里面找 APK";
    public static volatile String TL_BUZZ = "仅震动一次。";
    public static volatile String TL_BUZZ_MS = "震动时长（毫秒）";
    public static volatile String CF_LOG_SEC = " 秒前";
    public static volatile String CF_LOG_MIN = " 分钟前";
    public static volatile String CF_LOG_HOUR = " 小时前";
    public static volatile String NT_ISLAND_STATUS = "胶囊";

    // ═══════════ 助手回话 · 工具结果（RP_ = reply；界面上看不到，是给助手看的那几句话） ═══════════

    // buzz
    public static volatile String RP_BUZZ_FMT = "已震动 %dms（纯震动：不发声／不弹通知／不亮屏；静音穿透＝%s）";
    public static volatile String RP_BUZZ_ON = "开";
    public static volatile String RP_BUZZ_OFF = "关";
    public static volatile String RP_BUZZ_NO_VIB = "震动失败：本机没有震动器";
    public static volatile String RP_BUZZ_ERR = "震动异常：";
    public static volatile String TL_BUZZ_DRY = "1＝只验通路，不震动";
    public static volatile String RP_BUZZ_DRY = "自检 dry：通路 ok，未震动（%dms）——只有助手显式 buzz 才会真震";

    // 通知 / 原子岛 / 实况 / 汇报（★媒体路线已于 72 号单整体移除）
    public static volatile String RP_REPORT = "已汇报（写进眼线那条通知的正文）：";
    public static volatile String RP_NT_CLEARED = "已清除通知 #";
    public static volatile String RP_NT_CLEAR_ERR = "清除失败：";
    public static volatile String RP_ISLAND_OK = "已发实况通知 #";
    public static volatile String RP_ISLAND_OP = " op=";
    public static volatile String RP_ISLAND_SCENE = " scene=";
    public static volatile String RP_ISLAND_ERR = "实况通知发送失败：";
    public static volatile String RP_MEDIA_GONE = "媒体路线已移除（不再占用系统媒体通道）；这条通知改走普通样式（不要填 media 或 playing），助手汇报照旧看得见。";
    public static volatile String RP_PROMO_OK = "已发实况通知 #";
    public static volatile String RP_PROMO_ERR = "实况通知失败：";
    public static volatile String RP_SEND_OK = "已发通知 #";
    public static volatile String RP_SEND_ERR = "发送失败：";

    // 手势 / 输入 / 截图
    public static volatile String RP_TAP_FMT = "已点按（本机执行 %dms）";
    public static volatile String RP_SWIPE_FMT = "已滑动（本机执行 %dms）";
    public static volatile String RP_LONGPRESS_FMT = "已长按（本机执行 %dms）";
    public static volatile String RP_KEY_OK = "已按键";
    public static volatile String RP_KEY_BAD = "key 只能是 back/home/recents";
    public static volatile String RP_INPUT_FMT = "已写入 %d 字。\n目标：前台应用的输入框。\n读回：%s\n方式：%s";
    public static volatile String RP_OP_ERR = "操作失败：";
    public static volatile String RP_SHOT_FMT = "已截图。\n截图时小形象临时摘掉。\n文件 %s（%dx%d，%dms）";
    public static volatile String RP_SHOT_ERR = "截图失败：";
    public static volatile String RP_TAP_TAIL_CHANGED = "，页面已变化（+%dms）";
    public static volatile String RP_TAP_TAIL_NOCHANGE = "，但页面没变。";
    public static volatile String RP_OCR_HUMAN_FMT = "已识出 %d 行。\n大字认不出就明说。\n";

    // Shizuku / shell
    public static volatile String RP_SHX_BINDER_ERR = "错误：Shizuku binder 不可用（确认 Shizuku 在运行）";
    public static volatile String RP_SHX_ABSENT = "Shizuku 不在（binder 不可用）";
    public static volatile String RP_SHX_SKIP_COLON = "跳过：本 ROM 的 content insert 写不进含冒号的值（多服务列表必然含冒号）";
    public static volatile String RP_SHX_LOCAL_OK = "已调用（无异常）";
    public static volatile String RP_EXEC_ERR = "执行失败：";
    public static volatile String RP_EXEC_EXC = "执行异常：";
    public static volatile String RP_BINDER_MISS = "binder 未到：已请求重新获取，请稍后重试（若仍不行，重开无障碍开关或重启应用）";
    public static volatile String RP_NO_AUTH = "未授权";
    public static volatile String RP_NO_AUTH_REQ = "未授权->已请求：请在弹窗点『允许』后重试（若未弹窗，到 Shizuku 应用里恢复）";
    public static volatile String RP_AUTH_OK = "shizuku 已授权";
    public static volatile String RP_CLIP_TAIL1 = "\n...(截断 ";
    public static volatile String RP_CLIP_TAIL2 = " 字符)";

    // 无障碍
    public static volatile String RP_A11Y_NOCONN = "无障碍服务未连接（Reticle 进程在、但系统没把无障碍接上）：先等十几秒，通常会自动接回；仍不行请打开 Reticle，在「配置 → 无障碍」点「修一次」，或到系统设置里把 Reticle 的无障碍开关关一次再开。";
    public static volatile String RP_ST_CONN = "｜连接：";
    public static volatile String RP_ST_CONN_OK = "已接上";
    public static volatile String RP_ST_CONN_DISC = "在册但没接上 ⚠（等它自己接，或提醒用户点「修一次」）";
    public static volatile String RP_ST_CONN_NOT = "不在册";
    public static volatile String RP_ST_CONN_UNK = "读不到";
    public static volatile String A11Y_REP_ALREADY = "已是连接态，不用修。";
    public static volatile String A11Y_REP_BUSY = "正在修，稍等。";
    public static volatile String A11Y_REP_TOOSOON = "刚断开没多久，先让它自己接（十几秒）；要立刻修就点按钮。";
    public static volatile String A11Y_REP_NOREAD = "读不到系统设置，修不了（可能缺 WRITE_SECURE_SETTINGS 权限）。";
    public static volatile String A11Y_REP_OK = "已接回 ✓（把 Reticle 那条从名单里删掉再写回，系统重新绑上了）";
    public static volatile String A11Y_REP_WROTE_NO_CONN = "名单已写回（在册 ✓），但系统还没接上——请到系统设置里把 Reticle 的无障碍开关关一次再开，或重启手机。";
    public static volatile String A11Y_REP_WRITEFAIL = "系统名单没写进去（被拦下了）——请到系统设置里把 Reticle 的无障碍开关关一次再开，或重启手机。";
    public static volatile String A11Y_REP_NOSTRIP = "删名那一步没落地（系统把名单又写回来了）——这条对本机无效；请手动关开一次无障碍开关，或重启手机。";
    public static volatile String A11Y_REP_NOGO = "删名→写回都做了，系统还是没接上——请到系统设置里把 Reticle 的无障碍开关关一次再开，或重启手机。";
    public static volatile String A11Y_REP_ERR = "修复出错：";
    public static volatile String RP_UI_EMPTY = "读不到界面：无障碍未连接，或当前是游戏/自绘画面（没有可读控件树）；可改用 shot 截图或 ocr 认字。";
    public static volatile String RP_INPUT_NOFOCUS = "没有找到输入框：请先点一下要输入的地方（让它获得焦点）";
    public static volatile String RP_INPUT_FAIL = "输入失败：该应用可能不吃无障碍输入（退路可用 MCP shell 的命令行输入）";

    // build（路径留在代码里，这里只放话）
    public static volatile String RP_BUILD_START = "已开始构建（约1~3分钟），用 action=status 看进度";
    public static volatile String RP_BUILD_INSTALL = "已开始安装（约半分钟），完成后 ping 验证版本";
    public static volatile String RP_BUILD_HELP = "build：check=环境自检 / start=开始构建 / status=看进度 / env=准备 android.jar / new=摊最小 Java 工程；Gradle 工程用 gradle 工具";
    public static volatile String RP_BUILD_NEED_GRADLE = "！这是个 Gradle 工程（有 settings.gradle）：%s\n它归 gradle 工具，不归 build；build 只走手工链，不认 build.gradle、不解析 dependencies。\n改法：工具名写 gradle，action 与参数照旧（check／probe／fetch／start／status）。";
    public static volatile String RP_GRADLE_NEED_MANUAL = "！这个目录没有 settings.gradle：%s\n它不是 Gradle 工程，本工具不认。\n手工链的活用 build（action 与参数照旧）；要造 Gradle 工程先 gradle action=new。";
    public static volatile String RP_GRADLE_HELP = "\ngradle：check=体检（走哪档、缺什么、下一步）/ new=摊 Gradle 工程 / import=散源码导成能编的工程 / start=起构建（默认不下载）/ probe=离线查缺哪些依赖 / fetch=开闸下依赖（先算账，上限 1 GB）/ status=看进度与结果；环境与补法见 chain。装包用 install";
    public static volatile String RP_GRADLE_STATUS_IDLE = "Gradle 这边没有在跑的构建，也没有上一次的结果。\n下一步：gradle action=check 看档位与环境；缓存不齐就先 probe 再 fetch，齐了直接 start（默认不下载）。";
    // ═══ 导入（2026-11-18，正事第 4 件）：散源码 → 能编的 Gradle 工程 ═══
    public static volatile String IM_NO_DIR = "！没有这个目录：%s";
    public static volatile String GN_NEXT = "下一步：gradle action=start dir=%s\n首次出包要补一次 AGP 自带的 Kotlin 伴生件：缓存没有时 start 会停在依赖解析并列出坐标，那不是坏工程；要下就先 probe 复核，再 fetch 开闸。\n";
    public static volatile String IM_ALREADY = "！这已经是 Gradle 工程：%s\n要体检用 action=adopt，要编用 action=start，不用 Import。";
    public static volatile String IM_NO_SRC = "！这个目录里没找到 .java 或 .kt 源码：%s";
    public static volatile String IM_TOO_MANY = "！源码 %d 个，超过上限 %d 个，先缩小目录再导";
    public static volatile String IM_BAD_PKG = "！包名不合规：%s\n要形如 com.example.app，字母开头，至少两段。";
    public static volatile String IM_T2_KT = "！二档（AGP 8.13.2）不带 Kotlin：这个工程有 .kt 文件。\n改用 agp=1（AGP 9 自带 Kotlin），或先手工挂 kotlin 插件再编。";
    public static volatile String IM_OUT_BUSY = "！输出目录已经有东西，不覆盖：%s\n换个 out=，或先删掉它。";
    public static volatile String IM_OUT_FAIL = "！建不了输出目录：%s";
    public static volatile String IM_HEAD = "✓ 导入完成：%s\n";
    public static volatile String IM_BODY = "  应用名 %s　包名 %s\n  AGP %s ／ compileSdk %d ／ minSdk %d ／ targetSdk %d\n  版本 %s ／ %s\n  源码 Java %d 个、Kotlin %d 个，资源 %d 个，assets %d 个，.so %d 个，jar %d 个\n";
    public static volatile String IM_SKIP = "  跳过 %d 个（R.java／BuildConfig／同路径重名）\n";
    public static volatile String IM_NO_ACT = "  清单里没有 MAIN／LAUNCHER 入口，源码里也没认出 Activity 子类，装上桌面可能没图标。\n";
    public static volatile String IM_PKG_DIFF = "  注意：清单写的是 %s，源码里最多的是 %s，已按后者生成；要留前者传 pkg=%s。\n";
    public static volatile String IM_DEPS = "  源码里的第三方包前缀（Import 不替你猜依赖，要编得过就自己加 implementation）：\n    %s\n";
    public static volatile String IM_NEXT = "这份没编过，编不编得过以构建结果为准。\n下一步：gradle action=probe dir=%s 看缺什么，齐了 action=start 编。\n";
    public static volatile String IM_FAIL = "！导入失败：%s";
    // ═══════════ 改名，gradle action=rename，2026-11-18 ═══════════
    public static volatile String RN_NO_DIR = "！没有这个目录：%s";
    public static volatile String RN_NOT_GRADLE = "！这不是 Gradle 工程（没有 settings.gradle）：%s\n散源码先用 action=import 导成工程，rename 只改已经成型的工程。";
    public static volatile String RN_BAD_PKG = "！新包名不合规：%s\n要形如 com.example.app，字母开头，至少两段，用 pkg= 传。";
    public static volatile String RN_SAME = "！没有可改的旧包名：要么现在就是 %s，要么旧名不在主身份的前缀圈里。\n先 action=adopt 看一遍工程身份。";
    public static volatile String RN_NO_ID = "！工程里读不到包名：清单没有 package，build 里没有 namespace 与 applicationId。\n先 action=check 看一遍，这不像 Android 应用。";
    public static volatile String RN_OUT_BUSY = "！输出目录已经有东西，不覆盖：%s\n换个 out=，或先删掉它。";
    public static volatile String RN_OUT_FAIL = "！建不了输出目录：%s";
    public static volatile String RN_HEAD = "✓ 改名完成：%s\n";
    public static volatile String RN_NAME = "（应用名 %s）";
    public static volatile String RN_BODY = "  包名 %s → %s%s\n  动了：清单 %d 处、构建文件 %d 处、源码 package %d 处、import %d 处、资源 %d 处、其它 %d 处\n  目录跟着包名搬了 %d 个文件\n";
    public static volatile String RN_OLD_DIFF = "  旧身份本来不止一个（应用 %s／名称空间 %s／源码 %s），统一换成新名\n";
    public static volatile String RN_MOD_OTHER = "  没动的身份：%s\n";
    public static volatile String RN_INPLACE = "  这次是原地改，不是新目录；要回退只能靠你自己的备份\n";
    public static volatile String RN_SELF_OK = "  自检：旧包名残留 0 处\n";
    public static volatile String RN_SELF_BAD = "  自检：旧包名还剩 %d 处，列在下面\n";
    public static volatile String RN_SUSPECT = "  要人判的地方（没改）：\n";
    public static volatile String RN_LINE = "    %s:%d  %s\n";
    public static volatile String RN_MORE = "    ……还有 %d 处\n";
    public static volatile String RN_NEXT = "编不编得过以构建结果为准。\n下一步：gradle action=probe dir=%s 看缺什么，齐了 action=start 编。\n";
    public static volatile String RN_FAIL = "！改名失败：%s";
    public static volatile String RP_BUILD_DIR = "工具链目录：";
    public static volatile String RP_BUILD_LOG = "构建日志：";
    public static volatile String RP_BUILD_NOLOG = "还没有构建日志（先 action=check 看环境，再 action=start）";
    // 注：清单 329「（还没有日志）」/ 330「（日志为空）」/ 331「（读日志失败）」＝界面用，已在上方 MA_LOG_NOFILE / MA_LOG_EMPTY / MA_LOG_ERR。

    // 找图 / 认数字（TaskEngine 的 num 那一套）
    public static volatile String RP_NODE_MISSING = "start 节点缺失: ";
    public static volatile String RP_INK_BAD_FMT = "区域墨迹占比异常(%d%%)——区域选得不对？";
    public static volatile String RP_TPLS_BAD_FMT = "tplsave 标签数(%d)与切出字形数(%d)不符：切分失败，别硬存";
    public static volatile String RP_NO_GLYPH = "区域内没切到字形";
    public static volatile String RP_EDGE = "贴边";
    public static volatile String RP_EDGE_WARN = "贴边(裁剪可能不全):";
    public static volatile String RP_TPL_EMPTY = "模板集为空：先按标签采模板（tplsave）到 tpl/num/";
    public static volatile String RP_LIKE_FMT = "最像'%s'仅%s<%s";
    public static volatile String RP_TOO_SIM_FMT = "'%s'与'%s'太像(差%s<%s)";
    public static volatile String RP_GLYPH_UNK_FMT = "字形#%d未识别：%s";
    public static volatile String RP_DIAG_FMT = "第%d位最像'%s'/次'%s'，两位差%s";

    // ═══════════ 38 号单（2026-10-10）· 新增：状态可见性 / 自测 / 帮助 ═══════════
    public static volatile String TL_STATUS = "确认 Reticle 在不在线，报版本、宿主包、无障碍与 Shizuku、看门狗、前台应用、端口";
    public static volatile String TL_HELP = "通用注意事项：force-stop Reticle 会断掉全部工具，不自愈；两个写动作同时发，后到的直接被拒。不带参数＝疑难杂症，tool=<名>＝单个工具全文";
    public static volatile String TL_ACTTEST = "动作自测靶，依次试 tap，长按，输入，滑动，返回";

    public static volatile String RP_SHELL_EMPTY = "‹空›（命令没有任何输出）";

    /** ★156：踩中 toybox 方言时主动说一句怎么改——不指望模型先去读 help。 */
    public static volatile String HINT_GREP_ALT = "toybox 的 grep 不认「竖线转义」当交替（会静默回空、看着像没匹配），多模式请改 grep -E '甲|乙'";
    public static volatile String HINT_FIND_L = "find 默认不跟随符号链接：在 /sdcard 或 /storage/emulated/0 上要加 -L，否则只回路径本身、退出码还是 0";
    public static volatile String HINT_SORT_H = "toybox 的 sort 没有 -h，按数值排请用 sort -n";
    public static volatile String HINT_CAT_N = "toybox 没有 cat -n，要行号用 grep -n \"\" 文件 或 awk '{print NR\": \"$0}' 文件";
    public static volatile String HINT_REV = "toybox 没有 rev，字符反转得用 awk 或 sed 自己拼";
    public static volatile String RP_SHELL_TIMEOUT_FMT = "  timeout=1（%d 秒没跑完，进程已叫停）";
    public static volatile String RP_BUILD_MISSING = "缺件（补齐再出包）：";
    public static volatile String RP_BUILD_ENVOK = "环境齐 ✓（aapt2／android.jar／物料关键 jar 都在）";
    /** 59 号单 · 构建配置与自检（给陌生人的指路）。 */
    public static volatile String RP_BUILD_WHERE = "\n——缺什么／从哪拿／路径怎么配：见仓库 BUILD.md「路径与物料」一节；改完再跑一次 build action=check 复检。\n";
    public static volatile String RP_INSTALL_MISSING = "装机不可用：";
    public static volatile String RP_CHK_HEAD = "== 构建环境自检（build action=check）==";
    public static volatile String RP_CHK_CONF = "配置文件：";
    public static volatile String RP_CHK_CONF_YES = "（存在；下面是它生效后的值）";
    public static volatile String RP_CHK_CONF_NO = "（不存在，全部用内置默认路径；不是你的路径就照仓库 build/build.conf.example 写一份放到这里）";
    public static volatile String RP_CHK_OK = "出包环境：就绪 ✓（start 可用）";
    public static volatile String RP_CHK_MISS = "出包环境：不可用，缺件如下 ↓";
    public static volatile String RP_CHK_INSTALL_OK = "装机环境：就绪 ✓（install 可用）";
    public static volatile String RP_CHK_INSTALL_MISS = "装机环境：不可用，缺件如下 ↓";
    public static volatile String RP_CHK_QUOTE = "⚠ 配置项 %s 含单引号或换行，会破坏脚本调用：请改掉";
    public static volatile String RP_INSTALL_NOTE = "正在替换 App：连接会断 1 秒级（通常一两秒、自己回来）；恢复后用 status 复查，或读 /sdcard/Reticle/logs/install-last.txt。安装已在后台开始。";

    /** 39 号单 · 断流人话（请求超时／服务端出意外时回给助手的那句，替代英文堆栈）。 */
    public static volatile String RP_BUSY_TIMEOUT = "请求处理超时（超过 %d 秒）：任务可能还在后台跑，先别重发";
    public static volatile String RP_BUSY_ERR = "服务端处理时出意外中断";
    public static volatile String RP_BUSY_PREFIX = "这条请求没跑完：";
    public static volatile String RP_BUSY_TAIL = "。常见于设备端正在装包/换 App（连接会断，1 秒级、自己回来，属正常）：稍等片刻用 status（或 /selfcheck）复查即可；装机时若无人回话，重新打开一次 App 或发一条广播即可叫醒它。";

    public static volatile String RP_ST_TITLE = "Reticle ";
    public static volatile String RP_ST_A11Y = "无障碍：";
    public static volatile String RP_ST_IN = "在册";
    public static volatile String RP_ST_OUT = "不在册 ✗";
    public static volatile String RP_ST_SW = "｜看门狗开关=";
    public static volatile String RP_ST_ON = "开";
    public static volatile String RP_ST_OFF = "关";
    public static volatile String RP_ST_MANAGE = "所有文件访问：";
    public static volatile String RP_ST_ALLOW = "已允许";
    public static volatile String RP_ST_DENY = "未允许";
    public static volatile String RP_ST_WD = "看门狗：";
    public static volatile String RP_ST_SHX = "Shizuku：binder=";
    public static volatile String RP_ST_FG = "前台：";
    public static volatile String RP_ST_MCP = "MCP：127.0.0.1:";
    public static volatile String RP_ST_NOTOKEN = "（token 不外露）";
    public static volatile String RP_ST_HNAME = "，请求头名称：";   // 51 号单：状态里带出当前头名（默认 Authorization）
    public static volatile String RP_ST_CHK = "自检：";
    public static volatile String RP_ST_LOG = "看门狗日志尾 3 行：";
    public static volatile String RP_ST_WD_OK = "已连接";
    public static volatile String RP_ST_WD_OFF = "已关闭";
    public static volatile String RP_ST_CHK_OK = "%d/%d 过";
    public static volatile String RP_ST_CHK_BAD = "%d/%d，没过：";
    public static volatile String RP_ST_UNKNOWN = "（读不到）";

    // ═══════════ 41 号单（2026-10-10）· 内置下载工具（download / download_status） ═══════════
    public static volatile String TL_DOWNLOAD = "下载文件到手机，只给 id 为查进度，8MB 以内当场完成，大的转后台；落盘只认 Reticle 的 dl 目录与 /sdcard/Download";
    public static volatile String TL_DOWNLOAD_ID = "下载编号，只查进度";
    public static volatile String TL_DOWNLOAD_URL = "下载地址，http 或 https";
    public static volatile String TL_DOWNLOAD_DIR = "保存目录，省略时用 Reticle 下载目录";
    public static volatile String TL_DOWNLOAD_NAME = "文件名，默认取网址末段";
    public static volatile String TL_DOWNLOAD_SHA = "期望的 sha256，给了就校验";
    public static volatile String TL_DOWNLOAD_HEADERS = "下载时带的请求头，可写 {\"Referer\":\"https://…\"}，也可每行一条「名称: 值」";
    public static volatile String TL_DOWNLOAD_UNZIP = "1＝下载后解压";
    public static volatile String TL_DOWNLOAD_FORCE = "1＝覆盖，或允许超过 2GB";
    public static volatile String TL_DOWNLOAD_MODE = "block 等下载完成再回（默认）／stream 立刻回 id，之后用 id 查；大文件用 stream";
    public static volatile String TL_DOWNLOAD_PARTS = "分片数 1~16，默认 1；源站不支持 Range 或大小未知时会退回单片";
    public static volatile String TL_DOWNLOAD_STALL = "连续多少秒速度为 0 算停滞；0＝不判。block 到点就回，stream 到点发通知";
    public static volatile String TL_DOWNLOAD_SLOW = "连续多少秒均速低于 slow_kbps 算过慢；0＝不判";
    public static volatile String TL_DOWNLOAD_SLOW_KBPS = "慢速阈值 KB/s，默认 64";

    // 下载进度那条通知（实况进度样式）
    public static volatile String DL_NT_TITLE = "正在下载 ";
    public static volatile String DL_NT_DONE_T = "下载完成 ";
    public static volatile String DL_NT_FAIL_T = "下载失败 ";
    public static volatile String DL_NT_LINE_FMT = "已下 %s / %s（%d%%）· %s";
    public static volatile String DL_NT_LINE_NOSIZE_FMT = "已下 %s · %s";
    public static volatile String DL_NT_SPEED_UNKNOWN = "速度--";

    // 下载回话（给助手看的那几句）
    public static volatile String RP_DL_BAD_URL = "下载失败：url 得是 http/https 开头的完整网址";
    public static volatile String RP_DL_BAD_DIR = "下载失败：这个目录不在允许清单里（只允许 Reticle 的 dl 目录、/sdcard/Download）";
    public static volatile String RP_DL_NOWRITE_FMT = "这个目录写不进去（系统权限）：%s\n请改用 /sdcard/Reticle/dl（dir 不填就是它）或 /sdcard/Download。";
    public static volatile String RP_DL_HTTP_FMT = "下载失败：源站回了 HTTP %d（%s）";
    public static volatile String RP_DL_PROBE_FAIL_FMT = "下载失败：连不上或探测不到这个地址（%s）";
    public static volatile String RP_DL_EXISTS_FMT = "这个文件已经在：%s（%s）\nsha256=%s\n要重下就加 force=1";
    public static volatile String RP_DL_SHA_UNKNOWN = "（文件较大，没现算）";
    public static volatile String RP_DL_TOO_BIG_FMT = "这份有 %s，超过 2GB 上限：确认要下就加 force=1";
    public static volatile String RP_DL_OK_FMT = "已下载 %s 到 %s。\n%s\nsha256=%s\n用时 %d 秒";
    public static volatile String RP_DL_SHA_OK = "sha256：与给定值一致";
    public static volatile String RP_DL_SHA_UNCHECKED = "sha256：没给校验值，未核对（上面那串就是实际值）";
    public static volatile String RP_DL_SHA_BAD_FMT = "sha256 不一致（实际 %s，给定 %s）";
    public static volatile String RP_DL_SHA_BAD_LINE_FMT = "没下对：%s（%s，%d 秒）\n实际 sha256=%s\n给定 sha256=%s\n——文件留在原处，别当成功用";
    public static volatile String RP_DL_START_FMT = "已后台下载：任务 %s（%s）\n进度看通知栏；查进度：download id=%s";
    public static volatile String RP_DL_TO_BG_FMT = "这份偏大或下得慢（已下 %s），已转后台继续：任务 %s\n进度看通知栏；查进度：download id=%s";
    public static volatile String RP_DL_ERR_FMT = "下载失败：%s";
    public static volatile String RP_DL_LEN_FMT = "长度不符（实收 %s，源站声明 %s）";
    public static volatile String RP_DL_NOT_APK_FMT = "这不是 apk：文件头不是 zip 包（可能下到了错误页）。文件留在 %s，可删掉重下";
    public static volatile String RP_DL_SIZE_UNKNOWN = "大小未知";
    public static volatile String RP_DL_BAD_PARTS_FMT = "下载失败：parts 只能是 1~16（给的是 %d）";
    public static volatile String RP_DL_BAD_SLOW = "下载失败：slow_kbps 要大于 0";
    public static volatile String RP_DL_STREAM_FMT = "已后台下载：任务 %s（%s，%d 片）\n进度看通知栏；忘了任务号就空手调一次 action=download 列最近任务\n查进度：id=%s";
    public static volatile String RP_DL_BLOCK_STOP_FMT = "下载还没完（%s）：任务 %s\n已下 %s／%s（%d%%），当前 %s\n它没停，还在后台继续；查进度用 id=%s";
    public static volatile String RP_DL_WHY_STALL_FMT = "连续 %d 秒没有进展";
    public static volatile String RP_DL_WHY_SLOW_FMT = "连续 %d 秒速度低于 %d KB/s";
    public static volatile String RP_DL_WHY_CAP_FMT = "到了 %d 秒等待上限";
    public static volatile String RP_DL_PIECE_HTTP_FMT = "第 %d 片回了 HTTP %d，源站可能限流；重试后仍不成，已下的片留着";
    public static volatile String RP_DL_PIECE_GIVEUP = "这片重试 2 次还没成";
    public static volatile String RP_DL_PARTS_OK_FMT = "分片：%d 片并发下完";
    public static volatile String RP_DLS_PARTS_FMT = "%d 片";
    public static volatile String RP_DLS_SPEED_FMT = "速度 %s/s";
    public static volatile String RP_DLS_ETA_FMT = "预计还要 %d 秒";
    public static volatile String RP_DLS_WARN_FMT = "已触发：%s";
    public static volatile String RP_DL_UNZIP_FMT = "已解包 %d 个文件 → %s";
    public static volatile String RP_DL_UNZIP_ERR_FMT = "文件下好了，但解包失败：%s";
    public static volatile String RP_DLS_TITLE = "下载任务（最近的在前）：\n";
    public static volatile String RP_DLS_NONE = "还没有下载任务。";
    public static volatile String RP_DLS_NOID_FMT = "没有这个任务号：%s（download 不带 id 可看全部）";
    public static volatile String RP_DLS_DONE = "已完成";
    public static volatile String RP_DLS_ERR = "失败";
    public static volatile String RP_DLS_RUN = "进行中";
    public static volatile String RP_DLS_QUEUED = "排队中";
    public static volatile String RP_DLS_FIN = "完成";

    // ═══════════ 46 号单（2026-10-11）· help 精简分层：无参＝目录；tool=<名>＝单工具详情 ═══════════
    // 口径：本页只管「怎么用」；每个工具的说明以它自己的 TL_* 常量为唯一来源（一处定义、多处引用）。
    public static volatile String TL_HELP_TOOL = "工具名，不填给目录";
    public static volatile String HP_TRBL = "【疑难杂症】按症状查，不是教程\n"
        + "\n看与点\n"
        + "· 点了没反应或点错位置：坐标是 0~1 比例，传像素会被拦；先用 ui 或 ocr 看清屏幕\n"
        + "· tap_text 没命中：默认子串匹配，查 ui 里的 text 与 desc；还不行加 ocr=1\n"
        + "· 回 ok:0 且 reason=expect_timeout：手动了但页面没走到，算没做成，别当成功往下写\n"
        + "\n文件\n"
        + "· file 回「读不了」：这工具只管表格；文本、代码、日志用 shell cat／head，图片用 see\n"
        + "· xls 与 et 读不了：先另存成 xlsx；ods 同理\n"
        + "· 找不到文件：只给文件名时依次找 Download/WeiXin、Download、Documents、运行目录、/sdcard/工作目录\n"
        + "· find 只扫 Download/WeiXin、Download、Documents 三层，只命中表格后缀\n"
        + "· preview 不是看 PDF，是把表排成一份新 PDF\n"
        + "\n出图\n"
        + "· render 之后点到别处：它抢前台，返回后先 status 看一眼前台再动手\n"
        + "· render 报「渲染窗口没起来」：App 在后台被拦了，把 Reticle 拉到前台，或改用 format=pdf\n"
        + "\nshell\n"
        + "· grep 明明有却回空：多模式必须 grep -E，a\\|b 在 toybox 里不认\n"
        + "· toybox 方言：/sdcard 上 find 要加 -L（不加只回路径、退出码仍 0）；sort 没有 -h；awk 没有 /i；没有 cat -n 与 rev；grep -E 不认 \\b，要词边界拆两条\n"
        + "· 命令超时：单条上限 60 秒，长活儿 nohup 放后台，过一会儿再读结果文件\n"
        + "\n装包与断线\n"
        + "· 装完还是旧版：认 dumpsys package <包名> 的 lastUpdateTime，别看截图；装 Reticle 自己会断几秒\n"
        + "· 工具全断：有人 force-stop 了 Reticle，重开 App 等几秒；岛包只能装不能停\n"
        + "· 剪贴板读不到：paste action=read 要把 Reticle 拉到前台\n"
        + "\n还找什么\n"
        + "· 单个工具全文 help tool=<名>；目录地图与底色约定 help tool=guide；全部工具见 tools/list\n";
    public static volatile String HP_INDEX_LEAD = "先看屏幕再动手，坐标一律 0~1 比例（正中＝0.5,0.5）；完整须知与路径地图：help tool=guide\n";
    public static volatile String HP_INDEX_GUIDE = "另一条路与路径地图：help tool=guide\n";
    public static volatile String HP_INDEX_HEAD = "Reticle 工具（共 %d 个，一行一个）：\n";
    public static volatile String HP_INDEX_POINT = "某工具详情：help tool=<名字>（例 help tool=scroll_to_text）\n";
    public static volatile String HP_INDEX_MORE = "（还有 %d 个工具，见 help tool=guide）\n";
    public static volatile String HP_INDEX_TAIL = "另一条路：在手机上做 App＝先用 gradle download=1 把构建机器装好，工程里照 README.md 用 bin/run 出包，装包用 install；构建目录默认 /sdcard/Reticle/工程（build.conf 写 PROJECT_DIR= 可指走）。\n";
    public static volatile String HP_ITEM_LINE = "· %s —— %s\n";
    public static volatile String HP_TOOL_HEAD = "【%s】%s\n";
    public static volatile String HP_TOOL_ARGS = "参数：\n";
    public static volatile String HP_TOOL_ARG = "- %s：%s%s\n";
    public static volatile String HP_TOOL_REQ = "（必填）";
    public static volatile String HP_TOOL_NOARG = "（无参数）\n";
    public static volatile String HP_TOOL_NONE = "没有这个工具：『%s』。可用的名字：\n";
    public static volatile String HP_POINT_PLAIN = "（用法与参数：help tool=%s）";
    public static volatile String HP_POINT = "\n" + HP_POINT_PLAIN;

    // ═══════════ 44 号单（2026-10-11）· 按文字点 / 等页面 / 滚动：工具说明与回话 ═══════════
    public static volatile String TL_TAP_TEXT = "按文字、content-desc 或 id 找到控件并点它；一个都没匹配上就不点";
    public static volatile String TL_TAP_TEXT_TEXT = "目标文字，默认按子串匹配";
    public static volatile String TL_TAP_TEXT_DESC = "按控件的 content-desc 找";
    public static volatile String TL_TAP_TEXT_ID = "按控件 id 找";
    public static volatile String TL_TAP_TEXT_INDEX = "第几个匹配，0 起";
    public static volatile String TL_TAP_TEXT_TIMEOUT = "找控件的时限，毫秒";
    public static volatile String TL_TAP_TEXT_DURATION = "毫秒，默认 80";
    public static volatile String TL_TAP_TEXT_EXACT = "1＝完全一致才算命中";
    public static volatile String TL_TAP_TEXT_EXPECT = "点完等这句出现";
    public static volatile String TL_TAP_TEXT_EXPECT_PKG = "前台校验，不是就拒绝";
    public static volatile String TL_TAP_TEXT_OCR = "0＝不用认字兜底";
    public static volatile String TL_TAP_TEXT_WAIT = "点完静置多久，毫秒";
    public static volatile String TL_WAIT_TEXT = "等某句文字出现或消失，也可以等画面不动";
    public static volatile String TL_WAIT_MODE = "text 等文字，stable 等画面静止";
    public static volatile String TL_WAIT_TEXT_TEXT = "等的文字";
    public static volatile String TL_WAIT_TEXT_STATE = "appear 等出现 ／ disappear 等消失";
    public static volatile String TL_WAIT_TEXT_TIMEOUT = "毫秒，默认 5000";
    public static volatile String TL_SCROLL = "滚列表或页面，从中间起滚，避开边缘手势区";
    public static volatile String TL_SCROLL_DIR = "方向：down ／ up ／ left ／ right";
    public static volatile String TL_SCROLL_DIST = "滚动距离，屏幕的 0.05 到 0.6";
    public static volatile String TL_SCROLL_PKG = "前台校验，不是就拒绝";

    public static volatile String RP_TT_NEED = "要给我 text／desc／id 里至少一个，我才知道点哪儿";
    public static volatile String RP_TT_NOTFOUND = "没找到『%s』：等了 %dms，控件树里没有、截图认字也没认到——我没点，先不乱点";
    public static volatile String RP_TT_CLICK_FAIL = "找到目标了，但点击没下发成功（被系统拦了？）";
    public static volatile String RP_CLIP_NOSVC = "这台机器没给剪贴板服务，读不到";
    public static volatile String RP_CLIP_NOTEXT = "剪贴板里是图片／文件这类，读不出文字";
    public static volatile String RP_CLIP_DENIED = "读不到剪贴板：系统只让前台应用或输入法读，这次拿不到（不是空剪贴板）";
    public static volatile String RP_TT_OFFSCREEN = "『%s』在屏幕外（屏 %d×%d），先滚到它再点——这次没发手势";
    public static volatile String RP_TT_NOTE_NOCHANGE = "页面没变化只说明这次没看见变化，不等于没点中（可能被拦或只是页面内提示）；看 target 的 clk/en 与 target.b";
    public static volatile String RP_TT_WRONG_PKG = "前台不是目标应用：要 %s，实际 %s——已拒绝，没动手";
    public static volatile String RP_TT_PKG_UNK = "读不到";
    public static volatile String RP_TT_DESC_PREFIX = "描述:";
    public static volatile String RP_TT_FMT = "已按文字点『%s』（%s）%s";
    public static volatile String RP_TT_TAIL_EXPECT = "，并且『%s』已出现（+%dms）";
    public static volatile String RP_TT_TAIL_CHANGED = "，页面已变化（+%dms）";
    public static volatile String RP_TT_TAIL_NOCHANGE = "，但页面没变化——可能没点中，建议确认一下";
    public static volatile String RP_SCROLL_FMT = "已滚动 %s（本机执行 %dms）%s";
    public static volatile String RP_WAIT_OK_FMT = "等到了：%s（%s，方式 %s，用时 %dms）";
    public static volatile String RP_STABLE_OK_FMT = "画面已稳定（静默 %dms，用时 %dms）";
    public static volatile String RP_WAIT_APPEAR_TIMEOUT = "等『%s』出现超时（%dms）：控件树里没有、截图认字也没认到";
    public static volatile String RP_WAIT_GONE_TIMEOUT = "等『%s』消失超时（%dms）：它还在";
    public static volatile String RP_STABLE_TIMEOUT = "等稳定超时（%dms）：画面一直在动";
    public static volatile String RP_TAP_FMT2 = "已点 x=%d y=%d。\n当前前台：%s。\n动作 %dms%s";
    public static volatile String RP_INPUT_CLIP_BACK = "（用完已把你原来的剪贴板还原）";
    public static volatile String RP_VIA_ANCESTOR = "在可点的父控件上点，不靠坐标";
    public static volatile String RP_VIA_ACTION = "控件级点击，不靠坐标";
    public static volatile String RP_VIA_GESTURE = "控件中心手势点";
    public static volatile String RP_VIA_GESTURE_ANC = "父控件中心手势点";
    public static volatile String RP_VIA_OCR = "截图认字定位后点中心（这类界面没有控件树）";
    public static volatile String TL_INPUT_X = "先点这里再输入，0~1 比例";
    public static volatile String TL_INPUT_Y = "先点这里再输入，0~1 比例";
    public static volatile String TL_INPUT_PKG = "前台校验，不是就拒绝";
    public static volatile String RP_INPUT_FMT2 = "已写入 %d 字。\n目标：前台应用的输入框。\n界面读不到回显；方式 %s";

    // ═══════════ 44.5 号单（2026-10-11）· 剪贴板直贴 / 滚找目标 / 批量动作 / 窗口探针 ═══════════
    public static volatile String TL_PASTE = "往输入框里贴文本；action=read 只读剪贴板，读剪贴板要把 Reticle 拉到前台";
    public static volatile String TL_PASTE_ACTION = "paste 贴进去 ／ read 只读剪贴板";
    public static volatile String TL_PASTE_TEXT = "要贴的文本";
    public static volatile String TL_PASTE_X = "先点这里，0 到 1，可选";
    public static volatile String TL_PASTE_Y = "先点这里的 y，0 到 1，可选";
    public static volatile String TL_PASTE_RESTORE = "1＝贴完把剪贴板还原";
    public static volatile String TL_PASTE_PKG = "前台校验，不是就拒绝";

    public static volatile String TL_SCROLL_TO_TEXT = "一直滚到目标文字或控件出现；找到后可以顺手点它";
    public static volatile String TL_SCROLLTO_TEXT = "";
    public static volatile String TL_SCROLLTO_DESC = "";
    public static volatile String TL_SCROLLTO_ID = "";
    public static volatile String TL_SCROLLTO_EXACT = "";
    public static volatile String TL_SCROLLTO_INDEX = "";
    public static volatile String TL_SCROLLTO_DIR = "滚动方向：down ／ up";
    public static volatile String TL_SCROLLTO_MAX = "最多滚几屏";
    public static volatile String TL_SCROLLTO_TIMEOUT = "超时毫秒数";
    public static volatile String TL_SCROLLTO_TAP = "1＝找到后点一下";
    public static volatile String TL_SCROLLTO_PKG = "";

    public static volatile String TL_DO_CHAIN = "一次调用里跑多个动作；顶层 ok=0 表示其中至少一步失败";
    public static volatile String TL_DO_CHAIN_STEPS = "步骤数组，每步带 act 的参数，另可带 expect 与 timeout_ms";
    public static volatile String TL_DO_CHAIN_STOP = "1＝第一步失败就停";
    public static volatile String TL_DO_CHAIN_OBSERVE = "第 N 步之后回传屏幕状态，0＝不回传";

    public static volatile String TL_WINDOWS = "列出可见窗口，含分屏，小窗，悬浮窗";
    public static volatile String TL_TEXTS = "整屏文字行加坐标，不依赖可点性，树读不到就截图认字";

    public static volatile String RP_PASTE_NEEDTEXT = "要给我 text（要贴进去的内容）";
    public static volatile String RP_PASTE_NOFOCUS = "没找到输入框：这次没动手。可给我输入框的位置（x/y，屏幕比例 0~1）让我先点一下再贴";
    public static volatile String RP_PASTE_NOCLIP = "写剪贴板失败（被系统拦了），这次没贴";
    public static volatile String RP_PASTE_FAIL = "三条粘贴通道都试过了（控件粘贴／长按菜单／按键粘贴），但没验到内容进去——可能没点中输入框";
    public static volatile String RP_PASTE_FMT = "已贴入：%s（方式 %s）%s";
    public static volatile String RP_PASTE_FMT2 = "已贴入（界面读不到回显，按画面确认；方式 %s）%s";

    public static volatile String RP_SCROLLTO_NOTFOUND = "滚了 %d 屏也没找到『%s』：%s——我没点";
    public static volatile String RP_SCROLLTO_END = "已经滚到尽头了（画面不再变化）";
    public static volatile String RP_SCROLLTO_TIMEOUT = "滚到时间上限（%dms）";
    public static volatile String RP_SCROLLTO_MAXSCROLL = "滚满了 %d 屏";
    public static volatile String RP_SCROLLTO_NOSCROLL = "这个界面滚不动（下发滚动没成功）";
    public static volatile String RP_SCROLLTO_FMT = "滚了 %d 屏找到了『%s』（%s）%s";
    public static volatile String RP_SCROLLTO_ROLLED = "；它在屏幕外，已顺手滚进可视区（多滚 %d 屏）";
    public static volatile String RP_SCROLLTO_OFFSCREEN = "；但它不在可视区内，滚了 %d 屏也没能带进来（可能不在当前可滚动的列表里）";

    public static volatile String RP_CHAIN_NEED = "要给我 steps（步骤数组），我才能连着走";
    public static volatile String RP_CHAIN_BAD = "steps 不是合法的 JSON 数组：每步写成 {\"act\":\"tap_text\",\"text\":\"发送\",\"expect\":\"已发送\"}";
    public static volatile String RP_CHAIN_NOTALLOW = "这一步的动作不在允许清单里（链里只允许 tap／tap_text／input／paste／longpress／swipe／key／scroll／wait_text／wait_stable／ui／ocr／shot）——已停下";
    public static volatile String RP_CHAIN_ACTFAIL = "第 %d 步（动作 %s）没执行成功";
    public static volatile String RP_CHAIN_EXPFAIL = "第 %d 步做完后没等到『%s』（等了 %dms）";
    public static volatile String RP_CHAIN_FMT = "链走完：%d 步（本机共 %dms）";
    public static volatile String RP_CHAIN_SCREEN_FMT = "\n当时前台 %s，屏上文字：%s";
    public static volatile String RP_VIA_PASTE_NODE = "控件级粘贴（无障碍）";
    public static volatile String RP_VIA_PASTE_MENU = "长按输入框→点「粘贴」菜单";
    public static volatile String RP_VIA_PASTE_KEY = "按键粘贴（279）";
    public static volatile String RP_PASTE_CLIP_UNKNOWN = "（原来的剪贴板读不到、未能还原——系统不让后台应用读剪贴板；现在剪贴板里是刚贴进去的内容）";
    public static volatile String RP_SCROLLTO_TAPPED = "，并顺手点了它";
    public static volatile String RP_SCROLLTO_NOTAP = "（只找了、没点；要顺手点就加 tap=1）";
    public static volatile String RP_CHAIN_STOP_FMT = "没走完：停在第 %d 步（%s）；当时前台 %s，屏上文字：%s";
    // 82 号单（2026-10-17）：do_chain 的话说清「跑没跑」——被拒／steps 有问题＝一步都没跑；stop_on_error=0 跑完但不成立＝跑了多少步、几步没过
    public static volatile String RP_CHAIN_NORUN_FMT = "没跑成：整条链一步都没跑——原因：%s。改好再发一条 do_chain（一次就能连做多步）。";
    public static volatile String RP_CHAIN_PART_FMT = "链跑完了但不成立：%d 步跑完、%d 步没过（%s）；没过的步骤在 detail 里，屏上现状见 screen。";
    // ═══════════ 51 号单（2026-10-12）· 令牌与链接管理 ═══════════
    public static volatile String CF_SEC_TOKEN = "令牌与地址";
    public static volatile String CF_TOKEN_WHAT = "令牌是本机通行证，助手每次都要带。\n别外传。";
    public static volatile String CF_TOKEN_HOW = "怀疑泄露就重新生成，旧令牌立即作废。";
    public static volatile String CF_LINK_WHAT = "地址只在本机可用。\n换端口后客户端也要改。";
    public static volatile String CF_BTN_TOKEN_NEW = "重新生成令牌";
    public static volatile String CF_HINT_TOKEN_NEW = "旧令牌立即失效。\n换完重粘「请求头 · 值」。";
    public static volatile String CF_TOKEN_ASK = "确定重新生成？\n旧令牌立即作废，连接会断。\n然后去客户端重粘一次。";
    public static volatile String CF_MSG_TOKEN_NEW = "新令牌已生成。\n重粘「请求头 · 值」。";
    public static volatile String CF_BTN_HNAME_SET = "修改请求头名称";
    public static volatile String CF_HINT_HNAME_SET = "默认 Authorization。\n改后客户端填同名。";
    public static volatile String CF_HNAME_DLG_T = "修改请求头名称";
    public static volatile String CF_HNAME_DLG_ASK = "只填名称，例如 Authorization。";
    public static volatile String CF_HNAME_BAD = "字母开头，只含字母、数字和「-」。";
    public static volatile String CF_MSG_HNAME_SET_A = "请求头名称已改为：";
    public static volatile String CF_MSG_HNAME_SET_B = "。去客户端改成同名。";
    public static volatile String CF_BTN_PORT_NEW = "换个新地址（换端口）";
    public static volatile String CF_HINT_PORT_NEW = "换完得到新地址。旧地址失效。\n客户端里也要改。";
    public static volatile String CF_PORT_DLG_T = "换个新地址";
    public static volatile String CF_PORT_DLG_ASK_A = "填 1024~65535 之间的端口号。现在用的是 ";
    public static volatile String CF_PORT_DLG_ASK_B = "。填 1024 到 65535 之间未占用的号。";
    public static volatile String CF_PORT_BAD = "填 1024 到 65535 之间，且未被占用。";
    public static volatile String CF_MSG_PORT_SET_A = "服务地址已换成：";
    public static volatile String CF_MSG_PORT_SET_B = "。去客户端改服务器地址。";
    public static volatile String CF_DLG_OK = "确定";
    public static volatile String CF_ADDR_HNAME = "请求头名称：";

    // ═══════════ 52 号单（2026-10-12）· 开机自启与内存自保 ═══════════
    public static volatile String CF_SW_BOOT_T = "开机自动恢复";
    public static volatile String CF_SW_BOOT_D = "开机自动开无障碍，并拉起服务。\n需要 Shizuku。\n部分系统要放行自启动。";
    public static volatile String CF_MSG_BOOT_ON = "已开启。记得去系统里放行「自启动」。";
    public static volatile String CF_MSG_BOOT_OFF = "已关闭：开机不做任何事";
    public static volatile String CF_BOOT_GOTO_T = "去系统「自启动」设置";
    public static volatile String CF_BOOT_GOTO_D = "去放行后台运行那页，\n把 Reticle 加白名单。";
    public static volatile String CF_BOOT_GOTO_FAIL = "没找到。去系统设置搜「自启动」。";
    public static volatile String MEM_LINE_PREFIX = "内存：";
    public static volatile String MEM_LV0 = "正常";
    public static volatile String MEM_LV1 = "放慢（缓）";
    public static volatile String MEM_LV2 = "收紧（收）";
    public static volatile String MEM_LV3 = "让路（暂停重试）";
    public static volatile String MEM_AVAIL_A = "｜可用 ";
    public static volatile String MEM_AVAIL_B = "%";
    public static volatile String MEM_SELF_A = "｜自身 PSS ";
    public static volatile String MEM_SELF_B = "MB";
    public static volatile String MEM_WHY_A = "｜原因：";
    public static volatile String NT_MEM1 = "（内存吃紧，检查已放慢）";
    public static volatile String NT_MEM2 = "（内存吃紧，已收紧自身占用）";
    public static volatile String NT_MEM3 = "（内存极紧，已暂停重试）";
    public static volatile String RP_ST_MEM = "内存：";
    // ═══════════ 64 号单 · 屏幕上的小形象（看板娘） ═══════════
    public static volatile String CF_SEC_MASCOT = "屏幕上的小形象";
    public static volatile String CF_SW_MASCOT_T = "显示小形象";
    // ★87 极简模式：开关（默认关）。开着时常规那几项全灰，极简自己的参数留给 89 单。
    public static volatile String CF_SW_MINIMAL_T = "极简模式";
    public static volatile String CF_SW_MINIMAL_D = "开＝只留白条和气泡，不显示形象。\n关＝常规样子。";
    public static volatile String CF_MSG_MINIMAL_ON = "极简模式：只留白条和气泡";
    public static volatile String CF_MSG_MINIMAL_OFF = "已回到常规样子";
    public static volatile String CF_SW_MASCOT_D = "开＝贴边显示小形象。\n工具和汇报会冒一句。\n闲置变淡，再收成细条。\n可点可拖，位置会记住。\n截图和点击前会让开。";
    public static volatile String CF_MSG_MASCOT_ON = "小形象已打开";
    public static volatile String CF_MSG_MASCOT_OFF = "小形象已关掉";
    public static volatile String CF_ITEM_MASCOT_IMG = "给小形象换一张图";
    public static volatile String CF_ITEM_MASCOT_IMG_D = "从相册挑图当形象。\n换回自带小脸：删掉形象.png。";
    public static volatile String MS_IMG_CANCEL = "没选图片，形象保持原样";
    public static volatile String MS_IMG_OK = "已换成你选的图（立刻生效，不用重启）";
    public static volatile String MS_IMG_NOACCESS = "读不到这张图（系统没给访问权），形象保持原样";
    public static volatile String MS_IMG_TOOBIG = "这张图太大（超过 8MB），换张小点的吧";
    public static volatile String MS_IMG_BAD = "这张图解不出来（可能不是图片或已损坏），形象仍是自带的小脸";
    public static volatile String MS_IMG_FAIL = "换图没成功";
    public static volatile String MS_IMG_PICKER_FAIL = "打不开系统的图片选择器——换个文件管理器，把图片放到下面这个路径也行：";

    // ═══════════ 65 号单 · 桌面伙伴（可点·可拖·气泡自由·工具标签） ═══════════
    public static volatile String CF_MASCOT_ALPHA_T = "形象不透明度";
    public static volatile String CF_MASCOT_ALPHA_D = "形象的明显程度，默认 85%。";
    public static volatile String CF_MASCOT_POS_T = "气泡位置";
    public static volatile String CF_MASCOT_POS_D = "气泡从哪边冒出。\n点这一行切换：斜 45° 或上方。";
    public static volatile String[] CF_MASCOT_POS_NAMES = { "斜 45°", "正上方" };   // 65 四版：只留这两个（用户拍）
    public static volatile String CF_HIDE_T = "在 AI 客户端里";
    public static volatile String CF_HIDE_D = "在客户端里缩成细线，不冒泡。\n点细条出来 5 分钟。\n点这一行切三档。";
    // ★71 B 线（2026-10-15）：让位名单＝勾选应用列表（用户提：别让我自己输包名）
    public static volatile String CF_HIDE_PKGS_T = "让位名单（勾选应用）";
    public static volatile String CF_HIDE_PKGS_D = "进列表勾选应用。\n勾上的在前台时它让位。\n也能手输包名。";
    public static volatile String CF_HIDE_PKGS_COUNT_FMT = "当前：勾了 %d 个应用";
    // ═══════════ 配置页重绘（12-03）：原来硬写在 MainActivity 里的中文，全收进来 ═══════════
    public static volatile String CF_CUR = "\n当前：";
    public static volatile String CF_MOT_HEAD = "动效（白条收放）";
    public static volatile String CF_MOT_T = "动效";
    public static volatile String CF_MOT_D = "开着：白条长成框、框缩回白条。\n关着：不做变形，直接出框／收框。";
    public static volatile String CF_MOT_ON = "动效已开";
    public static volatile String CF_MOT_OFF = "动效已关（不做变形）";
    public static volatile String CF_MOT_DUR_T = "动效总时长";
    public static volatile String CF_MOT_DUR_D = "白条长成框／框缩回白条各用这么久。\n换手感时会跟着变。";
    public static volatile String CF_MOT_MAXW_T = "内容最大宽";
    public static volatile String CF_MOT_MAXW_D = "框宽按文字实测；超过这个宽度就截断加省略号（100~260dp）。";
    public static volatile String CF_MOT_MAXH_T = "内容最大高";
    public static volatile String CF_MOT_MAXH_D = "框高的上限（40~140dp，实际至少 120dp）。\n框高＝行数×行高＋padding，按内容实测。";
    public static volatile String CF_BAR_HEAD = "白条与气泡框（极简）";
    public static volatile String CF_BAR_THICK_T = "白条粗细";
    public static volatile String CF_BAR_THICK_D = "贴着屏幕边那条白条有多粗（3~16dp）。";
    public static volatile String CF_BAR_LEN_T = "白条长度";
    public static volatile String CF_BAR_LEN_D = "白条有多长（40~96dp）。";
    public static volatile String CF_BAR_R_T = "白条圆角";
    public static volatile String CF_BAR_R_D = "白条的四个角（0~24dp）。超过粗细的一半会按一半算。";
    public static volatile String CF_BAR_A_T = "白条透明度";
    public static volatile String CF_BAR_A_D = "白条有多透（20%~100%）。";
    public static volatile String CF_BUB_A_T = "气泡框透明度";
    public static volatile String CF_BUB_A_D = "白条长出来的那个框有多透（20%~100%），框里的字跟着一起淡。";
    public static volatile String CF_MOT_DEF_T = "恢复默认";
    public static volatile String CF_MOT_DEF_D = "手感与所有参数一起还原（界面上不显示的线宽／圆角／鼓出／颜色也一并还原），点了立刻生效";
    public static volatile String CF_MOT_DEF_OK = "已恢复默认（标准手感）";
    public static volatile String CF_MOT_PLAY_T = "播一遍";
    public static volatile String CF_MOT_PLAY_D = "白条收放，连播 2 个来回（极简模式可用）";
    public static volatile String CF_MOT_PLAY_NO = "先打开上面的「极简模式」，再点「播一遍」";
    public static volatile String CF_MOT_NO_MIN = " · 白条收放要在极简模式里看";
    public static volatile String CF_MOT_LOG_OFF = "conf: 动效开关=";
    public static volatile String CF_MOT_LOG_ON = "开（白条⇄框有变形）";
    public static volatile String CF_MOT_LOG_OFFV = "关（不做变形，直接出终态）";
    public static volatile String CF_FEEL_CUS = "已手动调整：选任一档会覆盖现在的时长。";
    public static volatile String[] CF_FEEL_D = {
            "起步利落、收得干脆，像抽一下。",
            "先冲过头再回来，有弹性。",
            "慢慢起、稳稳落，最软。"
    };
    public static volatile String[] CF_CURVE_D = {
            "速度一直不变，从头到尾一个劲。",
            "一上来就快，尾巴慢慢收。",
            "冲过头再弹回来，有点弹手。",
            "起步慢，越走越快。"
    };
    public static volatile String CF_CURVE_CUS = "自定义曲线（界面上不显示）。";
    public static volatile String CF_LIVE_NEED2 = "工具不足两个，先用起来再说";
    public static volatile String CF_LIVE_TAIL_OFF = " · 30 秒无动作后岛上只留一块空胶囊";
    public static volatile String CF_LIVE_SEG_FMT = "%d 段 · %s";
    public static volatile String CF_LIVE_LINE_FMT = "%d 条 · %s";
    public static volatile String CF_LIVE_N_FMT = "%d 条";
    public static volatile String CF_LIVE_N2 = " 条";
    public static volatile String CF_LIVE_SEC_FMT = "%.1f 秒";
    public static volatile String CF_LIVE_SEGSEC_FMT = "%d 秒 / 段";
    public static volatile String CF_FOLD_PREFIX = "折叠：";

    public static volatile String CF_HIDE_PKGS_DLG_T = "让位名单";
    public static volatile String CF_HIDE_PKGS_DLG_ASK = "客户端包名，逗号分隔。";
    public static volatile String CF_MSG_HIDE_PKGS_A = "已保存，让位名单：";
    public static volatile String AP_T = "让位名单：勾上谁，谁在前台时它让位";
    public static volatile String AP_D = "默认勾好了一个常用 AI 客户端。\n勾上立刻生效，不用重启。\n名单只在本机读、只存本机。\n找不到的应用可「手动输入包名」。";
    public static volatile String AP_SEARCH = "搜索应用名或包名";
    public static volatile String AP_SHOW_SYS = "显示系统应用";
    public static volatile String AP_MANUAL = "手动输入包名";
    public static volatile String AP_MANUAL_T = "手动输入包名";
    public static volatile String AP_MANUAL_D = "逗号分隔，例：\nme.rerere.rikkahub\ntv.danmaku.bili\n找不到的应用用这里加。";
    public static volatile String AP_DONE = "完成";
    public static volatile String AP_HINT_FMT = "列出来 %d 个，已勾 %d 个";
    public static volatile String AP_LOADING = "正在读应用列表…";
    public static volatile String AP_EMPTY = "没读到应用。可以「手动输入包名」。";
    public static volatile String AP_SRC_PM = "PackageManager";
    public static volatile String AP_SRC_SHZ = "Shizuku 只读包名";
    public static volatile String AP_SHZ_NOTE = "；只拿到包名（系统不让列清单）";
    public static volatile String AP_SYS_TAG = "（系统应用）";
    public static volatile String AP_LOG_FMT = "应用列表：%d 个可启动，已勾 %d";
    public static volatile String CF_MSG_HIDE_MODE_FMT = "在 AI 客户端里：%s";
    public static volatile String CF_MSG_MASCOT_POS_FMT = "气泡位置：%s";
    public static volatile String CF_SW_MASCOT_MIRROR_T = "自动镜像";
    public static volatile String CF_SW_MASCOT_MIRROR_D = "贴左边时左右翻转，脸朝屏内。";
    public static volatile String CF_MSG_MASCOT_MIRROR_ON = "已开：贴左时自动镜像";
    public static volatile String CF_MSG_MASCOT_MIRROR_OFF = "已关：不再镜像";
    public static volatile String CF_SW_MASCOT_VERT_T = "气泡形状：纵向优先";
    public static volatile String CF_SW_MASCOT_VERT_D = "关＝气泡在旁边。\n开＝气泡贴屏边、在上方。";
    public static volatile String CF_MSG_MASCOT_VERT_ON = "气泡形状：纵向优先";
    public static volatile String CF_MSG_MASCOT_VERT_OFF = "气泡形状：横向优先";

    // ═════════ 74 号单（2026-10-16）· 应用内装环境（打包 App） ═════════
    public static volatile String MA_SEC_BUILD = "打包 App";
    public static volatile String MA_SEC_TOOLBOX = "工具";
    public static volatile String MA_BUILD_READY = "环境就绪，本机可以自己打包。";
    public static volatile String MA_BUILD_ADV_LEAD = "本机可把安卓工程编成 apk。\n首次要下载平台文件，约 26 MB。\n一般由 AI 调用。";
    public static volatile String MA_BUILD_NOTREADY = "环境还没齐";
    public static volatile String MA_BUILD_BTN_PREP = "一键准备环境";
    public static volatile String MA_BUILD_TD_EX = "下载编译器";
    public static volatile String MA_SEC_TOOLCAP = "工具能力";
    public static volatile String MA_SEC_TOOLCAP_D = "按簇列出：不可用的（缺无障碍／缺编译器）默认折叠、置灰，并排在可用簇后面。点标题展开。";
    public static volatile String MA_BUILD_BTN_PREP_D = "要下载 android.jar，约 25.8MB。\n下完校验 sha256。";
    public static volatile String MA_BUILD_BTN_GO = "打包 App";
    public static volatile String MA_BUILD_BTN_GO_D = "把「工程」编成 apk，约 1 到 3 分钟。";
    public static volatile String MA_BUILD_BTN_INSTALL = "装这次出的包";
    public static volatile String MA_BUILD_BTN_INSTALL_D = "把刚出的 apk 装到本机，需要 Shizuku。";
    public static volatile String MA_BUILD_BTN_OPEN = "看构建日志";
    public static volatile String MA_BUILD_NO_PROJ = "还没找到构建目录：把安卓工程放进 ";
    public static volatile String MA_BUILD_HINT_LOCK = "灰色＝现在用不了。\n看下面缺什么，点一下补。";
    public static volatile String MA_BUILD_TITLE_ENV = "环境";
    public static volatile String MA_BUILD_MSG_PREP_DONE = "环境准备好了 ✓";
    public static volatile String MA_BUILD_MSG_PREP_FAIL = "环境没准备好：";
    public static volatile String MA_BUILD_MSG_GO = "开始打包。进度看日志或通知栏。";
    public static volatile String MA_BUILD_MSG_GO_FAIL = "没能开始：";
    public static volatile String MA_BUILD_MSG_RUNNING = "上一次还在跑，先看日志";
    public static volatile String MA_BUILD_DLG_T = "准备构建环境";
    public static volatile String MA_BUILD_DLG_WHY = "缺 android.jar，约 25.8MB。\n只能联网取一次，下完校验 sha256。";
    public static volatile String MA_BUILD_DLG_GO = "开始下载";
    public static volatile String MA_BUILD_DLG_LATER = "以后再说";
    public static volatile String MA_BUILD_DLG_RUN = "正在准备…";

    public static volatile String RP_BUILD_ENV_HEAD = "构建环境：";
    public static volatile String RP_BUILD_ENV_OK = "就绪（aapt2／android.jar／物料 jar 都在）\n";
    public static volatile String RP_BUILD_ENV_NO = "环境未就绪：";
    public static volatile String RP_BUILD_NEED_ENV = "缺构建环境（android.jar 25.8MB 未下载）：本工具现在**不能用**。补法：①用户在应用里点『打包 App → 一键准备环境』；②或调 build action=env 让 Reticle 自己下（官方源 dl.google.com，下完自动 sha256 校验）。";
    public static volatile String RP_BUILD_NEED_PROJ = "找不到构建目录：把一个含 AndroidManifest.xml／res／src 的目录放到 ";
    public static volatile String RP_BUILD_ENV_STARTED = "已在下载 android.jar（约 61MB 的官方包），进度见通知栏；下完 build action=check 看就绪。";

    // ═══════════ 77 号单（2026-10-16）· 工具全文（tools/list 只留一行，全文挪到这里，help tool=X 取用） ═══════════
    public static volatile String TD_PING = "回铃测试：确认 Reticle 在线（返回一句 hello）";
    public static volatile String TD_SHELL = "在你的手机上以 shell 身份执行一条命令，返回输出和退出码。exit=真实退出码；默认 30 秒没跑完就掐断进程并回 timeout=1，timeout_ms 上限 60000；stdout／stderr 都空时回 ‹空›。\n★Android 用的是 toybox，不是 GNU：多模式一律 grep -E，其余方言（find -L、sort -h、awk /i、cat -n、rev）见 help 无参页。\n★工具本身的硬限制：①单条 60 秒硬超时，更长的用 nohup sh 脚本.sh > 日志 2>&1 & 后台跑，再另发一条读结果；②别用 nohup sh -c '……' & 包一层（会被连进程组收掉，留下半成品）；③别写 cd A && CMD &——cd 会进后台子 shell、前台仍在原地，写 cd A; CMD &；④写动作互斥：长命令占着锁时后续 tap／swipe 会被拒，返回里会说还要等几秒。\n★其它常踩：settings put 常不落地（改 content insert，且值里不能带冒号）；pm install 读不到 /sdcard 上的 apk（先 cp 到 /data/local/tmp）；启动 App 用 am start -n <组件>，别用 monkey（实测会把系统方向锁定关掉）；判断某个 /sys 节点能不能用要直接按路径试读，别先 ls（目录被拒不等于单文件不可读）；拿 sysfs／proc 计数器当数据源前，先连读两次确认数字在变；diff 默认 unified 格式，判增删看行首的 ^+ 与 ^-，别看 < 与 >。"
        + "\n★会静默骗人的，空输出不等于没匹配、没找到：①unzip -Z1 回空，列 zip 条目一律用 zipinfo -1；②sed -i 没命中时退出码仍是 0，改完必须 grep 或 diff 复核；③ls 遇只含隐藏项的目录静默回空，看目录一律 ls -la；④find 的 -L 要紧跟命令、放在路径前，放到后面报 bad arg 并回空；\n"
        + "★会把自己弄死的：①pkill -f 关键字会匹配到自己那条命令行，等于自杀（exit 143 且无输出），先 ps 取 pid 再 kill pid；②toybox 的 sh 没有进程替换，<( ) 直接 syntax error，先落临时文件再 grep；③超时被叫停时已产生的输出会被吞，返回码是 -888 而不是普通超时，判死活看 ps 与日志末行；④单条返回有总量上限，超了在中间截断，大输出先写 /data/local/tmp/x.log 再 tail 读。\n"
        + "★命令跟想的不一样：①du -sk 是块占用，对账与判截断用 du -sb；②strings 默认 -n 4，会吃掉 } 与 ; 这类单字符行，要源码级文本用 -a -n 1；③cat -A 与 head -n -1 也没有；④sed 的 s 用 | 当分隔符时，模式里的 || 会被拆开，改用 # 或 @；⑤awk -v 会解释 \\n 与 \\t，模式里含反斜杠时改用 ENVIRON[] 或从文件读；⑥dumpsys 接 head 或 grep -m1 会在 stderr 留 Broken pipe，exit 仍 0，值仍可信；⑦grep 的 [] 里放多字节字符会按字节拆，写成 [。：；（）] 会命中一行标点都没有的行，查标点要 grep -o '字' | wc -l 逐字过；⑧awk 的 substr 与 index 也按字节算，拿去切中文字符串会切出半截乱码，改中文一律整串替换或按行 head／tail 拼，别按字节切。\n"
        + "★排查配方：①进程莫名消失，dumpsys activity exit-info <包名>，reason 3 低内存／10 人为或清理器／16 升级；②app_process 崩了只留一行 Aborted，真因在 logcat -b crash -d -t 60；③判下载速度至少下满 5 MB 或跑满 20 秒，同时报 size 与 time；④构建类命令不要同发，快命令同 block 只会串行，不必拆成七八次往返。";
    public static volatile String TD_SHELL_CMD = "要执行的命令，例如 id、ls /sdcard";
    public static volatile String TD_SHOT = "截取当前屏幕（系统级截图，游戏画面也不黑屏）。返回图片与保存路径。";
    public static volatile String TD_TAP = "在屏幕上点一下。x、y 用 0~1 的比例（相对屏幕宽高）：屏幕正中＝0.5,0.5。";
    public static volatile String TD_TAP_X = "横坐标比例 0~1";
    public static volatile String TD_TAP_Y = "纵坐标比例 0~1";
    public static volatile String TD_TAP_MS = "按住时长毫秒（可选，默认 60）";
    public static volatile String TD_SWIPE = "从一点滑到另一点（坐标 0~1 比例）。";
    public static volatile String TD_SWIPE_X1 = "起点横坐标 0~1";
    public static volatile String TD_SWIPE_Y1 = "起点纵坐标 0~1";
    public static volatile String TD_SWIPE_X2 = "终点横坐标 0~1";
    public static volatile String TD_SWIPE_Y2 = "终点纵坐标 0~1";
    public static volatile String TD_SWIPE_MS = "滑动时长毫秒（可选，默认 300）";
    public static volatile String TD_KEY = "按系统按键：返回(back)/主页(home)/最近任务(recents)。";
    public static volatile String TD_KEY_VALUE = "back 或 home 或 recents";
    public static volatile String TD_UI = "读取当前界面的控件（文字/描述/边界/是否可点），用于定位要点哪里；读不到会如实说明（游戏等自绘界面读不到）。";
    public static volatile String TD_CLIP = "只读剪贴板里的文字。用于验证「点复制」到底复制进去了什么（自己点、自己读）。非前台／系统限制读不到时会明说读不到，不会拿空串冒充成功。";
    public static volatile String TD_TEXTS = "把当前屏幕上的文字按行读出来，每行给文字、中心坐标、边界（像素）。不依赖控件能不能点，页面内提示（App 自己画的 TextView）也能读到；控件树里一行都没有时用离线认字兜底（src=ocr）。";
    public static volatile String TD_TEXTS_MAX = "最多返回几行，默认 400";
    public static volatile String TD_UI_MAX = "最多返回几个控件（可选，默认 120）";
    public static volatile String TD_OCR = "识别屏幕上或指定区域的文字（离线中文）；region 用 0~1 比例 x,y,w,h，可选。";
    public static volatile String TD_OCR_REGION = "区域 0~1 比例：x,y,w,h（可选，不填＝整屏）";
    public static volatile String TD_OCR_SRC = "指定图片路径（可选，默认当场截屏）；★只认工作区、运行目录下的图，别的路径（如 Android/data/<包>/）先 cp 到工作区再读";
    public static volatile String TD_INPUT = "往当前聚焦的输入框写入文字（中文也行）。输入框读不到回显时会走剪贴板粘贴，并尽量把你原来的剪贴板还原；微信这类界面可先给 x/y 让它点一下输入框。";
    public static volatile String TD_INPUT_TEXT = "要输入的文字";
    public static volatile String TD_LONGPRESS = "长按屏幕上某点（坐标 0~1 比例）。";
    public static volatile String TD_LONGPRESS_MS = "按住时长毫秒（可选，默认 800）";
    public static volatile String TD_NOTIFY = "发送/更新/清除一条手机通知（可选：实况通知）。同 id 重复发送＝更新同一条。★report=<文本>＝把汇报写进眼线那条通知的正文（不新建第二条，只回助手）。★媒体样式那条路已整体移除（2026-10-16，不再占用系统媒体通道）。";
    public static volatile String TD_NOTIFY_TITLE = "标题（默认：Reticle）";
    public static volatile String TD_NOTIFY_CONTENT = "内容文本";
    public static volatile String TD_NOTIFY_ID = "通知编号：同编号＝更新同一条（默认 9，并进常驻那条）";
    public static volatile String TD_NOTIFY_ONGOING = "1＝常驻不可划掉（默认 1）";
    public static volatile String TD_NOTIFY_CLEAR = "1＝清除该编号通知";
    public static volatile String TD_NOTIFY_ISLAND = "实况通知场景名（如 HEALTH_REGISTER；填了就走实况通知这条路）";
    public static volatile String TD_NOTIFY_OP = "实况通知操作：0 创建/1 更新/2 结束（默认 0）";
    public static volatile String TD_NOTIFY_PROMOTED = "1＝实况型通知试验（ProgressStyle）";
    public static volatile String TD_NOTIFY_PROGRESS = "实况进度 0~100（默认 60）";
    public static volatile String TD_NOTIFY_REPORT = "助手汇报文本：填了＝写进眼线那条通知的正文（不新建第二条）";
    public static volatile String TD_BUILD = "构建并安装 App（设备侧工具链，不联网）。action：check＝看环境（缺什么／从哪拿）；new＝摊一个最小 Java 工程到构建目录（可带 name=应用名 pkg=包名；已有 Gradle 工程＝拒绝覆盖）；start＝开始出包（后台跑，约 1~3 分钟）；status＝看进度／日志尾／产物（默认）；install＝把产物装到手机；help＝这段说明。★推荐工序：check → new（或已有 Gradle 工程）→ start → status → install。★构建目录＝默认 /sdcard/Reticle/工程（里面放 AndroidManifest.xml ＋ res/ ＋ src/）；也可在 /sdcard/Reticle/build.conf 写 PROJECT_DIR= 指走。";
    public static volatile String TD_BUILD_ACTION = "check / start / status / install / help（默认 status）";
    public static volatile String TD_BUZZ = "震动提醒：使手机震动一次，表示「有消息找你」。仅震动——不发声、不弹出通知、不点亮屏幕。";
    public static volatile String TD_BUZZ_MS = "震动时长毫秒（可选，默认 300；上限 10000）";
    public static volatile String TD_BUZZ_DRY = "dry：1＝只验通路、不震动（自检／健康巡检用；默认 0＝真震）";
    public static volatile String TD_STATUS = "一句话报状态，也用来确认在线：纯本地读取，不碰系统权限。第一行是版本与「宿主：<包名>」——三个包同一份源码，先看它确认连的是哪个包（岛包功能更多，行为会不一样）。其余报三件套（无障碍在册＋连接态／所有文件访问／自检结论）、看门狗累计救回次数与最近时间、前台包名、MCP 端口、日志尾几行。只想看自检可以直接 GET /selfcheck，免鉴权、不用带令牌。";
    public static volatile String TD_HELP = "help 是索引，不是教程（只回助手，界面上不显示）\n· 不带参数＝疑难杂症：症状 → 怎么办，工具出错先看这里\n· tool=<名字>＝那一个工具的全文：说明、参数、例子\n· tool=guide＝目录地图与几条底色约定\n· 工具名与一句话用途看 tools/list；工具失败时回话末尾会带 help tool=<名>";
    public static volatile String TD_ACTTEST = "动作类自测靶：开 Reticle 自己的小窗口，依次试 tap／长按／输入／滑动／返回并回报每步结果（会短暂占用前台，只在需要自测动作时用）。";
    public static volatile String TD_DOWNLOAD = "下载一个文件到手机（不用开浏览器，也不依赖 Shizuku）。\n· mode=block 等完成（默认），mode=stream 立刻回 id；大文件用 stream，别让客户端等到超时\n· 忘了 id：空手调一次 action=download（不带 url 也不带 id）＝ 列最近任务，进行中的在前\n· parts=1~16 分片，源站不支持 Range 或大小未知会退回单片\n· stall_sec／slow_sec 是监控：block 到点返回、stream 到点发通知；触发后下载不停\n· 只能存到 Reticle 的 dl 目录或 /sdcard/Download（别的目录写不进去，会当面回人话）\n· 要落别处（如 /data/local/tmp）就先下到 Download，再用 shell 的 mv 搬\n★在 App 界面里直接调它必须放子线程，MCP 侧天然在子线程，不用管。";
    public static volatile String TD_DOWNLOAD_URL = "下载地址（http/https 完整网址）";
    public static volatile String TD_DOWNLOAD_DIR = "存到哪个目录（可选，默认 Reticle 的 dl 目录；只允许 Reticle 的 dl 目录、/sdcard/Download）";
    public static volatile String TD_DOWNLOAD_NAME = "存成什么文件名（可选，默认取网址最后一段）";
    public static volatile String TD_DOWNLOAD_SHA = "sha256 校验值（可选）：下完不一致会明确报错";
    public static volatile String TD_DOWNLOAD_HEADERS = "自定义请求头（可选，防盗链站用）：如 {\"Referer\":\"https://…\"}，或「Referer: https://…」一行一条";
    public static volatile String TD_DOWNLOAD_UNZIP = "unzip：1＝下完顺带解包到同名文件夹（默认 0）";
    public static volatile String TD_DOWNLOAD_FORCE = "force：1＝覆盖同名文件、突破 2GB 上限（默认 0）";
    public static volatile String TD_DOWNLOAD_STATUS = "查下载进度：给 id 报那一条（进度／速度／已下与总量／完成路径＋sha256）；不给 id 就列出最近的下载任务。";
    public static volatile String TD_DOWNLOAD_STATUS_ID = "任务 id（download 起任务时给的那个；可选）";
    public static volatile String TD_HELP_TOOL = "工具名（可选）：填了＝只回这一个工具的全文；不填＝回疑难杂症";
    public static volatile String TD_TAP_TEXT = "按文字/描述/ID 找控件并点它：会自己往上找可点的祖先，用控件级点击（不靠坐标）。界面没有控件树（微信、游戏等自绘界面）会自动改用截图认字兜底点中心。找不到就报人话，绝不乱点。★别盲信节点的 bounds（应用可能报怪值），能控件级点就控件级点。";
    public static volatile String TD_TAP_TEXT_TEXT = "要点的文字（默认包含匹配；exact=1 则完全相等）";
    public static volatile String TD_TAP_TEXT_DESC = "按控件描述 content-desc 找";
    public static volatile String TD_TAP_TEXT_ID = "按控件 ID 找（可只写后半段，如 send_btn）";
    public static volatile String TD_TAP_TEXT_INDEX = "匹配到多个时点第几个（默认 0＝第一个）";
    public static volatile String TD_TAP_TEXT_TIMEOUT = "找不到就等，最多等多少毫秒（默认 1500）";
    public static volatile String TD_TAP_TEXT_DURATION = "按住时长毫秒（默认 80）";
    public static volatile String TD_TAP_TEXT_EXACT = "1＝文字完全相等（默认包含匹配）";
    public static volatile String TD_TAP_TEXT_EXPECT = "点完等这段文字出现，出现了即算点中";
    public static volatile String TD_TAP_TEXT_EXPECT_PKG = "先确认前台是这个包名，不是就拒绝动手（防点错应用）";
    public static volatile String TD_TAP_TEXT_OCR = "0＝关掉截图认字兜底（默认开）";
    public static volatile String TD_TAP_TEXT_WAIT = "点完最多等多少毫秒看反应（默认 900）";
    public static volatile String TD_WAIT_TEXT = "等某段文字出现或消失（先读控件树，读不到就截图认字）。用它代替「sleep+反复截图」。";
    public static volatile String TD_WAIT_TEXT_TEXT = "等的文字";
    public static volatile String TD_WAIT_TEXT_STATE = "appear（默认，等出现）/ disappear（等消失）";
    public static volatile String TD_WAIT_TEXT_TIMEOUT = "最多等多少毫秒（默认 5000）";
    public static volatile String TD_WAIT_STABLE = "等画面稳定：控件树连续若干毫秒没变化就返回（默认 600ms）。点完/滑完用它等页面停下来，不用猜 sleep。";
    public static volatile String TD_WAIT_STABLE_QUIET = "连续多少毫秒没变化算稳定（默认 600）";
    public static volatile String TD_WAIT_STABLE_TIMEOUT = "最多等多少毫秒（默认 5000）";
    public static volatile String TD_SCROLL = "滚动列表/页面：只走屏幕中段，自动避开底部手势区与边缘返回区；可先校验前台包名。direction＝down（默认，往下看后面的内容）/up/left/right。";
    public static volatile String TD_SCROLL_DIR = "down（默认）/ up / left / right";
    public static volatile String TD_SCROLL_DIST = "滚动距离，屏幕比例 0.05~0.6（默认 0.5）";
    public static volatile String TD_SCROLL_PKG = "先确认前台是这个包名，不是就拒绝";
    public static volatile String TD_INPUT_X = "先点这个位置（可选，屏幕比例 0~1）——微信这类没有可读输入框的界面，用它先聚焦";
    public static volatile String TD_INPUT_Y = "先点这个位置的纵坐标（可选，0~1）";
    public static volatile String TD_INPUT_PKG = "先确认前台是这个包名，不是就拒绝";
    public static volatile String TD_PASTE = "剪贴板直贴：把内容写进剪贴板，再贴到当前输入框（治微信这类「不支持无障碍输入」的应用）。会先找聚焦输入框；页面上没有可读输入框时用 x/y 先点一下。贴完读回校验。★内部按 ①控件级粘贴 ②长按输入框点「粘贴」菜单 ③按键 279 依次试；界面慢时可能两通道各贴一次——贴重要内容后请用 ui／ocr 读回确认。★原来的剪贴板内容读不到（系统不让后台应用读），restore 多数情况下还原不了。";
    public static volatile String TD_PASTE_TEXT = "要贴进去的文字";
    public static volatile String TD_PASTE_X = "先点这个位置（可选，屏幕比例 0~1）：没有可读输入框的界面（微信）用它先聚焦";
    public static volatile String TD_PASTE_Y = "先点这个位置的纵坐标（可选，0~1）";
    public static volatile String TD_PASTE_RESTORE = "restore：1（默认）＝贴完还原你原来的剪贴板；0＝把这次的内容留在剪贴板";
    public static volatile String TD_PASTE_PKG = "先确认前台是这个包名，不是就拒绝";
    public static volatile String TD_SCROLL_TO_TEXT = "滚着找目标：边滚边找（控件树优先，读不到树就截图认字），找到就告诉你在第几屏、要不要顺手点（tap=1）。滚到尽头/滚满上限/超时都如实回报，绝不在没找到时乱点。命中里有长副标题这类不可点的，会优先挑可见且能点的那一个，返回里 picked 是实际用的第几个匹配。";
    public static volatile String TD_SCROLLTO_TEXT = "要找的文字（默认包含匹配）";
    public static volatile String TD_SCROLLTO_DESC = "按控件描述 content-desc 找（可选）";
    public static volatile String TD_SCROLLTO_ID = "按控件 ID 找（可选）";
    public static volatile String TD_SCROLLTO_EXACT = "1＝文字完全相等（默认包含匹配）";
    public static volatile String TD_SCROLLTO_INDEX = "匹配到多个时点第几个（默认 0＝第一个）";
    public static volatile String TD_SCROLLTO_DIR = "往哪边找：down（默认，往下翻）/ up";
    public static volatile String TD_SCROLLTO_MAX = "最多滚几屏（默认 10，上限 40）";
    public static volatile String TD_SCROLLTO_TIMEOUT = "最多花多少毫秒（默认 12000）";
    public static volatile String TD_SCROLLTO_TAP = "tap：1＝找到就用 tap_text 点它（点完验货）；默认 0＝只找到、不点";
    public static volatile String TD_SCROLLTO_PKG = "先确认前台是这个包名，不是就拒绝";
    public static volatile String TD_DO_CHAIN = "批量动作：一次提交多步，设备端连着执行，省来回。每步各带自己的后置条件（expect）：动作做完就等它出现，等不到＝当场停在那一步，并回「第几步、什么命令、当时屏幕现状」。★界面一变就退回单步（这工具不是「界面不可预测也硬批量」）。";
    public static volatile String TD_DO_CHAIN_STEPS = "步骤数组，每步一个对象：{\"act\":\"tap_text\",\"text\":\"发送\",\"expect\":\"已发送\",\"timeout_ms\":3000}。act＝动作名（tap/tap_text/input/paste/longpress/swipe/key/scroll/wait_text/wait_stable/ui/ocr/shot），act 之外的字段原样当该动作的参数；expect＝本步后置条件（可选）；timeout_ms＝等 expect 的上限（默认 5000）";
    public static volatile String TD_DO_CHAIN_STOP = "stop_on_error：1（默认）＝任一步失败或 expect 超时就停；0＝失败也继续往下走（每步结果都记在 detail 里）";
    public static volatile String TD_DO_CHAIN_OBSERVE = "observe：在第 N 步（1 起算）之后把当时的屏幕现状（前台包名＋可见文字）一并回给你；0＝不额外回";
    public static volatile String TD_WINDOWS = "列出当前无障碍看得见的窗口（类型/包名/边界/是否整屏/是否活动），用来查分屏·小窗·悬浮窗——也是分屏下坐标排查的探针。split=1 表示当前可能是分屏/多窗口。★多窗口时 ui 只给「有焦点的那个窗口」的节点：要操作另一个窗口，先点它一下，或用 tap_text 的认字兜底。";
    // ═══════════ 77 号单（2026-10-16）· 起项目 ＋ 自解释 ＋ 瘦身 ═══════════
    /** 工程目录＝写进 build 描述（陌生 AI 不必翻现场就知道往哪儿放手写工程）。 */
    public static volatile String TL_BUILD_WHERE = "构建目录默认 /sdcard/Reticle/工程，也可在 /sdcard/Reticle/build.conf 写 PROJECT_DIR 指走";
    /** help 不带参数时先说的话（面向陌生用户：这机器怎么用、要干嘛先看哪）。 */
    public static volatile String HP_NOTE_LINE = "· 每个工具都有 note 参数，可省：写了就显示在通知与岛上，用用户对话的语言写短；不写则显示工具名与动作。用户可在高级页关掉。\n";
    public static volatile String HP_FIRST = "你该先知道的几件事：\n"
        + "· 你在一台真手机上：tap／swipe／input 都是真动手。动手前先用 ui（控件树）或 ocr（认字）看清屏幕，别盲点。\n"
        + "· 坐标一律 0~1 比例（正中＝0.5,0.5）；按文字找东西优先用 tap_text。\n"
        + "· 眼睛：ui → ocr → shot（自己看图）；手：shell 跑命令，download 取网络文件。\n"
        + "· 要在这台手机上做个 App：gradle download=1 装构建机器，再照工程里的 README.md 用 bin/run 出包，最后 install 装机。\n"
        + "· 每个工具的全文：help tool=<名字>。\n"
        + "· shell 默认 30 秒超时（可带 timeout_ms，上限 60 秒）；长任务用 nohup 后台跑。\n"
        + "· 探针：前台包看 status；功耗走 BatteryManager；手电筒看 dumpsys media.camera 的 Active Camera Clients（无开关状态字段）。\n";
    public static volatile String RP_ST_HOST = "宿主：";
    public static volatile String RP_ST_PID = "｜pid＝";
    public static volatile String RP_INST_SHELL_OK = "已用 shell 装好：";
    public static volatile String RP_INST_SHELL_TAIL = "\n 安装在系统界面里完成，要不要确认、怎么验证看机型和 ROM；\n装 Reticle 会断几秒";
    public static volatile String RP_INST_SHELL_TAIL_OTHER = "\n装在系统界面里完成，要不要确认、怎么验证看机型和 ROM";
    public static volatile String RP_INST_FALLBACK = "已发起安装，安装在系统界面里完成。\n要不要确认、怎么验证看机型和 ROM；\n一直没看到安装页，多半是后台启动被拦，把 build.conf 的 INSTALL_MODE 写成 shell 再试。";

    public static volatile String RP_INST_NEVER = "以前没装过";
    public static volatile String RP_INST_STAMP = "系统记录：%s 安装时间 %s → %s，版本 %s\n";
    public static volatile String RP_INST_NOCHANGE = "系统记录：%s 安装时间没动（还是 %s），这次没落地\n";
    public static volatile String RP_INST_HEAD = "目标 %s｜手机上是 %s\n";
    public static volatile String RP_INST_SAME = "已装 %s";
    public static volatile String RP_INST_STILL = "装包命令回了 %s，但当前仍是 %s——可能被拦，或还没生效";
    public static volatile String RP_INST_UNKNOWN = "读不到版本";
    public static volatile String RP_INST_NONE = "没找到可装的 apk。\n手工链产物目录没有，给的工程目录下也没有 build/outputs/apk。\n下一步，给 apk=完整路径，或先 build action=start 出包";
    public static volatile String RP_INST_FROM = "要装的是 %s（%s）\n";
    public static volatile String RP_INST_HEAD_OTHER = "要装 %s，版本 %s｜这台机上 %s\n";
    public static volatile String RP_INST_NOTINST = "没装过";
    public static volatile String RP_INST_DIAG = "\n需要的包：%s｜实测前台：%s｜pid＝%d\n旁路：cp %s /data/local/tmp/x.apk && pm install -r -t --user 0 /data/local/tmp/x.apk";
    public static volatile String RP_INST_NOTE_T = "正在安装";

    public static volatile String RP_BUILD_MOVED_INSTALL = "装包已独立成 install 工具，build 不再认 action=install。\n改法：工具名写 install，参数 apk（完整路径）与 dir（构建目录）照旧";
    public static volatile String RP_INST_NOTE_C = "%s｜请在系统界面确认";
    public static volatile String RP_SHELL_INSTALL_DENY = "shell 安装已被拦下：装包请用 install 工具。\n应急（安装器故障）：在 build.conf 写 ALLOW_SHELL_INSTALL=1 再试。";
    public static volatile String RP_SHELL_INSTALL_BYPASS = "\n（旁路安装：ALLOW_SHELL_INSTALL=1 已放行）";
    /** help tool=build 的推荐工序。 */
    public static volatile String HP_BUILD_FLOW = "推荐工序：check（看环境）→ new（摊目录；已有 Gradle 工程就跳过）→ start（出包）→ status（看进度／产物）→ install（装到手机）。\n";
    public static volatile String RP_BUILD_NEXT_RUN = "→ 还在跑：等它完，再 build action=status。\n";
    public static volatile String RP_BUILD_NEXT_APK = "→ 下一步：用 install 工具装到手机；装完点桌面图标或 am start 打开。\n";
    public static volatile String RP_BUILD_NEXT_NEW = "→ 下一步：build action=start 出包（1~3 分钟）；还没有构建目录就先 build action=new name=<应用名> pkg=<包名> 摊一个最小 Java 工程。\n";
    public static volatile String RP_BUILD_NOTRUN = "构建：没在跑";
    /** 77.5 号单（2026-10-17）：工程来历 ＋ 两条路；★不再播报上一轮构建状态。 */
    public static volatile String RP_BUILD_ROOT = "构建目录：";
    public static volatile String RP_BUILD_PROJ_ROADS = "↳ 两条路：①改它＝直接改上面这个构建目录（改完 build action=start 出包）；②换目录＝在 /sdcard/Reticle/build.conf 写一行 PROJECT_DIR=<你的构建目录>，这个构建目录原样留着、不覆盖。\n";
    public static volatile String RP_BUILD_PROJ_NONE = "还没有构建目录（默认位置 %s；也可在 /sdcard/Reticle/build.conf 写 PROJECT_DIR= 指到别处）\n ↳ 下一步：build action=new name=<应用名> pkg=<包名> 摊一个最小 Java 工程，再 build action=start。\n";
    // ═══════════ 77.6 号单（2026-10-17）· 工具可靠性收口：结构化失败 ＋ 指路 ═══════════
    /** 后置条件（expect）没等到：说清"没验到"，并给下一步。 */
    public static volatile String RP_TT_EXPECT_FAIL = "点下去了，但『%s』一直没出现（画面没走到那一步）——算没做成";
    /** 写盘失败（目录不可写／被换成同名文件）——不许报成"已截图"／"已认字"。 */
    public static volatile String RP_SHOT_WRITE_FAIL = "截图拍到了，但写盘失败（目标目录不可写或不是目录）：";
    public static volatile String RP_OCR_WRITE_FAIL = "认字算完了，但结果写盘失败（目标目录不可写或不是目录）：";
    /** 失败原因 → 下一步（返回是给 AI 读的：素、给下一步）。 */
    public static volatile String RP_REASON_NOT_FOUND = "（下一步：ui 看控件树／shot 自己看图，再换文字或 desc 找）";
    public static volatile String RP_REASON_EXPECT = "（下一步：先 wait_text 等目标出现，或 ui／shot 看现在到哪一步）";
    public static volatile String RP_REASON_PKG = "（下一步：确认前台包名——status 看「前台包」，或用 windows 看窗口）";
    public static volatile String RP_REASON_WRITE = "（下一步：把目标目录恢复成目录——清目录要「清内容留目录」）";
    /** 裸动作（tap／swipe／key／longpress）的 expect_pkg 参数说明（共用一处）。 */
    public static volatile String TL_ACT_PKG = "前台校验，不是这个包名就拒绝动手，可选";
    /** 每个工具短描述末尾的指路（tools/list 素化：一行一个，不展开全文）。 */
    public static volatile String HP_TOOL_SUFFIX = "\n细节 help:%s";
    /** help 无参：目录地图（东西都在，只指路；不写长）。 */
    public static volatile String HP_MAP = "东西都在哪（目录地图）：\n"
        + "· 构建目录／产物：构建目录＝/sdcard/Reticle/工程（build.conf 的 PROJECT_DIR= 可指走）；出包产物＝/sdcard/Reticle/out/。\n"
        + "· 构建日志：/sdcard/Reticle/build/last-build.log（8 阶段＋签名指纹＋产物 sha256）。\n"
        + "· 四个日志：/sdcard/Reticle/logs/——audit-YYYYMMDD.log（每次工具调用一行，含 ok／err 与原因）、notifier.log、mascot.log、service.log。\n"
        + "· 截图／认字／下载：/sdcard/Reticle/shots/、/sdcard/Reticle/ocr/、/sdcard/Reticle/dl/。\n"
        + "· 素材与外观：/sdcard/Reticle/外观/（用户自己的图标与形象，别动）、tpl/（模板）、chain/（链结果）、loop/（循环截图）。\n"
        + "· 参数名三套但同义：ms（tap／swipe／longpress）＝duration（input／tap_text）＝毫秒；新增参数一律叫 timeout_ms。\n"
        + "· 单个工具全文：help tool=<名字>。\n";
    /** scroll_to_text 找到了、但点它那一步没成（含内嵌 expect 未满足）。 */
    public static volatile String RP_SCROLLTO_TAPFAIL = "找到了，但点它这一步没成（或点后要等的字没等到）——算没做成";

    // ═══════════ 79 号单（2026-10-17）· 检查更新（第一次主动联网：说清"会联网、多久一次、发什么、怎么关"） ═══════════
    public static volatile String UPD_SEC = "更新";
    public static volatile String UPD_SW_T = "检查更新";
    public static volatile String UPD_SW_D = "开＝进前台问一次新版。\n匿名请求，最少隔 10 分钟。\n关＝不联网。";
    public static volatile String UPD_NOW_T = "立即检查";
    public static volatile String UPD_NOW_D = "现在检查一次，不受 10 分钟限制。";
    public static volatile String UPD_STATE_FMT = "上次检查：%s · 上次提示的版本：%s";
    public static volatile String UPD_STATE_NEVER = "还没检查过";
    public static volatile String UPD_STATE_NOBUB = "无";
    public static volatile String UPD_STATE_CHECKING = "正在检查…";
    public static volatile String UPD_STATE_FAIL = "刚才没连上，下次再试。";
    public static volatile String UPD_MSG_UP_TO_DATE_FMT = "已是最新版本（本机 v%s）";
    public static volatile String UPD_NEW_T_FMT = "发现新版本 v%s";
    public static volatile String UPD_NEW_D_FMT = "当前 v%s · 点这里下载（约 %s）";
    public static volatile String UPD_NEW_D_NOSIZE_FMT = "当前 v%s · 点这里下载";
    public static volatile String UPD_DL_FMT = "正在下载 %d%%，%s（共 %s）";
    public static volatile String UPD_VERIFY = "下载完成，正在核对文件…";
    public static volatile String UPD_READY = "下载完成，点这里安装。";
    public static volatile String UPD_BAD_CHECK = "下载的文件不完整，已删除";
    public static volatile String UPD_NEED_PERM = "先允许 Reticle 安装应用。";
    public static volatile String UPD_BUBBLE_FMT = "Reticle 出了新版本 v%s";
    public static volatile String UPD_ALREADY = "已是最新，不用更新";
    public static volatile String UPD_MSG_ON = "已开启。进前台问一次，隔 10 分钟。";
    public static volatile String UPD_MSG_OFF = "已关闭：不再联网检查，也不会自动下载";
    public static volatile String UPD_API_T = "更新源";
    public static volatile String UPD_API_D_FMT = "当前：%s\n只换检查地址\n下载地址取自 JSON";
    public static volatile String UPD_API_DLG_T = "更新源地址";
    public static volatile String UPD_API_DLG_A = "填完整网址，一般以 /releases/latest 结尾。";
    public static volatile String UPD_API_SET = "已改，下次检查就用这个地址";
    public static volatile String UPD_API_BAD = "要填 http:// 或 https:// 开头的网址。";
    public static volatile String UPD_DL_START = "正在下载…";
    public static volatile String UPD_BODY_EMPTY = "这次没有写说明";
    public static volatile String UPD_PLAIN_T = "更新说明";
    public static volatile String UPD_DL_PCT_FMT = "已完成 %d%%";
    public static volatile String UPD_DL_SPD_FMT = "速度 %s";
    public static volatile String UPD_DL_ETA_FMT = "还剩约 %s";
    public static volatile String UPD_ETA_UNKNOWN = "还在算";
    // ── 79 号单返工（2026-10-17 用户验收反馈）──
    public static volatile String UPD_DLG_T_FMT = "有新版本 v%s";
    public static volatile String UPD_DLG_MSG_FMT = "本机 v%s，约 %s";
    public static volatile String UPD_DLG_MSG_NOSIZE_FMT = "本机 v%s";
    public static volatile String UPD_DLG_LATER = "不再提示";
    public static volatile String UPD_DLG_NOW = "立即更新";
    public static volatile String UPD_LAST_FMT = "上次检查：%s";
    public static volatile String UPD_SEEN_FMT = "上次提示的版本：%s";
    public static volatile String UPD_TAG_FMT = "上次检查 %s";
    public static volatile String UPD_TAG_NEVER = "还没检查";
    public static volatile String UPD_CLR_T = "清除更新记录";
    public static volatile String UPD_CLR_D = "清空检查时间和提示版本，开关不动。";
    public static volatile String UPD_CLR_OK = "已清除更新记录";
    // 96 号单：更新栏固定地址＋复制、下载中说话
    public static volatile String UPD_ADDR_VER_FMT = "本机 v%s · 线上 v%s";
    public static volatile String UPD_ADDR_NONE_FMT = "本机 v%s · 没查到新版";
    public static volatile String UPD_COPY_T = "复制 GitHub 下载地址";
    public static volatile String UPD_COPY_OK = "已复制，粘到浏览器就能下";
    public static volatile String UPD_COPY_FAIL = "没复制上，再点一次";
    public static volatile String UPD_COPY_NONE = "现在还没有下载地址";
    public static volatile String UPD_INAPP_WARN = "不建议走应用内下载，如若速度很慢或无法下载，请复制链接自行前往 GitHub";
    public static volatile String UPD_MSG_DL_WAIT = "正在下载，先等它下完";
    // 配置页折叠块（母标题右侧的状态小字）
    public static volatile String CF_FOLD_WD = "无障碍与自启";
    public static volatile String CF_FOLD_PORT_FMT = "端口 ";
    public static volatile String CF_FOLD_ON = "已开";
    public static volatile String CF_FOLD_OFF = "已关";
    public static volatile String CF_FOLD_NIGHT = "深色";
    public static volatile String CF_FOLD_BLACK = " · 极夜";
    public static volatile String CF_FOLD_LIGHT = "浅色";
    // ★93.5：八个折叠分组的副标题（人话、≤20 字、不带技术词）
    public static volatile String CF_FOLD_SUB_TOKEN = "改端口或换令牌，改完要重连客户端";
    public static volatile String CF_FOLD_SUB_MASCOT = "显示与换图、极简模式、让位名单";
    public static volatile String CF_FOLD_SUB_WD = "掉线后自动把无障碍接回来";
    public static volatile String CF_FOLD_SUB_LOOK = "主题、极夜与导航条样式";
    public static volatile String CF_FOLD_SUB_UPD = "看有没有新版、读公告";

    // ★131（2026-10-22）· 原子岛小工具（空闲 30 秒后岛上显示什么）
    public static volatile String CF_SEC_WIDGET = "原子岛小工具";
    public static volatile String CF_WIDGET_MODE_T = "空闲显示";
    public static volatile String CF_WIDGET_MODE_OFF = "黑胶囊";
    public static volatile String CF_WIDGET_MODE_POWER = "功耗";
    public static volatile String CF_WIDGET_MODE_TEXT = "文字轮播";
    public static volatile String CF_WIDGET_POWER_D = "每 1 秒刷新；充电为正、放电为负，保留一位小数";
    public static volatile String CF_WIDGET_TEXT_D = "两段文字轮流显示，每段 20 秒";
    public static volatile String CF_WIDGET_SEG_A = "第一段文字";
    public static volatile String CF_WIDGET_SEG_B = "第二段文字";
    public static volatile String CF_WIDGET_UNSET = "未设置（点这里填）";
    public static volatile String CF_WIDGET_DLG_ASK = "留空表示这一段不显示";
    public static volatile String CF_WIDGET_SUB = "空闲时岛上显示什么";
    public static volatile String CF_WIDGET_LEAD = "空闲 5 秒后启用；有 notify 通知时会让位 15 秒";
    public static volatile String CF_WIDGET_OFF_D = "只剩一块空胶囊";

    // ★141（2026-10-24）· 新工具：CPU／CPU 温度／GPU／可用内存／倒计时
    public static volatile String LV_CPU_T = "CPU 使用率";
    public static volatile String LV_CPU_D = "读 /proc/stat 算出来的真值；拿不到时退化为频率估算（数字前有 ~）";
    public static volatile String LV_CTEMP_T = "CPU 温度";
    public static volatile String LV_CTEMP_D = "取各 CPU 核温度里最高的；已排除 105℃ 那几个阈值常量";
    public static volatile String LV_GPU_T = "GPU 使用率";
    public static volatile String LV_GPU_D = "读 kgsl 的 busy/total；这台机器读不到 GPU 频率";
    public static volatile String LV_MEM_T = "可用内存";
    public static volatile String LV_MEM_D = "MemAvailable，保留一位小数";
    public static volatile String LV_TICK_T = "工具刷新间隔";
    public static volatile String LV_TICK_D = "CPU／温度／GPU／内存共用；机器上最短 0.5 秒";
    public static volatile String LV_CD_T = "倒计时 / 纪念日";
    public static volatile String LV_CD_D = "多件事轮流显示";
    public static volatile String LV_CD_BODY_T = "倒计时内容";
    public static volatile String LV_CD_BODY_D = "一行一条：名称|日期。写 2027-02-06 是一次性，写 02-06 是每年重复";
    public static volatile String LV_CD_BODY_ASK = "例：生日|02-06　见面|2027-02-06";
    public static volatile String LV_CD_N_T = "倒计时条数";
    public static volatile String LV_CD_N_D = "个";
    public static volatile String LV_CD_SEC_T = "条数间轮播间隔";
    public static volatile String LV_CD_SEC_D = "秒；一条换到下一条";

    // ★139（2026-10-23）· 安卓实况通知（V2）：总开关＋分层选项＋多工具轮询
    public static volatile String LV_SEC_TITLE = "安卓实况通知";
    public static volatile String LV_SEC_SUB = "空闲与工具展示";
    public static volatile String LV_LEAD = "总开关关掉＝收回当前通知，之后一切都不走实况";
    public static volatile String LV_SET_ON = "已开启实况通知";
    public static volatile String LV_SET_OFF = "已关闭实况通知，并收回当前岛";
    public static volatile String LV_KEEP_T = "助手空闲后实况通知是否继续展示";
    public static volatile String LV_KEEP_D = "关掉＝最后一条消息显示一会儿就收回";
    public static volatile String LV_LAST_T = "助手空闲后最后一条消息的持续时间";
    public static volatile String LV_LAST_D = "秒；只在上一项关闭时生效";
    public static volatile String LV_BLACK_T = "是否以完全黑色胶囊形式继续展示";
    public static volatile String LV_BLACK_D = "只留一块空胶囊，不显示工具内容";
    public static volatile String LV_IDLE_T = "助手空闲后切换为工具显示时间";
    public static volatile String LV_IDLE_D = "秒；最后一次动作后多久切到工具";
    public static volatile String LV_ROT_T = "工具显示间轮询时间";
    public static volatile String LV_ROT_D = "秒；一个工具显示多久后换下一个";
    public static volatile String LV_RAND_T = "是否启用随机展示";
    public static volatile String LV_RAND_D = "开＝随机换下一个；关＝按列表顺序";
    public static volatile String LV_NEED2 = "至少增添两个工具显示";
    public static volatile String LV_POWER_T = "功耗";
    public static volatile String LV_POWER_D = "电压×电流；充电为正、放电为负";
    public static volatile String LV_POWER_SEC_T = "更新间隔";
    public static volatile String LV_POWER_SEC_D = "秒；最短 0.5";
    public static volatile String LV_TEXT_T = "自定义文字轮播";
    public static volatile String LV_TEXT_D = "自己写的几句话";
    public static volatile String LV_TEXT_BODY_T = "自定义文字内容";
    public static volatile String LV_TEXT_BODY_D = "一行一条；“条数”决定取前几条";
    public static volatile String LV_TEXT_N_T = "自定义文字条数";
    public static volatile String LV_TEXT_N_D = "个";
    public static volatile String LV_TEXT_SEC_T = "条数间轮播间隔";
    public static volatile String LV_TEXT_SEC_D = "秒；一条换到下一条";
    public static volatile String LV_TEXT_RAND_T = "随机插入整体轮询";
    public static volatile String LV_TEXT_RAND_D = "每条文字各占一个时隙；至少两个工具才可用";
    public static volatile String LV_SEC_UNIT = " 秒";
    public static volatile String LV_OFF = "已关";
    public static volatile String LV_ON = "已开";
    public static volatile String CF_WIDGET_TEXTS_T = "文字段";
    public static volatile String CF_WIDGET_TEXTS_ASK = "每行一段，按行序轮流显示";
    public static volatile String CF_WIDGET_SEC_T = "每段秒数";
    public static volatile String CF_WIDGET_SEC_ASK = "给个正整数，单位秒";

    // ═════════ M1 表格数据面（2026-11-08）：sheet 工具文案 ═════════
    public static volatile String TL_SHEET = "读 xlsx 与 csv 表格，info 看画像，read 按区域取数，query 用 SQL 聚合与统计，export 把结果导成 xlsx 或 csv，preview 把结果画成 PDF，find 找文件，不用解压也不把全表搬进上下文；csv 只有一张表，sheet 参数别传；表内小标题行会被当成数据，聚合前自己过滤";
    public static volatile String TL_SHEET_ACTION = "动作，info 看工作簿画像，read 按区域读成 TSV，query 用 SQL 查与聚合，export 把结果导成 xlsx 或 csv，preview 把结果画成 PDF，find 按文件名找表格";
    public static volatile String TL_SHEET_PATH = "表格文件路径；只给文件名时按序去 Download/WeiXin、Download、Documents、运行目录、工作目录找";
    public static volatile String TL_SHEET_SHEET = "工作表名，1 起的序号或名字片段";
    public static volatile String TL_SHEET_RANGE = "区间写法，例如 A1:AF30";
    public static volatile String TL_SHEET_NAME = "文件名片段，可用星号通配，如 *2610月*，只在下载与文档目录里找";
    public static volatile String TL_SHEET_MAX_ROWS = "最多回多少行";
    public static volatile String TL_SHEET_HEADER_ROW = "表头在第几行，1 起";
    public static volatile String TL_SHEET_SKIP_HIDDEN = "1＝跳过隐藏行";
    public static volatile String TL_SHEET_FORMAT = "导出格式，xlsx 或 csv";
    public static volatile String TL_SHEET_OUT = "导出到哪个文件";
    public static volatile String TL_SHEET_MAX_COLS = "最多回多少列";

    public static volatile String TD_SHEET = "xlsx 与 csv 都走这一条。info 返回工作簿画像，含每个表的行列数、隐藏行、合并数、公式数，以及选中表的列类型与前 8 行原始网格。read 按 range 取一段成 TSV，行号在最左，列字母在首行。find 只在下载与文档目录里按文件名找，支持星号通配。日期按单元格格式判断，不按内容猜；金额保留原始数值，不做币种格式化；公式只信缓存值，没有缓存就显示公式原文并标不可计算。不认 xls 与 ods，先用 WPS 另存为 xlsx。别用 read 一次要全表，按 range 分次取，默认只给 200 行。action 可省略，省了按 info 处理。query 把整表导进 SQLite 再查，表名固定 t1，列是 c1 到 cN，表头文字只存在返回的列映射里；数值列另给 cN_v 原始数值与 cN_c 整数分，金额求和一定用 cN_c 再除 100，避开双精度误差。只放一条 SELECT 或 WITH，禁写、禁 ATTACH 与 PRAGMA，默认只回 200 行。同一个文件第二次查走缓存，不重导。export 与 preview 吃同一个 sql 或 range：给 sql 走 SQLite，给 range 就按区域取并把区域首行当表头。export 写 xlsx 或 csv 到运行目录 out 下，数值写成真数字，带表头底色、细边框、冻结首行与自动筛选，默认最多 5000 行。preview 只把结果前 200 行前 8 列画成 A4 PDF，列多或行多会明说，要全量请用 export。csv 只有一张表，sheet 参数对 csv 别传（传了按第 1 个处理、不报错，容易误以为换了表）。表中间的小标题行与合计行会被当成正常数据行，聚合前用 WHERE 按列值或行号排除，否则求和会多出一行。";;
    public static volatile String TD_SEE = "看屏幕，五种看法由 action 选\n"
        + "· shot 截图，系统级，游戏画面也不黑屏，回一张图\n"
        + "· ocr 离线中文认字，region 圈 0~1 区域，src 指图片，不填就当场截屏\n"
        + "· ui 读控件树，列式：keys 给列序，rows 每行一个节点，尾部默认值省略、读时按 keys 补；空值一律 0\n"
        + "  列序：c 类名短码（对照 cls）、b 屏内像素矩形 [l,t,r,b]、t 文字、clk 1 可点、ck 可点祖先行号（1 起）、d 描述、id 资源名、off 1 完全屏外、scr 1 可滚、dis 1 禁用\n"
        + "  点某行用 b 的中心：x=(b0+b2)/2/screen0，y=(b1+b3)/2/screen1；max 限条数\n"
        + "· texts 整屏文字按行列出：t 文字＋b 矩形（中心自算），不依赖能不能点，控件树读不到时用它\n"
        + "· windows 列可见窗口，含分屏、小窗、悬浮窗\n"
        + "例子：{\"action\":\"shot\"}｜{\"action\":\"ui\"}｜{\"action\":\"ocr\",\"region\":[0,0,0.5,0.5]}";
    public static volatile String TD_FILE = "文件三件事，各走各的\n· download：任意 url 下文件，只能落 dl 目录或 /sdcard/Download；只给 id 是查进度；什么都不给是列最近任务\n· 表格只认 xlsx、xlsm、csv：info 画像｜read 取区间｜query 跑 SQL｜export 转 xlsx 或 csv｜preview 把表排成 PDF｜find 按名找表\n· xls 与 et 读不了，先另存 xlsx；ods 同理\n· 别的文件不归这里：文本、代码、日志用 shell cat／head，图片用 see\n· csv 只有一张表，别传 sheet；表内小标题行会被当成数据，聚合前自己过滤\n· find 只扫 Download/WeiXin、Download、Documents 三层，只命中表格后缀\n· name 两用：download 时是文件名，find 时是名字片段，可用星号通配\n· save 是复制不是移动，源文件留着；视频进 Movies/Reticle、图片进 Pictures/Reticle；重名时系统自己加序号\n例子：{\"action\":\"info\",\"path\":\"数据.xlsx\"}｜{\"action\":\"query\",\"sql\":\"select count(*) from t1\"}";
    public static volatile String TD_ACT = "一个手势\n· tap 与 longpress 用 x y，swipe 用 x1 y1 x2 y2，key 只认 back／home／recents\n· 坐标一律 0~1 比例，正中是 0.5 0.5\n· ms 是按住或滑动毫秒：tap 默认 60，longpress 800，swipe 300\n例子：{\"action\":\"tap\",\"x\":0.5,\"y\":0.5}｜{\"action\":\"swipe\",\"x1\":0.5,\"y1\":0.8,\"x2\":0.5,\"y2\":0.2}";
    public static volatile String TD_GRADLE = "构建机器：装好就能编任何 Gradle 工程\n· 不带参数：查。就位返回运行时位置、两档版本、AI 手册路径；缺件返回缺哪几件、共多少 MB\n· doc=1：返回完整手册全文，不需要环境就位；换版本、换 platform、踩坑全在里面\n· download=1：缺件就开始下，立刻返回源与计划；再调一次返回进度、速度、预计剩余\n· dir 换料仓位置（默认本包运行目录下的 chain）\n· 部署完铺四样：bin/run 起构建、bin/run.worker 真跑、bin/st 看状态、README.md 手册\n· 料仓里的件可整个替换，能跑就算数；自己下的料扔 .inbox，按字节数与 sha256 认领\n例子：{}｜{\"doc\":1}｜{\"download\":1}｜{\"dir\":\"/sdcard/我的仓\"}";
    public static volatile String TD_INSTALL = "装 APK\n· apk 给完整路径；dir 给工程目录，自动找最新产物\n· 大概率拉起系统安装页，需要用户点「授权本次安装」\n· 装没装上看 lastUpdateTime，不看截图；装机超时不等于失败\n例子：{\"apk\":\"/sdcard/Download/a.apk\"}｜{\"dir\":\"/sdcard/ReticleExp/工程\"}";
    public static volatile String TD_CHAIN = "装构建环境\n· install 装料（后台跑）｜status 看进度，默认这个\n· name 选件：jdk／syslib／gradle／plat／bt／ptools／basic\n· 只认登记过 sha256 的件，没登记的一律不装\n· 工程依赖的 jar 与 aar 不归它，走工程自己的仓\n例子：{\"action\":\"status\"}｜{\"action\":\"install\",\"name\":\"basic\"}";
    public static volatile String TD_FILM = "出片与预览的故障排查\n· 出片窗口被系统回收：把 Reticle 拉到前台，点功能页的「渲染窗口不在，点这里预热」胶囊；开着高级页「进入应用时自动预热」时，进一次 App 就会自己建\n· 第二帧起画面不动：页面用 canvas 2D 却没给 canvas=1\n· 抽帧是黑的或几张一模一样：工具会自己发现并提示；页面用 canvas 2D 就要给 canvas=1，或 renderAt(t) 里用了 rAF、Date.now()、未播种随机\n· 最后一帧是 (frames-1)/fps，不是 duration；按 t/duration 算进度，结尾会差一帧\n· 音轨比片长长会把成片拉长，PCM 按 duration 裁\n· 同名 out 会覆盖，返回里提一句「已覆盖」\n· 页面引不了本地图：file:// 子资源被 WebView 拦，只能 base64 或 https\n· 出片与预览期间 see、shot 截不到，虚拟屏不在物理屏上\n· 高度低于 121~128 编码器不认；估时超 90 秒立刻受理、在后台继续渲，不到 90 秒的最多同步等 50 秒，还没出完也回单号，用 id 查；这期间再投新单会被拒，先用 id 看或 stop=1 停；剩下的门是四小时估时\n· 熄屏能出片但慢约三倍\n· 失败现场在 <out>.log 与 <out>.diag；页面 console 报错与未捕获异常也落 <out>.log，行首 js:，最多 40 条\n· 停单不是瞬时：编码器还有缓冲，会多渲十几帧；停下来的片子只含已渲那一段\n· <out>.state 每 30 帧写一次，进程被杀留下的是裸 h264，播放器打不开，不能续渲\n· id 查单、recent 列最近单：状态一律读 <out>.state，不占写锁\n· 估时按像素与 fps 粗算，不是保证；门只挡四小时以上，4K 再叠 motion 能到小时级\n· 源码改一处就用 shell 改文件，别每次重发整页；src 只给文件名时读运行目录下的 src/";
    public static volatile String TD_RENDER = "出图出文档的故障排查\n· png 走虚拟屏：起窗口那约 200 ms 里 see 与 shot 截不到渲染页\n· 第一次调用（或实例被回收后）会闪一下，之后复用热实例不闪\n· App 在后台：自起被拦就改走 shell；两条都不成才报窗口没起来——把 Reticle 拉到前台，或改用 format=pdf（离屏不出窗）\n· html 里引本地图不显示（file:// 子资源被 WebView 拦），要带图走 md 的 ![]() 或 base64\n· crop=auto 只对纯色背景稳；poster 在 scale 2 可能溢出\n· 同名 out 直接覆盖，不吭声";

    public static volatile String RP_SHEET_BADACT = "！action 只认 info read query export preview find，收到的是 %s";
    public static volatile String RP_SHEET_NOPATH = "！要 path，例如 path=/sdcard/Download/WeiXin/月度报表.xlsx，不知道路径就先 find name=*月*";
    public static volatile String RP_SHEET_NOFILE = "！找不到这个文件：%s。只写文件名时依次在 Download/WeiXin、Download、Documents、运行目录、工作目录里找；要按名搜用 file action=find name=<片段>";
    public static volatile String RP_SHEET_EXT = "！读不了：%s。表格只认 xlsx、xlsm、csv；xls 与 et 先另存成 xlsx；文本、代码、日志用 shell cat／head，图片用 see";
    public static volatile String RP_SHEET_NOSHEET = "！没有第 %d 个工作表，这个工作簿只有 %d 个：%s";
    public static volatile String RP_SHEET_NONAME = "！没有名字含 %s 的工作表，有：%s";
    public static volatile String RP_SHEET_BADRANGE = "！区域写法不对：%s，要像 A1:AF30";
    public static volatile String RP_SHEET_FAIL = "！读表失败：%s";
    public static volatile String RP_SHEET_EMPTY = "！这张表是空的，一行数据都没有";
    public static volatile String RP_SHEET_FIND_NONE = "！没找到匹配 %s 的表格，搜过 Download 与 Documents";
    public static volatile String RP_SHEET_FIND_HEAD = "找到 %d 个，新的在前";
    public static volatile String RP_SHEET_FIND_LINE = "%d. %s｜%s｜%s";
    public static volatile String RP_SHEET_FIND_MORE = "还有 %d 个没列，收窄关键字再看";
    public static volatile String RP_SHEET_FIND_HINT = "接着 sheet action=info path=上面的绝对路径";
    public static volatile String RP_SHEET_FIND_XLS = "其中 xls 这版读不了，先用 WPS 另存为 xlsx";
    public static volatile String RP_SHEET_ROWCOL = "行";
    public static volatile String RP_SHEET_META = "# %s %d｜%s｜区域 %s｜行 %d 到 %d，共 %d 行";
    public static volatile String RP_SHEET_HIDDEN = "# 隐藏行 %s，已照常返回，要跳过用 skip_hidden=1";
    public static volatile String RP_SHEET_SKIPPED = "# 已按 skip_hidden 跳过 %d 个隐藏行";
    public static volatile String RP_SHEET_SKIPPED2 = "# 已跳过范围内 %d 个隐藏行，本表共 %d 个隐藏行";
    public static volatile String RP_SHEET_NOCACHE = "# 有 %d 个公式没有缓存值，显示成公式原文";
    public static volatile String RP_SHEET_TRUNC = "# 只到第 %d 行，下面还有 %d 行，用 range=%s%d 或加大 max_rows 续读";
    public static volatile String RP_SHEET_W_HIDDEN = "工作表 %d 有 %d 个隐藏行，read 默认照常返回";
    public static volatile String RP_SHEET_W_HIDDENCOL = "工作表 %d 有 %d 个隐藏列";
    public static volatile String RP_SHEET_W_DUP = "工作表 %s 与 %s 名字前缀相同，选表用序号更稳";
    public static volatile String RP_SHEET_W_HEADMERGE = "表头行有合并单元格，列名可能只在左上角那一格";
    public static volatile String RP_SHEET_W_BIG = "这张表 %d 行，别一次 read 要全表，按 range 分次取";
    public static volatile String RP_SHEET_CSVNOTE = "csv 没有格式信息，列类型按内容猜";
    public static volatile String RP_SHEET_CSV_ONE = "！csv 只有一个表，sheet 参数不用给，收到的是 %s";
    public static volatile String RP_SHEET_PREVIEW_CAP = "# 只给前 %d 行前 %d 列，全表共 %d 行 %d 列";
    public static volatile String RP_SHEET_HINT = "接着用 read 取明细，range=%s1:%s%d";
    public static volatile String RP_SHEET_KIND_XLSX = "工作表";
    public static volatile String RP_SHEET_KIND_CSV = "csv";
    public static volatile String RP_SHEET_ERR = "！";
    public static volatile String RP_SHEET_NOCACHE2 = "有 %d 个公式没有缓存值，算不了，别按 0 处理";

    // ═════════ M3（2026-11-08）：sheet query 文案 ═════════
    public static volatile String TL_SHEET_SQL = "只收 SELECT，表名写 t1，取列 c1 到 cN，金额列写作 cN_c，单位分";
    public static volatile String TL_SHEET_DATA_ROW = "数据第一行的行号；表有两行表头时才需要指定";
    public static volatile String RP_SHEET_NOSQL = "！要 sql，例如 SELECT c1, SUM(c5_c)/100.0 FROM t1 GROUP BY c1";
    public static volatile String RP_SHEET_SQL_EMPTY = "语句是空的";
    public static volatile String RP_SHEET_SQL_ONLY = "只允许一条 SELECT 或 WITH";
    public static volatile String RP_SHEET_SQL_ONE = "只允许一条语句，别用分号叠多条";
    public static volatile String RP_SHEET_SQL_BAN = "不许用 %s";
    public static volatile String RP_SHEET_SQL_BAD = "！SQL 不合规：%s";
    public static volatile String RP_SHEET_SQL_ERR = "！查询出错：%s（表名 t1，列 c1 到 cN，金额用 cN_c，数值用 cN_v）";
    public static volatile String RP_SHEET_IMP = "# 已导入第 %d 个表 %s｜%d 行 × %d 列%s";
    public static volatile String RP_SHEET_IMP_CACHE = "（缓存）";
    public static volatile String RP_SHEET_DBFAIL = "临时库文件写不进去（检查运行目录是否可写）";
    public static volatile String RP_SHEET_QMAP = "# 列 %s";
    public static volatile String RP_SHEET_MORE_COLS = " / …共 %d 列";
    public static volatile String RP_SHEET_MONEY_HINT = "# 金额求和用 cN_c（整数分）再除 100，比例用 cN_v（原始数值）";
    public static volatile String RP_SHEET_QROWS = "# 返回 %d 行";
    public static volatile String RP_SHEET_QFULL = "# 只回 %d 行，结果被截断，请聚合成几行或加 LIMIT";

    // ── M4：export / preview 的文案（1.1.45） ──
    public static volatile String RP_SHEET_EXPORT_OK = "已导出 %d 行 × %d 列\n路径：%s\n大小：%d KB";
    public static volatile String RP_SHEET_EXPORT_TRUNC = "截断：结果还有更多行，加大 max_rows 或先用 SQL 聚合";
    public static volatile String RP_SHEET_FMT = "！format 只认 xlsx 或 csv，收到的是 %s";
    public static volatile String RP_SHEET_NEEDQ = "！export 与 preview 要 sql 或 range，例如 sql=SELECT c1, SUM(c5_c)/100.0 FROM t1 GROUP BY c1";
    public static volatile String RP_SHEET_GRID_NONE = "！没有可导出的结果行，先改 SQL 看有没有数据";
    public static volatile String RP_SHEET_PDF_OK = "已生成 PDF\n路径：%s\n页数：%d（A4 竖版）\n大小：%d KB\n内容：%d 行 × %d 列\n耗时：%d ms";
    public static volatile String RP_SHEET_PDF_FAIL = "！生成 PDF 失败：%s";
    public static volatile String RP_SHEET_PDF_CUTCOL = "列太多，只画了前 %d 列，要全量请用 export";
    public static volatile String RP_SHEET_PDF_CUTROW = "行太多，只画了前 %d 行，要全量请用 export";

    // ── PDF 字体库二级页，1.1.51 ──
    public static volatile String CF_LIB_T = "PDF 字体库";
    public static volatile String CF_LIB_SUB = "管理 PDF 排版所使用的字体。字体文件保存在本机，生成 PDF 时按下列规则选用。";
    public static volatile String CF_LIB_BACK = "← 返回";

    public static volatile String CF_LIB_INTRO_1 = "系统字体在 PDF 中以路径绘制，文字不可检索、不可选取。安装静态 TrueType 字体后，文字以字形表嵌入，可检索、可复制，文件通常更小。";
    public static volatile String CF_LIB_INTRO_2 = "每套字体由常规体与粗体两个文件组成，须成对安装。缺少粗体时，粗体文字仍以路径绘制，与系统字体表现相同。";
    public static volatile String CF_LIB_INTRO_3 = "助手未指定字体时，使用标记为默认的一套。指定时可按名称调用本库中已安装的任意一套，例如 font=song。";

    public static volatile String CF_LIB_SEC_STATE = "当前默认";
    public static volatile String CF_LIB_SEC_PRESET = "预置字体";
    public static volatile String CF_LIB_SEC_IMPORT = "自定义字体";
    public static volatile String CF_LIB_OPEN = "打开字体库";
    public static volatile String CF_LIB_OPEN_D = "三套预置与自定义字体，可下载、切换默认与删除";

    public static volatile String CF_LIB_STATE_ON = "默认";
    public static volatile String CF_LIB_STATE_READY = "已安装";
    public static volatile String CF_LIB_STATE_OFF = "未安装";
    public static volatile String CF_LIB_STATE_CUSTOM = "自定义";
    public static volatile String CF_LIB_DEFAULT_FMT = "默认字体：%s";

    public static volatile String CF_LIB_BTN_DL = "下载";
    public static volatile String CF_LIB_BTN_REDL = "重新下载";
    public static volatile String CF_LIB_BTN_USE = "设为默认";
    public static volatile String CF_LIB_BTN_DEL = "删除";
    public static volatile String CF_LIB_META_FMT = "常规体 %s · 粗体 %s";
    public static volatile String CF_LIB_LIC_FMT = "授权 %s";
    public static volatile String CF_LIB_KEY_FMT = "调用名 %s";

    public static volatile String CF_LIB_QUEUED = "已排入两个下载任务，常规体与粗体各一，进度见通知栏";
    public static volatile String CF_LIB_NOT_READY_FMT = "%s 尚未安装完整，请先下载";
    public static volatile String CF_LIB_SET_DEFAULT_FMT = "已将 %s 设为默认字体";
    public static volatile String CF_LIB_DELETED_FMT = "已删除 %s";
    public static volatile String CF_LIB_DELETE_NONE_FMT = "%s 本来就没有安装";

    public static volatile String CF_LIB_CUSTOM_LEAD = "也可以从本机导入自有字体，写入自定义槽位并自动设为默认。导入前请自行确认该字体的授权允许在 PDF 中嵌入。";
    public static volatile String CF_LIB_IMPORT_REG = "导入常规体";
    public static volatile String CF_LIB_IMPORT_BOLD = "导入粗体";
    public static volatile String CF_LIB_CUSTOM_DEL = "删除自定义字体";

    public static volatile String CF_LIB_NOTE = "只收录静态 TrueType（glyf 轮廓）且常规体与粗体成对的字体。OTF（CFF 轮廓）、TTC 集合与可变字体会在 PDF 中退化为路径，与系统字体表现相同，故不提供。三套预置均为 SIL OFL 1.1 授权，允许商用与文档嵌入。";

    /** 回执里那行「字体库」 */
    public static volatile String RP_FONTLIB_FMT = "字体库：%s，可用 style.font 按名指定";
    public static volatile String RP_FONTLIB_NONE = "字体库：无已安装字体，可在 App 的 PDF 字体库下载";
    public static volatile String RP_FONT_UNKNOWN_FMT = "字体名不认识：%s，本机可用的预设名有 %s，或给完整的 .ttf 路径";
    public static volatile String RP_FONT_NOT_INSTALLED_FMT = "字体库里没有这套：%s，先在 App 的 PDF 字体库下载";
    // ── ★探：Gradle 工程体检（2026-11-13）────────────────────────
    public static volatile String PB_HEAD = "[探] %s\n";
    public static volatile String PB_TYPE = "类型：Gradle · %s · %d 个模块\n";
    public static volatile String PB_TYPE_KTS = "Kotlin DSL";
    public static volatile String PB_TYPE_GROOVY = "Groovy";
    public static volatile String PB_WANT = "要：%s\n";
    public static volatile String PB_PLUG = "插件：%s\n";
    public static volatile String PB_HAVE = "本机：%s\n";
    public static volatile String PB_MISS = "缺：%s\n";
    public static volatile String PB_VERDICT = "判：%s\n";
    public static volatile String PB_FAIL = "探失败：";
    public static volatile String PB_NONE = "未取到";
    public static volatile String PB_SEP = " · ";
    public static volatile String PB_NO_JDK = "无 JDK";
    public static volatile String PB_NO_GRADLE = "无 Gradle";
    public static volatile String PB_NO_PLAT = "无 platform";
    public static volatile String PB_NO_BT = "无 build-tools";
    public static volatile String PB_MISS_NONE = "不缺";
    public static volatile String PB_JDK17 = "JDK 17（约 140 MB）";
    public static volatile String PB_JDK_N = "JDK %d（约 140 MB）";
    public static volatile String PB_JDK_TOOL = "JDK %s（工具链，要正好这个版本）";
    public static volatile String PB_JDK_TGT = "JDK %s（编译目标，更高版本也能编）";
    public static volatile String PB_JDK_HAVE = "JDK %d";
    public static volatile String PB_PLAT = "platform %d（约 167 MB）";
    public static volatile String PB_GRADLE8 = "Gradle %s（约 129 MB）";
    public static volatile String PB_BT = "build-tools %s（约 61 MB）";
    public static volatile String PB_MISS_USELESS = "缺：%s（装了也没用，先解决版本）\n";
    public static volatile String PB_GRADLE_ANY = "Gradle（约 129 MB）";
    public static volatile String PB_WRAP_NOTE = "注：工程写 Gradle %s 本机用 %s 跑 启动器不吃 wrapper 编不编得动看 AGP\n";
    public static volatile String PB_MISS_RUN = "Gradle 运行时（bin/gradle）";
    public static volatile String PB_V_OK = "本机齐，可试";
    public static volatile String PB_V_NORUN = "还没装齐：Gradle 启动器不在，装完才能编";
    public static volatile String PB_V_MISS = "缺料，装完可试";
    public static volatile String PB_V_AGP = "编不了：AGP %s 低于 8.4，卡 Gradle 9 地板线";
    // 第 4 件：体检单要给出「下一步按哪个」，别只说缺什么（2026-11-16）
    public static volatile String PB_NEXT_OK = "下一步：gradle action=start（默认不下载，缓存齐就直接编）\n";
    public static volatile String PB_NEXT_PROBE = "下一步：gradle action=probe 看缺哪些依赖，缺了再 gradle action=fetch\n";
    public static volatile String PB_NEXT_MISS = "下一步：chain action=install name=basic（装工具链），装完 gradle action=probe\n";
    public static volatile String PB_NEXT_HARD = "下一步：这套版本编不了，换工程或改 AGP／Gradle 版本\n";
    public static volatile String PB_NEXT_JDK = "下一步：工程要的 JDK 版本本机没有，把工程的 jvmToolchain／jvmTarget 改成 21 再试；工具链本身不缺口\n";
    public static volatile String PB_V_G7 = "编不了：工程要 Gradle %s，7 线不在范围内";
    // ═════════ 2026-11-13 · chain 工具（二期第 2 步「装得上」）═════════
    /** 工具说明（tools/list 里那句长的）。 */
    public static volatile String TL_CHAIN = "装构建环境：JDK、Gradle、SDK platform、build-tools、platform-tools；来源可选本机、内置或 URL，只认 sha256。";
    public static volatile String TL_CHAIN_ACTION = "install ／ status";
    public static volatile String TL_CHAIN_NAME = "jdk ／ syslib ／ gradle ／ plat ／ bt ／ ptools ／ basic";
    public static volatile String TL_CHAIN_SRC = "本机路径或 http(s) 地址，sha256 必须匹配";
    public static volatile String TL_CHAIN_DIR = "装到哪个目录";

    public static volatile String RC_ACT_GONE = "！chain 只有两个动作：install 装料、status 看进度与体检。\naction=%s 已停用：need 的缺料单与 log 的进度都并进 status，backup／repair 已删（备份包从来没打出来过）。\n";
    public static volatile String RC_ST_RUNNING = "\n正在装：已 %d 秒\n";
    public static volatile String RC_ST_IDLE = "\n没在装\n";
    public static volatile String RC_ST_INBOX = "收件箱：%s\n";
    public static volatile String RC_ST_NEXT = "下一步：chain action=install name=basic\n  下不动就把文件放收件箱，或换源\n";
    public static volatile String RC_ST_LOG = "上次装料记录：\n";

    public static volatile String RC_HEAD = "料仓：%s\n运行时：%s\n";
    public static volatile String RC_FREE = "空间：可用 %d MB\n";
    public static volatile String RC_CACHE_ROW = "缓存：%s %s %s\n";
    public static volatile String RC_CACHE_SIZE = "%d MB";
    public static volatile String RC_CACHE_UNKNOWN = "大小未知";
    public static volatile String RC_CACHE_OK = "持久，重启不丢";
    public static volatile String RC_CACHE_RO = "写不进，会退回临时位，重启要重攒";
    public static volatile String RC_CACHE_NEW = "还没建，第一次构建时自动建（持久）";
    public static volatile String GB_CACHE_TMP = "\n缓存退到临时位（%s 写不进），重启会清，重启后第一次构建要重新攒。\n";
    public static volatile String RC_OK = "✓";
    public static volatile String RC_NO = "缺";
    public static volatile String RC_HALF = "半";
    public static volatile String RC_TABLE = "%s %-7s %-18s %s\n";
    public static volatile String RC_SUM = "合计：料仓 %d MB ／ 运行时 %d MB\n";
    public static volatile String RC_LAB_BIN = "构建入口";
    public static volatile String RC_D_BIN_OK = "gradle ＋ aapt2 都在";
    public static volatile String RC_D_BIN_NO = "缺，装齐后自动生成";
    public static volatile String RC_BIN_OK = "✓ 启动器好了（gradle ＋ aapt2 都在）";
    public static volatile String RC_BIN_HALF = "！启动器没完全就位：aapt2 或 gradle 有一边跑不起来，看 action=status";
    public static volatile String RC_JUDGE_OK = "判：齐了，能编";
    public static volatile String RC_JUDGE_MISS = "判：缺 %d 件（%s），装完才能编";
    public static volatile String RC_ERR_NOSHA = "！这件没登记 sha256，按规矩不装\n";
    public static volatile String RC_ERR_SHA = "！指纹对不上，拒装\n 要 %s…\n 这个 %s…（字节数一致，内容不同，像别的版本或被打过补丁）\n";
    public static volatile String RC_ERR_NOSRC = "！没找到料：%s\n 用 src 指一个本地文件或网址\n";
    public static volatile String RC_ERR_SHX = "！要 shell 身份（Shizuku）才动得了 /data/local/tmp，这一步不降级\n";
    public static volatile String RC_ERR_STEP = "！%s 失败（exit=%d）\n%s\n";
    public static volatile String RC_INST_HEAD = "装 %s\n";
    public static volatile String RC_INST_OK = "✓ %s 好了，%d 秒\n";
    public static volatile String RC_INST_SKIP = "· %s 已就位，跳过\n";
    public static volatile String RC_INST_DRY = "（预演：%s，没动手）\n";
    public static volatile String RC_VER_HEAD = "自检\n";
    public static volatile String RC_VER_ROW = "%s %s\n";
    public static volatile String RC_VER_SUM = "自检 %d／%d 过%s\n";
    public static volatile String RC_VER_BAD = "；没过：%s";
    public static volatile String RC_VER_SEP = "、";
    public static volatile String RC_BAK_OK = "备份好了：%s（%d MB）\n";
    public static volatile String RC_BAK_NO = "！料仓不存在，没得备份\n";
    public static volatile String RC_BAD_NAME = "！不认识这件：%s\n可选 jdk／syslib／gradle／plat／bt／ptools／basic／arch2（二档）\n";
    public static volatile String RC_KV = "%s：%s\n";
    public static volatile String RC_SEP2 = " · ";
    public static volatile String RC_NONE = "无";
    public static volatile String TL_CHAIN_DRY = "1＝预演，只报告不动手";
    public static volatile String TL_SEE = "看屏幕：截图、中文认字、控件树、全部文本行、可见窗口；用 action 指明看哪一个。";
    public static volatile String TL_SEE_ACTION = "shot 截图 ／ ocr 中文认字 ／ ui 控件树 ／ texts 全部文本行 ／ windows 可见窗口";
    public static volatile String TL_SEE_MAX = "最多回多少条，控件树与文本行都用它";
    public static volatile String TL_FILE = "下文件（可 1~16 片、阻塞或后台）／读查表格（只认 xlsx／xlsm／csv）／把成品存进相册；别的文件走 shell 或 see";
    public static volatile String TL_FILE_ACTION = "info 表格画像 ／ read 取表格区间 ／ query 表格上跑 SQL ／ export 表格转 xlsx 或 csv ／ preview 表格排成 PDF ／ find 按名找表格 ／ download 下任意文件（mode／parts／stall_sec／slow_sec）／ save 把文件复制进系统相册";
    public static volatile String TL_FILE_NAME = "download 时是文件名；find 时是名字片段，可带 * 通配；save 时换成这个名字存进相册，不给就沿用原名";
    public static volatile String TL_KEY = "back 返回 ／ home 主页 ／ recents 最近任务";
    public static volatile String TL_DURATION = "动作持续时长（毫秒）";
    public static volatile String TL_WAIT_TIMEOUT = "超时毫秒数";
    public static volatile String TL_EXPECT_PKG = "校验前台应用，不一致就拒绝执行";
    public static volatile String TL_APP_NAME = "应用名，用于 new ／ import ／ rename";
    public static volatile String TL_APP_PKG = "包名，例如 com.example.myapp";
    public static volatile String TL_RELEASE = "1＝出正式包";
    public static volatile String TL_BUILD_READY = "工具链就绪。";
    public static volatile String TL_BUILD_MISS = "缺工具链：";
    public static volatile String RP_SEE_ACT_BAD = "see.action one of shot/ocr/ui/texts/windows";
    public static volatile String RP_FILE_ACT_BAD = "file.action one of info/read/query/export/preview/find/download/save";
    public static volatile String RP_FILE_SAVE_NOPATH = "要 path：给要存进相册的那个文件，例如 path=/sdcard/ReticleB/out/t1.mp4";
    public static volatile String RP_FILE_SAVE_NOFILE = "找不到这个文件：%s";
    public static volatile String RP_FILE_SAVE_KIND = "只认视频与图片：%s 既不是 mp4／mov 也不是 png／jpg。别的类型先用 shell 搬到相册目录";
    public static volatile String RP_FILE_SAVE_OK = "已存进相册：%s（%d KB）；源文件没动，还在 %s";
    public static volatile String RP_FILE_SAVE_FAIL = "存进相册失败：%s";
    public static volatile String RC_MARK_BAD = "！";

    // ═══════════ 构建机器（2026-12-03 工具面收口：build／chain／gradle 三合一的文案） ═══════════
    public static volatile String TL_GRADLE_DOC = "1＝返回完整手册，不需要环境就位";
    public static volatile String ENV_DOC_HINT = "手册：gradle doc=1（装没装都有，含换版本与踩坑）";
    public static volatile String TL_GRADLE_DOWNLOAD = "1＝缺件时开始下载并返回进度；0＝只查（默认）";
    public static volatile String ENV_NOSHX = "！装环境要用 Shizuku：写 /data/local/tmp 与建软链得走 shell 身份。先开 Shizuku 再调。";
    public static volatile String ENV_ERR = "！环境检查失败：%s";
    public static volatile String ENV_CHECK_FAIL = "！探测运行时报错：$e";

    public static volatile String ENV_READY_HEAD = "READY　构建机器已就位";
    public static volatile String ENV_READY_RUN = "运行时";
    public static volatile String ENV_READY_DOC = "手册 %s（给 AI 看：怎么起、怎么轮、坑在哪）";
    public static volatile String ENV_READY_CACHE = "料仓 %s　约 %d MB，可整体替换";
    public static volatile String ENV_READY_NEXT = "开工三步：\n  1 sh /data/local/tmp/reticle/bin/run <工程目录> assembleDebug\n  2 shell timeout_ms=59000 sh /data/local/tmp/reticle/bin/st --wait 55\n  3 重复第 2 步，直到 DONE 或 FAIL";

    public static volatile String ENV_MISS_HEAD = "MISSING　缺 %d 件，共 %d MB";
    public static volatile String ENV_MISS_GO = "  装：再调一次 gradle，加 download=1";
    public static volatile String ENV_MISS_INBOX = "  自己搞：下好扔进 %s，名字随便，按字节数与 sha256 认领";
    public static volatile String ENV_MISS_SRC = "  源：代理优先（实测 390 KB/s），GitHub 直连 37 KB/s 很慢，嫌慢就自己搞";

    public static volatile String ENV_DL_HEAD = "DOWNLOADING　正在装构建机器";
    public static volatile String ENV_DL_PLAN = "  计划 %d 件 %d MB，一件一件下，装完自动铺启动器与手册";
    public static volatile String ENV_DL_SRC = "  源：代理优先，失败换直连，再失败跳过这件，末尾说哪几件没成";
    public static volatile String ENV_DL_OWN = "  嫌慢自己下：扔进 %s，重调一次就认领";
    public static volatile String ENV_DL_WATCH = "  看进度：再调一次 gradle，不加参数";
    public static volatile String ENV_DL_WARM = "  刚起，还没算出速度";
    public static volatile String ENV_DL_WARM_WAIT = "  隔 30 秒以上再调，才有像样的速度";

    public static volatile String ENV_PART_HEAD = "PARTIAL　件齐了，运行时没铺全";
    public static volatile String ENV_PART_DOC = "  重铺过一遍，还缺：见上。手册 %s";
    public static volatile String ENV_PART_NEXT = "  再调一次 gradle 会重试；一直不成把上面那行发出来";
    public static volatile String ENV_NT_TITLE = "装构建环境";

    public static volatile String RC_INST_START = "已开始：%s\n不占着这条请求，进度用 action=status 看\n";
    public static volatile String RC_BUSY = "！上一条还在装（%d 秒前开始），等它完；进度用 action=status 看\n";
    public static volatile String RC_LOG_HEAD = "安装日志（尾 40 行）\n";
    public static volatile String RC_LOG_NONE = "还没有安装记录\n";
    public static volatile String RC_INST_END = "全部完成\n";
    public static volatile String RC_INST_PART = "装完一轮，%d 件没成：%s（能装的已经装好，这几件等有料再补）\n";
    public static volatile String RC_BAK_START = "已在后台打备份包，进度用 action=log 看\n";
    public static volatile String RC_REP_NO = "！料仓里没有 chain.tar，先跑 action=backup\n";
    public static volatile String RC_REP_START = "已在后台从备份还原，进度用 action=log 看\n";
    // 2026-11-13 缺料单／收件箱认领／指纹报错，交接 §9.13 下一片
    public static volatile String RC_NEED_HEAD = "缺料单：%d 件，约 %d MB\n";
    public static volatile String RC_NEED_OK = "料齐了，不用补\n";
    public static volatile String RC_NEED_ROW = "%s（%s）\n  大小 %s ／ sha256 %s\n  源 %s\n";
    public static volatile String RC_NEED_LOCAL = "  本机已有 %s\n";
    public static volatile String RC_NEED_NOSRC = "没有内置源，要自备";
    public static volatile String RC_NEED_NSRC = "%d 个源，按序试";
    public static volatile String RC_NEED_MULTI = "多件，逐件核";
    public static volatile String RC_NEED_SYS = "  syslib 四件打包 1.2 MB，整包钉死\n";
    public static volatile String RC_NEED_HINT = "收件箱 %s\n  文件丢进去再跑 install，认字节与 sha256，不看文件名\n  下不动就换镜像，或让 AI 在电脑上下好传过来\n";
    public static volatile String RC_INFO_NEED = "缺件怎么补：action=install name=basic，进度 action=status\n";
    public static volatile String RC_INBOX_HIT = "料在收件箱 %s\n";
    public static volatile String RC_INBOX_NOTE = "收件箱 %d 个候选，最接近的 %s 是 %d B\n";
    public static volatile String RC_ERR_SRC_HINT = "把整件放进 %s 再跑一次\n";
    public static volatile String RC_ERR_BYTES = "！大小不对，拒装\n 要 %d B，这个 %d B，%s\n 重下，或把整件放进 %s\n";
    public static volatile String RC_ERR_SYS = "！%s 指纹不对，拒装\n 要 %s…，这个 %s…\n";
    public static volatile String RC_DIFF_LESS = "少了 %d B";
    public static volatile String RC_DIFF_MORE = "多了 %d B";

    // ═══════════ 编：Gradle 构建入口与失败翻译，2026-11-13 ═══════════
    public static volatile String GB_BUSY = "！上一个 Gradle 构建还在跑（已 %d 秒），先 gradle action=status 看进度。";
    public static volatile String GB_BUSY_OTHER = "！手工链那边正在构建（已 %d 秒），等它跑完再起 Gradle，两个一起跑内存不够。";
    public static volatile String GB_NOTG = "！这个目录不像 Gradle 工程（没有 settings.gradle／build.gradle），\n它按手工链走 build action=start 就行；要编 Gradle 工程，dir 指到有 settings.gradle 的那一层。";
    public static volatile String GB_NORUN = "！Gradle 运行时还没装齐（缺 /data/local/tmp/reticle/bin/gradle）。\n先 chain action=install name=basic。";
    public static volatile String GB_START = "[Gradle] 已开始编（任务 %s，后台跑，不占着这条请求）。\n进度用 gradle action=status 看；日志会写到 %s\n";
    public static volatile String GB_FIRST_DL = "\n缓存里还没有这套工程的依赖，首次会下几百 MB，慢是正常的（不是卡住）。\n";
    public static volatile String GB_ESCAPE_DL = "（这次联网补了约 %d MB 依赖包，已进缓存；解开后磁盘会多占几倍）";
    public static volatile String GB_ON_TAIL = "\n参数 offline=0：这次允许联网，缓存里缺的依赖会当场下，体积不定（可能几百 MB）。\n想看进度与 1 GB 上限：gradle action=fetch；只想看缺什么：gradle action=probe。\n";
    public static volatile String GB_T2 = "[Gradle] 二档：这工程要 AGP 8.x 那套，用 Gradle 8.14 加 platform 36 编。\n";
    public static volatile String GB_T2_NEED = "！这工程要走二档（AGP 8.x：Gradle 8.14 加 platform 36），本机还没装。\n先 chain action=install name=arch2（约 195 MB，从料仓解包，不联网下载），装完再编。";
    public static volatile String GB_T2_OLD = "！这工程用的工具链太老（AGP 低于 8.4 或 Gradle 低于 8），本机编不了。\n不是缺件：那套 aapt2 在 arm64 上没有可用版本。";
    public static volatile String GB_RUN = "[Gradle] 还在编（%d 秒）。刚跑到：%s";
    public static volatile String GB_NOLINE = "（还没输出）";
    public static volatile String GB_OK = "[Gradle] ✓ 编好了（%d 秒）\n  产物 %s\n%s";
    public static volatile String GB_NOAPK = "（没在默认位置找到 apk，看日志尾部）";
    public static volatile String GB_FAIL = "[Gradle] ✗ 没编过（%d 秒）\n";
    public static volatile String GB_NOTE = "  最后一句：";
    public static volatile String GB_TAIL = "\n--- 日志尾部 ---\n%s\n全文：%s\n";
    public static volatile String GB_TIMEOUT = "跑满了 30 分钟被收掉（可能是卡在下载或死锁）";
    // ── 第 4 件：默认不下载 ／ 离线检查 ／ 开闸下载（2026-11-16）──
    public static volatile String GB_OFF_TAIL = "\n本次不下载（--offline）：缓存里有就编，缺了会停在依赖解析那一步。\n要下依赖：先 gradle action=probe 看缺什么，再 gradle action=fetch 开闸。\n";
    public static volatile String GB_FIRST_MISS = "\n缓存里还没有这套工程的依赖，离线跑大概率会停在缺料上（不会卡住）。\n下一步：gradle action=probe 看缺哪几个坐标，再用 fetch 去下。\n";
    public static volatile String GB_TIER1 = "一档（Gradle 9.9.1 ／ AGP 9.5.1 ／ platform 37）";
    public static volatile String GB_TIER2 = "二档（Gradle 8.14 ／ AGP 8.13.2 ／ platform 36）";
    public static volatile String GB_FETCH_START = "[Gradle·取] 已开始下依赖（任务 %s，后台跑）。\n本次上限 %d MB，到线就停并等你发话；进度条在通知栏，文字进度用 gradle action=status。\n";
    public static volatile String GB_FETCH_NOCACHE = "！缓存目录写不进（%s），下载没地方落。\n先 gradle action=check 看缓存那一行，或给 guh 指一个能写的目录。\n";
    public static volatile String GB_FETCH_TITLE = "Gradle 下依赖";
    public static volatile String GB_FETCH_NOTIF = "依赖包已下 %d MB ／ 上限 %d MB";
    public static volatile String GB_FETCH_RUN = "[Gradle·取] 还在下（%d 秒），依赖包 %d MB ／ 上限 %d MB。刚跑到：%s";
    public static volatile String GB_FETCH_DONE = "下完了，依赖包新增约 %d MB（解开后磁盘会多占几倍，属正常）。";
    public static volatile String GB_FETCH_FAILED = "停了：没编过，看 gradle action=status";
    public static volatile String GB_CAP_STOP = "到本次上限了（依赖包已下 %d MB），已停下等发话。\n再跑一次 gradle action=fetch 会接着下，额度重新算 1024 MB。";
    public static volatile String GB_CAP_STATUS = "[Gradle·取] 到上限停下（依赖包 %d MB，上限 1024 MB）。\n下一步：确认还要继续就再 gradle action=fetch；不想下就 gradle action=check 看还缺什么。";
    public static volatile String GB_PROBE_HEAD = "[查] 离线依赖检查，没有下载任何东西（%d 秒）。\n";
    public static volatile String GB_PROBE_TIER = "档位：%s\n缓存：%s\n";
    public static volatile String GB_PROBE_CACHE = "依赖缓存：%d MB，%d 组\n";
    public static volatile String GB_PROBE_MISS = "缺：%d 个\n";
    public static volatile String GB_PROBE_NONE = "缺：0 个，缓存里的文件齐。\n";
    public static volatile String GB_PROBE_ONE = "· %s\n";
    public static volatile String GB_PROBE_MORE = "…还有 %d 个，日志里全有\n";
    public static volatile String GB_PROBE_NEXT_OK = "下一步：gradle action=start（不带下载，直接编）\n";
    public static volatile String GB_PROBE_CAVEAT = "probe 跑的是离线依赖解析；环境不一致时结论仍可能偏乐观，真缺料以 start 的实际编译为准。\n";
    public static volatile String GB_PROBE_NEXT_MISS = "下一步：gradle action=fetch（开下载，本次上限 1024 MB，到线停）\n";
    /** 2026-11-22：probe 认出配置阶段的问题时用这条，别把人往 fetch 上带。 */
    public static volatile String GB_PROBE_NEXT_DIAG = "！这不是缺料：probe 没下任何东西，fetch 也治不了配置阶段的问题，先按上面那条办。\n";
    public static volatile String GB_PROBE_TIMEOUT = "！检查 40 秒没跑完，上面的结果不完整，也没下任何东西。\n下一步：gradle action=fetch 让它在后台慢慢下；或 gradle action=start 先试一次离线。\n";
    public static volatile String GB_PROBE_FAIL = "！检查没跑通，也没能抓到具体的坐标。\n";
    public static volatile String GB_PROBE_CLUE = "日志里卡在这儿（%d 条原文）：\n";
    public static volatile String GB_PROBE_FIRST = "缓存里一个依赖都没有时，第一次必然要下，这不是坏了。\n";
    public static volatile String GB_PROBE_TAIL = "\n--- 检查日志尾部 ---\n%s\n全文：%s\n";
    // ── 下一批：算账（账单） ／ 换源 ／ 失败三类翻译（2026-11-18 立）──
    public static volatile String GB_BILL_HEAD = "\n开闸前先算账（读自 %d 秒前那次 probe，它没下载任何东西）：\n";
    public static volatile String GB_BILL_MISS = "· 缺 %d 件，粗估 %d~%d MB（按每件 2~6 MB 估，不含插件本体与解压膨胀，实际常更大）\n";
    public static volatile String GB_BILL_SIZE_ALL = "· 缺 %d 件，下载量合计 %s MB（按 Content-Length 实测，不含解压；解开后磁盘会多占几倍）\n";
    public static volatile String GB_BILL_SIZE_PART = "· 缺 %d 件，问到 %d 件合计 %s MB（按 Content-Length 实测），另有 %d 件没问到，实际会更大\n";
    public static volatile String GB_BILL_MARKER = "· 缺 %d 件，全是 Gradle 插件；它们的本体（AGP 那一整套）不在这张单里，本机实测空缓存首跑约 130 MB，按这个量级预留时间和流量\n";
    public static volatile String GB_BILL_NONE = "· 缺 0 件（离线解析说缓存里齐，这次多半是重编，不是下载）\n";
    public static volatile String GB_BILL_REPOS = "· 工程声明过的仓：%s\n";
    public static volatile String GB_BILL_ROUTE = "· 路线：%s\n";
    public static volatile String GB_BILL_NOBILL = "\n开闸前的账没算出来（%s），这次直接开闸。\n想要账：先 gradle action=probe 跑一次，再 fetch，回执会带上它算出来的结论。\n";
    public static volatile String GB_BILL_NOPROBE = "这套工程还没 probe 过";
    public static volatile String GB_BILL_STALE = "最近一次 probe 是别的工程或别的缓存目录，不能拿来算这一单";
    public static volatile String GB_BILL_STALE2 = "工程文件在 probe 之后改过，那次算出来的单子不作数";
    public static volatile String GB_ROUTE_AUTO_OFFICIAL = "官方源（探测 dl.google.com 通，不注入镜像）";
    public static volatile String GB_ROUTE_AUTO_MIRROR = "镜像先行（探测 dl.google.com 不通，本条命令注入阿里云）";
    public static volatile String GB_ROUTE_FORCE_MIRROR = "镜像先行（source=aliyun，强制注入阿里云）";
    public static volatile String GB_ROUTE_OFFICIAL = "官方源（source=official，不注入镜像）";
    public static volatile String GB_ROUTE_UNKNOWN = "官方源（source=%s 认不出，按官方走）";
    public static volatile String GB_ROUTE_TAIL = "不改工程一个字节：镜像只在这一条命令里生效（--init-script），工程自己声明的仓原样留在后面兜底。\n";
    public static volatile String GB_BILL_NOREPO = "没在文件里读到（可能写在别处或用了变量）";
    public static volatile String GB_MIRROR_FAIL = "· 镜像没落盘（缓存目录写不进？），这条按官方源走。\n";
    public static volatile String GB_D_MARKER = "缺的是插件的标记件（marker）：%s。";
    public static volatile String GB_D_MARKER_WHY = "装插件分两步：先要一个只有元数据的小包（marker），顺着它才知道真插件的坐标。本机缓存与当前源里都没有这个标记件。";
    // 缺构建属性（2026-11-22 立）：配置阶段就 error，比依赖解析早；不单列会被翻成「缺料」
    public static volatile String GB_D_PROP = "工程要一个构建属性：%s。";
    public static volatile String GB_D_PROP_WHY = "这条错发生在配置阶段，还没走到依赖解析，所以跟缓存缺料无关——fetch 只下依赖，治不了它。属性只能由命令行 -P、工程根的 gradle.properties，或 settings／build 脚本里读环境变量提供；本机的 gradle 工具不带 -P。";
    public static volatile String GB_D_PROP_STEP = "① 在工程根 gradle.properties 写一行「名字=值」；② 或在 settings.gradle.kts／build.gradle.kts 里给它一个默认值（providers.gradleProperty(\"名字\").orElse(\"默认\")，或 System.getenv）；③ 改完再 probe 一次。";
    public static volatile String GB_D_MARKER_STEP = "① 联网取：gradle action=fetch source=aliyun（国内官方插件站常连不上）；② 还不行就核对工程里插件版本有没有写错。";
    public static volatile String GB_D_VARIANT = "这件货仓里有，但规格对不上：%s。";
    public static volatile String GB_D_VARIANT_WHY = "同一个库会按平台与版本切成几份（变体），工程要的那份与它的属性对不上。常见三种：KMP 库要带后缀（如 -jvm／-android）、工程的 compileSdk 低于库要求、Java 目标版本不符。";
    public static volatile String GB_D_VARIANT_STEP = "① gradle action=probe 确认缺的是不是这条；② 到 Maven 页面看有没有带后缀的同名件；③ 把工程 compileSdk 或 jvmTarget 抬到库要求再试。";
    public static volatile String GB_D_NOMETA = "仓里确实没有这件：%s。";
    public static volatile String GB_D_NOMETA_WHY = "该找的仓都翻过了，返回的是 404 而不是网络不通，说明坐标本身不对，或这个仓没收录。";
    public static volatile String GB_D_NOMETA_STEP = "① 核对组:件:版本有没有拼错；② gradle action=fetch source=aliyun 换个源再找（有些件只在谷歌仓或只在中央仓）；③ 都没有就换一个版本。";
    public static volatile String GB_D_KOTLIN_EXT = "工程里又加了一个 Kotlin 插件，和 AGP 9 自带的撞名了";
    public static volatile String GB_D_KOTLIN_EXT_WHY = "AGP 9 起内置 Kotlin 支持，不管有没有 Kotlin 源码，kotlin 这个名字都由 Android 插件先注册；工程再写 id(\"org.jetbrains.kotlin.android\") 就是二次注册。";
    public static volatile String GB_D_KOTLIN_EXT_STEP = "① 删掉根与模块 build.gradle(.kts) 里那行 id(\"org.jetbrains.kotlin.android\")；② Kotlin 源码直接放 src/main/java，后缀 .kt，AGP 9 自己会编；③ 老工程必须留着那个插件，就换 8.x 那一档。";
    public static volatile String GB_DIAG_HEAD = "\n我能看懂的部分：\n";
    public static volatile String GB_D_WHAT = "· 是什么：";
    public static volatile String GB_D_WHY = "· 为什么：";
    public static volatile String GB_D_STEP = "· 下一步：";
    public static volatile String GB_D_PLAT = "这工程要 Android SDK %s，本机装的是 37。";
    public static volatile String GB_D_PLAT_WHY = "我们把「编译器自己偷偷下载」关了（故意的，不然它会悄悄吃掉几百 MB），所以它不会自己补装，直接报错。";
    public static volatile String GB_D_PLAT_STEP = "① 让 AI 跑 chain action=status 看这版环境齐不齐；② 或者把工程的 compileSdk／targetSdk 改成 37 再试。";
    public static volatile String GB_D_BT = "这工程要 build-tools %s，本机是 %s。";
    public static volatile String GB_D_BT_ANY = "（版本没读出来）";
    public static volatile String GB_VER_BT = "36.0.0";
    public static volatile String GB_D_BT_WHY = "构建工具版本是钉死的，差一个版本它也不认。";
    public static volatile String GB_D_BT_STEP = "把工程的 buildToolsVersion 改成 36.0.0；或者等第二档（全量）补这个版本。";
    public static volatile String GB_D_SDK = "Gradle 找不到 SDK 目录。";
    public static volatile String GB_D_SDK_WHY = "工程里的 local.properties 会盖掉本机设置，它多半指着一个手机上不存在的路径。";
    public static volatile String GB_D_SDK_STEP = "把工程里的 local.properties 删掉或改掉（sdk.dir 别写），再编一次。";
    public static volatile String GB_D_GVER = "这工程的 AGP 要 Gradle %s 以上，这次跑的是 %s。";
    public static volatile String GB_D_GVER_ANY = "（版本没读出来）";
    public static volatile String GB_VER_GRADLE = "9.9.1";
    public static volatile String GB_D_GVER_WHY = "本机只装了一档 Gradle，版本对不上就编不了，改工程或换档才行。";
    public static volatile String GB_D_GVER_STEP = "要么把工程的 AGP 升级（compileSdk 37 那一套），要么等第二档：JDK 17 ＋ Gradle 8.14 ＋ platform 36。";
    public static volatile String GB_D_JDK = "这工程要的 JDK 和本机对不上（报的是 class 版本 %s，本机是 %s）。";
    public static volatile String GB_VER_JDK = "21.0.12";
    public static volatile String GB_D_JDK_WHY = "老工程多是 JDK 17 写的，本机这一档只有 21；反过来新工程要 21，老档也给不了。";
    public static volatile String GB_D_JDK_STEP = "先看报错里的版本号；要 17 的话得等第二档，或者把工程升到 JDK 21。";
    public static volatile String GB_D_OOM = "内存不够，Gradle 被系统杀了。";
    public static volatile String GB_D_OOM_WHY = "手机上跑 Gradle，daemon 要一两 GB；后台应用多了就被低内存回收。";
    public static volatile String GB_D_OOM_STEP = "把别的应用清掉、Reticle 留前台，再编一次；还不行就编小一点的模块（task=:app:assembleDebug）。";
    public static volatile String GB_D_PKGXML = "AGP 又想自己补装 SDK 平台了（说明那条拦截没生效）。";
    public static volatile String GB_D_PKGXML_WHY = "平台目录里少了 package.xml，AGP 就当成「没装」，自己下一个装到另一个目录。";
    public static volatile String GB_D_PKGXML_STEP = "跑一次 chain action=install name=plat，把平台的 package.xml 补回来，再编。";
    public static volatile String GB_D_NDK = "这工程要 NDK／CMake 编原生代码，本机没有这套。";
    public static volatile String GB_D_NDK_WHY = "原生工具链不在我们那四个 zip 里，属于工程依赖，不归工具链。";
    public static volatile String GB_D_NDK_STEP = "这工程暂时编不了；除非把 native 部分去掉，或者自己配 NDK 路径。";
    public static volatile String GB_D_OFFLINE = "缓存里没有 %s（这次按离线跑，没去网上取）";
    public static volatile String GB_D_OFFLINE_N = "缓存里缺 %d 个依赖包，头几个是 %s（这次按离线跑，没去网上取）";
    public static volatile String GB_D_PLUGIN = "本机缓存里没有这个 Gradle 插件：%s";
    public static volatile String GB_D_PLUGIN_WHY = "可能是这次按离线跑（start 默认不下载），也可能是工程的插件仓库地址不对；两种情况下一步一样。";
    public static volatile String GB_D_OFFLINE_WHY = "start 默认不下载：先看缓存，缺就停，免得悄悄吃掉几百 MB。";
    public static volatile String GB_D_OFFLINE_STEP = "先 gradle action=probe 看缺哪几个坐标，再用 gradle action=fetch 开闸（一次上限 1 GB，到线停）。";
    public static volatile String GB_D_DEP = "有个依赖拉不到：%s";
    public static volatile String GB_D_DEP_WHY = "依赖不归我们管（无限集合），工程自己的仓库地址失效或没有缓存就会卡在这。";
    public static volatile String GB_D_DEP_STEP = "先联网再编一次让它进缓存；还不行就看是哪个坐标，改仓库地址，或让 AI 帮你找。";
    public static volatile String GB_D_NET = "下载的时候网断了（%s）。";
    public static volatile String GB_D_NET_ANY = "域名解析不了";
    public static volatile String GB_D_NET_WHY = "本机实测 GitHub 直连只有 18 KB/s，Google 的仓库偶尔也抽。";
    public static volatile String GB_D_NET_STEP = "换个网（或代理）再编一次；依赖进过缓存之后就不必联网了。国内常连不上谷歌仓，直接 gradle action=fetch source=aliyun 换镜像再试，不改工程。";
    public static volatile String GB_D_AAPT = "资源这一步挂了（aapt2 报错）。";
    public static volatile String GB_D_AAPT_WHY = "多半是某个资源名写错、或者引用了不存在的 drawable／string。";
    public static volatile String GB_D_AAPT_STEP = "看日志里 `error:` 那几行，是哪个文件哪一行；本机 aapt2 是 2.20-android-16。";
    public static volatile String GB_D_LICENSE = "SDK 许可没接受，构建被拦了。";
    public static volatile String GB_D_LICENSE_WHY = "平台和 build-tools 要 licenses 文件才算合法安装。";
    public static volatile String GB_D_LICENSE_STEP = "跑 chain action=status 看 licenses 在不在；不在就 chain action=install name=plat 重装一遍。";
    public static volatile String GB_D_TASK = "卡在任务 %s。";
    public static volatile String GB_D_TASK_WHY = "这是 Gradle 报的失败任务名，具体原因在上面几行。";
    public static volatile String GB_D_TASK_STEP = "单独跑这一块看细节：gradle action=start dir=… task=%s（换成你的工程目录）。";
    public static volatile String GB_KEY_HEAD = "\n--- 出错的那一段（Gradle 自己写的）---\n";
    public static volatile String GB_D_SIGN = "这是 release 版（正式发布用的），工程里没配签名口令，所以打不出来。";
    public static volatile String GB_D_SIGN_WHY = "debug 版用调试签名就行；release 版必须用工程自己的钥匙，还得有口令。";
    public static volatile String GB_D_SIGN_STEP = "换成 debug 版编：task=assembleDebug；真要出正式包，得先在工程里配好 signingConfigs（storeFile／storePassword／keyAlias／keyPassword）。";
    public static volatile String GB_D_TASKNF = "你说的任务名 %s 在这个工程里不存在。";
    public static volatile String GB_D_TASKNF_WHY = "Gradle 只认工程里声明过的任务，拼错一个字母都算不存在。";
    public static volatile String GB_D_TASKNF_STEP = "不写 task 就是默认的 assembleDebug；要看有哪些任务，可以让 AI 跑一次 %s 的 tasks，或先 gradle action=check 看模块。";
    public static volatile String GB_UNKNOWN = "这段报错我没认出来，不瞎猜。\n把上面「日志尾部」那几行发给我，或自己看全文：%s\n";

    // ═══════════ 构建路线标识与决策守则，2026-11-13 ═══════════
    public static volatile String RP_ROUTE_GD = "[Gradle] ";
    public static volatile String RP_ROUTE_JAVA = "[手工链] ";
    public static volatile String RP_ROUTE_JAVA_WHY = "（Java 布局：根目录 AndroidManifest.xml ＋ res ＋ src，不碰 Gradle，不用下载工具链）\n";
    public static volatile String RP_NEW_JAVA = "这是 Java 工程，走手工链，不需要 Gradle，也不用下工具链。要 Gradle 工程请复制一份现成的 Gradle 工程再改。\n";
    public static volatile String RP_BUILD_RULES = "\n两条链怎么分工\n1 判形态：有 settings.gradle 或 build.gradle 的是 Gradle 工程，用 gradle 工具；只有 AndroidManifest.xml 的是手工链工程，用 build；都没有就 build action=new 造一个\n2 手工链（build）：aapt2＋ecj＋d8，0 下载，几十秒出包；不认 build.gradle，不解析 dependencies，没有第三方生态\n3 Gradle（gradle）：认 build.gradle 与 dependencies，前提是本机已有 Gradle 环境（状态与补法见 chain）；依赖进缓存，下载量取决于依赖树\n4 两条链的产物都在，装到手机用 install 工具\n5 返回开头标 [手工链] 或 [Gradle]\n";
    public static volatile String MA_GD_BTN_INSTALL = "装 Gradle 环境";
    public static volatile String MA_GD_BTN_INSTALL_D = "下工具链约 395 MB，装完自动自检。慢是网的事，功能本身照跑。";
    public static volatile String MA_GD_BTN_VERIFY = "Gradle 自检";
    public static volatile String MA_GD_BTN_VERIFY_D = "真跑一遍 gradle 与 aapt2，看能不能用。";
    public static volatile String MA_GD_BTN_LOG = "Gradle 装料日志";
    public static volatile String MA_GD_BTN_LOG_D = "最近 40 行，看下载与解压在干什么。";
    public static volatile String MA_GD_ERR = "调不动 Chain：";

    // ═════════ 12-03 高级页精修：构建环境 ＋ 日志 ═════════
    public static volatile String MA_SEC_ENV = "构建环境";
    public static volatile String MA_ENV_HEAD_PLAN_FMT = "还差 %1$d 件 / 共 %2$d 件";
    public static volatile String MA_ENV_HEAD_ALL = "文件齐了，还差落进系统";
    public static volatile String MA_ENV_HEAD_READY = "构建环境已就位";
    public static volatile String MA_ENV_HEAD_DL_FMT = "正在下载 · 第 %1$d/%2$d 件";
    public static volatile String MA_ENV_HEAD_IN_FMT = "正在部署 · 第 %1$d/%2$d 件";
    public static volatile String MA_ENV_SUB_PLAN_FMT = "共 %1$d 个文件 · 缺 %2$s · 已校验 %3$d 件";
    public static volatile String MA_ENV_SUB_RUN_FMT = "整套 %1$d 个文件 · 这批 %2$s";
    public static volatile String MA_ENV_SUB_READY_FMT = "%1$d 个文件都在 · 料仓 %2$s";
    public static volatile String MA_ENV_SUB_NOSHX = "Shizuku 没连，判不出缺哪件；现在下会把整套走一遍";
    public static volatile String MA_ENV_STAT_FMT = "%1$d%% · %2$s/s · %3$s / %4$s · 剩 %5$s";
    public static volatile String MA_ENV_STAT_IN = "解包落位中，别切走";
    public static volatile String MA_ENV_STAT_READY = "全部校验通过 · 两档 Gradle ＋ 两个 platform ＋ aapt2";
    public static volatile String MA_ENV_STAT_PLAN_FMT = "已校验 %1$d / %2$d 件";
    public static volatile String MA_ENV_SUB_ALL_FMT = "%1$d 个文件都在 · 已校验 %2$d 件";
    public static volatile String MA_ENV_STAT_ALL = "文件都齐了，下一步就是部署";
    public static volatile String MA_ENV_ITEM_FMT = "当前件：%s";
    public static volatile String MA_ENV_ITEM_READY = "运行时 /data/local/tmp/reticle";
    public static volatile String MA_ENV_ITEM_PLAN = "AI 下好的件丢进 .inbox 也认，按 sha256";
    public static volatile String MA_ENV_BTN_DL = "下载构建环境所需的文件";
    public static volatile String MA_ENV_BTN_DL_D = "只取料并校验 sha256，不落系统。约 %s，慢就换源。";
    public static volatile String MA_ENV_BTN_STOP = "停止";
    public static volatile String MA_ENV_BTN_STOP_D = "停在当前件，残件留着，下次接着下。";
    public static volatile String MA_ENV_BTN_STOPPING = "正在停…";
    public static volatile String MA_ENV_BTN_GO = "安装构建环境";
    public static volatile String MA_ENV_BTN_GO_D = "解包落进 /data/local/tmp/reticle，铺启动器与说明书。";
    public static volatile String MA_ENV_BTN_GO_OFF_D = "文件还没校验齐，先下载。";
    public static volatile String MA_ENV_BTN_DL_DONE = "文件已下好并校验";
    public static volatile String MA_ENV_BTN_DL_DONE_D = "点下面的安装，把它铺到机器上。";
    public static volatile String MA_ENV_BTN_REDEPLOY = "重新部署";
    public static volatile String MA_ENV_BTN_REDEPLOY_D = "环境已在，重铺脚本与软链，不动料仓。";
    public static volatile String MA_ENV_DLG_T = "下载慢的话";
    public static volatile String MA_ENV_DLG_C = "如果下载速度较慢，建议找你自己的 AI，让他寻找其他源下载。\n他会知道该把文件放哪里的，应该吧。\n\n放这里：/sdcard/Reticle/chain/.inbox\n按 sha256 认，文件名随便。";
    public static volatile String MA_ENV_DLG_OK = "知道了";
    public static volatile String MA_ENV_MSG_START = "开始下载，进度在这儿和通知栏";
    public static volatile String MA_ENV_MSG_STOPPING = "正在停…";
    public static volatile String MA_ENV_MSG_STOPPED = "已停，残件留着下次续";
    public static volatile String MA_ENV_MSG_NEED_SHX = "装环境要 Shizuku：解包落位走 shell 身份";
    public static volatile String MA_ENV_MSG_GO = "开始部署，别切走";
    public static volatile String MA_ENV_MSG_DONE = "构建环境就位";
    public static volatile String MA_ENV_MSG_FAIL = "没装完：";
    public static volatile String MA_ENV_MSG_BUSY = "上一次还在跑，等它完";
    public static volatile String MA_ENV_MSG_JUMP = "环境在「高级 · 构建环境」那块补，点下载就行";
    public static volatile String MA_ENV_ERR_FMT = "下载没能起来：%s";
    // ═════════ 12-04 高级页：识图卡（OCR 两档引擎） ═════════
    public static volatile String MA_SEC_OCR = "OCR";
    public static volatile String MA_OCR_HEAD_ML = "ML Kit 中文在校";
    public static volatile String MA_OCR_HEAD_ML_D = "随包离线，不下载也能认；小字与密集排版弱一档";
    public static volatile String MA_OCR_HEAD_RAPID = "RapidOCR 在跑";
    public static volatile String MA_OCR_HEAD_RAPID_D = "PP-OCRv5 mobile · 三件模型都在本地";
    public static volatile String MA_OCR_HEAD_IDLE = "RapidOCR 装好了，没启用";
    public static volatile String MA_OCR_HEAD_IDLE_D = "把下面那颗胶囊切过去就生效";
    public static volatile String MA_OCR_HEAD_DL = "正在下载 · 第 %1$d/%2$d 件";
    public static volatile String MA_OCR_HEAD_DL_D = "三件合计 %1$s，断了下一次接着下";
    public static volatile String MA_OCR_SUB_IDLE_FMT = "缺 %1$d 件 · 合计 %2$s";
    public static volatile String MA_OCR_SUB_READY_FMT = "占用 %1$s · 模型在 %2$s";
    public static volatile String MA_OCR_STAT_RUN_FMT = "%1$d%% · %2$s/s · %3$s / %4$s";
    public static volatile String MA_OCR_STAT_ML = "当前引擎：ML Kit 中文 · 离线随包";
    public static volatile String MA_OCR_STAT_RAPID = "当前引擎：RapidOCR · 本地 ONNX 推理";
    public static volatile String MA_OCR_STAT_IDLE = "当前引擎：ML Kit 中文 · RapidOCR 待启用";
    public static volatile String MA_OCR_STAT_FAIL_FMT = "RapidOCR 起不来，已回 ML Kit：%s";
    public static volatile String MA_OCR_PK_T = "引擎";
    public static volatile String MA_OCR_PK_D = "RapidOCR 中文强一档，代价是 28.9 MB 模型与首次下载。";
    public static volatile String[] MA_OCR_OPTS = {"ML Kit 中文", "RapidOCR"};
    public static volatile String MA_OCR_BTN_DL = "下载识图模型";
    public static volatile String MA_OCR_BTN_DL_D = "整套约 %s，走 modelscope，可续传。";
    public static volatile String MA_OCR_BTN_STOP = "停止";
    public static volatile String MA_OCR_BTN_STOP_D = "停在当前件，残件留着下次续。";
    public static volatile String MA_OCR_BTN_AGAIN = "补下缺的件";
    public static volatile String MA_OCR_BTN_AGAIN_D = "缺哪件补哪件，已有的不重下。";
    public static volatile String MA_OCR_BTN_DEL = "删除模型";
    public static volatile String MA_OCR_BTN_DEL_D = "腾出 %s，回到 ML Kit。";
    public static volatile String MA_OCR_SW_T = "英文增强";
    public static volatile String MA_OCR_SW_D = "英文行再用专用模型认一遍，两条结果谁的分高用谁。";
    public static volatile String MA_OCR_SW_OFF_D = "先下载模型（整套多 7.9 MB）";
    public static volatile String MA_OCR_MSG_EN_ON = "英文增强已开";
    public static volatile String MA_OCR_MSG_EN_OFF = "英文增强已关";
    public static volatile String MA_OCR_ERR_EN_FMT = "英文模型起不来：%s";
    public static volatile String MA_OCR_LEAD = "只做认字，不做描述；整屏一次一到两秒。";
    public static volatile String MA_OCR_MSG_START = "开始下载识图模型，进度在这儿";
    public static volatile String MA_OCR_MSG_DONE = "识图模型就位，已切到 RapidOCR";
    public static volatile String MA_OCR_MSG_FAIL = "没下完：";
    public static volatile String MA_OCR_MSG_DEL = "模型已删，回到 ML Kit";
    public static volatile String MA_OCR_MSG_BUSY = "上一次还在跑，等它完";
    public static volatile String MA_OCR_MSG_STOPPED = "已停，残件留着下次续";
    public static volatile String MA_OCR_MSG_SWITCH = "已切到 RapidOCR";
    public static volatile String MA_OCR_MSG_SWITCH_ML = "已切回 ML Kit";
    public static volatile String MA_OCR_ERR_FMT = "下载没能起来：%s";
    public static volatile String MA_OCR_MSG_NEED_DL = "RapidOCR 还没装，先下载模型";
    public static volatile String MA_OCR_DLG_T = "模型从哪儿来";
    public static volatile String MA_OCR_DLG_C = "四件 ONNX 共 28.9 MB，从 modelscope 的 RapidAI/RapidOCR 仓取，按 sha256 校验。\n断了能接着下，残件留在 ocr-model 里。";
    public static volatile String MA_OCR_DLG_OK = "知道了";
    public static volatile String MA_DLG_CANCEL = "取消";
    public static volatile String MA_OCR_DLG_DEL_T = "删除识图模型";
    public static volatile String MA_OCR_DLG_DEL_C = "删掉 %s 的三件模型，回到 ML Kit。下次要用得重新下。";
    public static volatile String MA_OCR_DLG_DEL_OK = "删除";
    // ═════════ 12-04 高级页：note 参数（每次工具调用跟一句说明） ═════════
    public static volatile String MA_NOTE_T = "note 参数";
    public static volatile String MA_NOTE_SUB = "每次调用都附一句说明";
    public static volatile String MA_NOTE_SW_T = "要求 AI 写 note";
    public static volatile String MA_NOTE_SW_D = "开＝每个工具的参数表里都有 note 且必填；关＝不出现，省一点常驻上下文。";
    public static volatile String MA_NOTE_LEAD = "note 是跟着每次工具调用的那一句说明。开着时每个工具都有它且必填，描述要求用你对话的语言写——通知栏里显示的就是这一句，比自动摘要准。\n关掉后参数表里没有 note，AI 不用写，通知退回按参数自动生成的摘要。\n改完立刻生效，AI 下一次取工具列表就看到，不用重启服务。会话进行中尽量别来回拨：工具面一变，客户端那边的上下文缓存会整段作废。";
    public static volatile String MA_NOTE_EG = "例：note＝「查一下相册里有几张图」。";
    // ═══════════ 产物目录（12-09）═══════════
    // 落点固定：film 与 render 各自一个子目录，out 只收文件名。
    public static volatile String MA_PROD_T = "产物";
    public static volatile String MA_PROD_SUB = "film 与 render 落在哪、占多少、怎么清";
    public static volatile String MA_PROD_CAP = "film %d 个 · render %d 个";
    public static volatile String MA_PROD_DIR = "落点：film %s，render %s";
    public static volatile String MA_PROD_FILM = "film：%s";
    public static volatile String MA_PROD_RENDER = "render：%s";
    public static volatile String MA_PROD_LINE = "%d 个文件，共 %s（成品 %d 个 %s，中间件 %d 个 %s）";
    public static volatile String MA_PROD_ORPHAN = "，另有 %d 个不属于任何单的文件 %s";
    public static volatile String MA_PROD_LEAD = "清中间件只删 .log、.diag、.state 与出片单的抽帧 PNG，成品一个不动；preview 单的 PNG 算成品，也留着。";
    public static volatile String MA_PROD_CLEAN = "清中间件";
    public static volatile String MA_PROD_CLEAN_SUB = "抽帧也一起清，成品留着";
    public static volatile String MA_PROD_CLEANED = "已清 %d 个中间件，共 %s";
    // ═════════ 12-09 高级页：渲染预热（自动预热开关＋机制说明） ═════════
    public static volatile String MA_PREHEAT_T = "渲染预热";
    public static volatile String MA_PREHEAT_SUB = "film 与 render 的窗口要先建好，工具调用才不用等";
    public static volatile String MA_PREHEAT_SW_T = "进入应用时自动预热";
    public static volatile String MA_PREHEAT_SW_ON = "开：打开 Reticle、首页静置后，自动把 film 与 render 的窗口建好。";
    public static volatile String MA_PREHEAT_SW_OFF = "关：不自动起窗口。窗口被回收时，功能页会出现预热胶囊，要手动点。";
    public static volatile String MA_PREHEAT_MECH = "film 出片、render 出图，都要一个带窗口令牌的 Activity 来挂 WebView。窗口没建好时调用工具，Reticle 会回「窗口被回收」，得先预热：功能页的预热胶囊，或打开下面这个开关让它自己建。预热就是提前跑一小单，把窗口与 WebView 立起来待命，之后工具调用直接复用。";
    public static volatile String MA_PREHEAT_RISK = "代价：预热会新起一个透明任务，首页会被 pause 一下。开屏刚落地的瞬间起窗口，有低概率撞上你上滑进后台，表现为页面抽搐、透明窗口从图标飞出来、最近任务卡片短暂变成「Reticle 渲染」。所以默认关闭，想自动就自己打开。";
    public static volatile String MA_PREHEAT_TOAST_ON = "已开启自动预热，下次进入应用生效。";
    public static volatile String MA_PREHEAT_TOAST_OFF = "已关闭自动预热。";
    // ═════════ 12-04 高级页：关于 Reticle（许可／作者／手册，正文在 Docs.java） ═════════
    public static volatile String ABT_T = "关于 Reticle";
    public static volatile String ABT_SUB = "许可 · 作者 · 手册";
    public static volatile String ABT_LIC_T = "开源许可";
    public static volatile String ABT_LIC_D = "随包分发的第三方组件与各自的许可";
    public static volatile String ABT_AUTHOR_T = "关于作者";
    public static volatile String ABT_AUTHOR_D = "谁做的，怎么联系";
    public static volatile String ABT_MANUAL_T = "使用手册";
    public static volatile String ABT_MANUAL_D = "权限、连接、全部工具与手势";
    public static volatile String MA_SEC_LOG = "日志";
    public static volatile String MA_LOG_BTN_ALL = "看全部（近 1000 条）";
    public static volatile String MA_LOG_DLG_T = "构建日志";
    public static volatile String MA_LOG_DLG_N_FMT = "最近 %d 条，装料、下载、部署都在这儿";
    public static volatile String MA_LOG_LIVE_NONE = "（还没有日志，动上面的按钮就有了）";

    // 后端与通知那两句（12-03 先下后装）
    public static volatile String RC_DL_PART = "有几件没成：%s";
    public static volatile String NT_ENV_STOP_T = "构建环境 · 已停";
    public static volatile String NT_ENV_READY_T = "文件已下好，点安装落进机器";
    public static volatile String ENV_BUSY_FMT = "上一次还在跑，已经 %d 秒了";
    public static volatile String ENV_DEPLOY_LABEL = "铺运行时与脚本";


    // ═══════════ 液态玻璃实验页 ═══════════
    public static volatile String GL_TITLE = "玻璃实验";
    public static volatile String GL_HINT = "按住下面那条玻璃，左右拖";
    public static volatile String[] GL_ROWS = {
            "相册　　今天 12 张",
            "日历　　下午 3 点 评审",
            "计时器　　25:00 专注",
            "指南针　　东偏北 42 度",
            "备忘录　　三条待办",
            "设置　　显示与亮度",
            "下载　　2 个任务",
            "存储　　已用 141 GB"
    };

    // ═══════════ 接手体检，gradle action=adopt，2026-11-17 ═══════════
    public static volatile String AD_NO_DIR = "！没给工程目录";
    public static volatile String AD_NOT_GRADLE = "！这个目录没有 settings.gradle 也没有 build.gradle：%s\n它不是 Gradle 工程，体检无从谈起。要造一个先 gradle action=new；只有 AndroidManifest 的 Java 工程走手工链 build。";
    public static volatile String AD_FAIL = "！接手体检没跑完：";
    public static volatile String AD_HEAD = "接手体检 · %s\n";
    public static volatile String AD_NO_SETTINGS = "　！这个目录没有 settings.gradle，多半是子模块。接手指到工程根那一层（含 settings.gradle 的目录），画像才全；现在按单模块扫。\n";
    public static volatile String AD_PROFILE = "　AGP %s（%s）· compileSdk %s · minSdk %s · %d 个模块 · %s\n";
    public static volatile String AD_DEPS = "　依赖 %d 条 · %s · %s\n";
    public static volatile String AD_DUNNO = "读不到";
    public static volatile String AD_AGP_UNK = "版本读不到";
    public static volatile String AD_TIER1 = "一档，Gradle 9.9.1＋platform 37";
    public static volatile String AD_TIER2 = "二档，Gradle 8.14＋platform 36";
    public static volatile String AD_TIER_OLD = "偏低，本机编不了";
    public static volatile String AD_LANG_JAVA = "纯 Java";
    public static volatile String AD_LANG_KT = "带 Kotlin";
    public static volatile String AD_LANG_KTC = "带 Kotlin 与 Compose";
    public static volatile String AD_LOCK_YES = "锁 %d 行";
    public static volatile String AD_LOCK_NO = "没锁";
    public static volatile String AD_CAT_YES = "有版本表";
    public static volatile String AD_CAT_NO = "无版本表";
    public static volatile String AD_HIT_HEAD = "\n【撞】不改就编不过，%d 条\n";
    public static volatile String AD_HIT_HEAD_1 = "\n【撞】不改就编不过\n";
    public static volatile String AD_RISK_HEAD = "\n【险】编得过，但会咬人，%d 条\n";
    public static volatile String AD_ITEM = "· %s\n　为什么：%s\n　下一步：%s\n";
    public static volatile String AD_OK_HEAD = "\n【没撞】%s\n";
    public static volatile String AD_DOT = " · ";
    public static volatile String AD_CLEAN = "\n【没撞】该判的五条全过，这个工程本机能接，直接 start 就行。\n";
    public static volatile String AD_NEXT = "下一步：gradle action=check 看本机缺什么（哪一档、JDK／Gradle／SDK 齐不齐），缺料先 probe 再 fetch，齐了直接 start。\n";

    public static volatile String AD_OLD_T = "AGP 低于 8.4，本机两档都接不住";
    public static volatile String AD_OLD_WHY = "本机只有两档启动器：9.x 配 platform 37，8.4 到 8.13 配 platform 36。再往下没有对应的件。";
    public static volatile String AD_OLD_STEP = "两条路：一，把工程的 AGP 升到 8.4 以上，顺手改 gradle-wrapper；二，用手工链 build 出包，手工链认 AndroidManifest 的 Java 工程，不认 build.gradle。";
    public static volatile String AD_OLD_TAIL = "其余五条判据等这一关过了再看，现在报也是白报。\n";

    public static volatile String AD_SDK_T = "清单里写了 <uses-sdk>，AGP 9 直接编不过";
    public static volatile String AD_SDK_WHY = "AGP 9 的清单合并只认 build.gradle 里的 minSdk／targetSdk，工程自己写的一段是硬错，报 Manifest merger failed，后面跟的常常是别的模块名，很容易看岔。";
    public static volatile String AD_SDK_WHY8 = "现在是 AGP 8，还编得过；升到 9 会直接报 Manifest merger failed，早删早省事。";
    public static volatile String AD_SDK_STEP = "删掉 AndroidManifest.xml 里那一行 <uses-sdk …/>，两个数字搬进模块 build.gradle 的 defaultConfig；源码树不用留它。";

    public static volatile String AD_SRC_T = "sourceSets 里塞了 provider 或 map，AGP 9 不收";
    public static volatile String AD_SRC_WHY = "AGP 9 不许 java.srcDirs() 收到 Provider，一写就失败；android.sourceset.disallowProvider=false 是弃用开关，不是解法。";
    public static volatile String AD_SRC_WHY8 = "现在是 AGP 8 还收，升到 9 就翻脸；这一条正是接手别人的工程才撞得到的。";
    public static volatile String AD_SRC_STEP = "srcDirs 改回字符串路径；要生成目录的，把生成做成一个 task，再用 preBuild.dependsOn 挂上去，别把 Provider 直接塞进 sourceSets。";
    public static volatile String AD_SRC_ALLOW_WHY = "工程开了 android.sourceset.disallowProvider=false 把它放行了。实测 AGP 9.5.1 上还灵、编得出来，但这是官方标了弃用的开关，换 AGP 版本就可能翻脸；生成目录还要靠 preBuild.dependsOn 手动挂，漏挂就编到上一轮的旧文件。";
    public static volatile String AD_SRC_ALLOW_STEP = "能不动就先不动，把这一条当提醒。要长期稳，就把生成目录改回字符串路径，或者把生成挪到 Gradle 之前的脚本里。";

    public static volatile String AD_ASSETS_T = "assets 的过滤写了不生效";
    public static volatile String AD_ASSETS_WHY = "assets.filter.exclude 编译不过，androidResources.ignoreAssetsPattern 写了也不顶用；两处实测包体一点没瘦，字体该在还在。";
    public static volatile String AD_ASSETS_STEP = "要剔文件交给 Sync 或 Copy 的 exclude，做成任务把筛过的 assets 落到 build 目录，sourceSets 指过去；别再指望这两句配置。";

    public static volatile String AD_VER_T = "版本号写在两个以上的地方";
    public static volatile String AD_VER_WHY = "一处改了另一处没改，产物版本与清单版本就对不上，发版脚本会直接停，装机时版本号也不听你的。";
    public static volatile String AD_VER_STEP = "留一处当唯一真源，建议 build.gradle 的 defaultConfig；其余改成从它读，gradle.properties 里的版本键删掉。";

    public static volatile String AD_LOCKER_T = "有依赖，但没有锁文件";
    public static volatile String AD_LOCKER_WHY = "版本会被传递依赖悄悄拽走；实测一个 animation 能把 foundation-layout 从 1.12.1 拽回 1.10.0，本地仓里没有就直接解析失败，报的还是一长串重复类。";
    public static volatile String AD_LOCKER_STEP = "模块 build.gradle 里加 dependencyLocking { lockAllConfigurations() }，跑一次 :app:dependencies --write-locks 生成 gradle.lockfile；以后加库减库都要重锁。";

    public static volatile String AD_OK_SDK = "清单不带 uses-sdk";
    public static volatile String AD_OK_SRC = "sourceSets 里没有 Provider";
    public static volatile String AD_OK_ASSETS = "没有失效的 assets 过滤";
    public static volatile String AD_OK_VER = "版本号单源";
    public static volatile String AD_OK_LOCK = "依赖有锁";

    // ═══════════ 工具显示（ToolTags · 2026-12-04 英文化）═══════════
    // 标签、动作名、簇名、摘要片段、shell 功能词；中文模式下就是上面这些表里原来的字。
    public static volatile String TT_L_SHELL = "执行命令";
    public static volatile String TT_L_SEE = "看屏幕";
    public static volatile String TT_L_ACT = "动手";
    public static volatile String TT_L_INPUT = "输入文字";
    public static volatile String TT_L_NOTIFY = "通知";
    public static volatile String TT_L_GRADLE = "编包";
    public static volatile String TT_L_INSTALL = "安装 APK";
    public static volatile String TT_L_FILE = "文件表格";
    public static volatile String TT_L_BUZZ = "震动";
    public static volatile String TT_L_STATUS = "状态";
    public static volatile String TT_L_HELP = "工具目录";
    public static volatile String TT_L_TAPTEXT = "按文字点";
    public static volatile String TT_L_WAITTEXT = "等文字";
    public static volatile String TT_L_SCROLL = "滚动";
    public static volatile String TT_L_PASTE = "粘贴";
    public static volatile String TT_L_SCROLLTO = "滚着找";
    public static volatile String TT_L_CHAIN = "批量动作";
    public static volatile String TT_L_RENDER = "渲染出图";
    public static volatile String TT_L_FILM = "逐帧出片";
    public static volatile String TT_V_FILM = "逐帧出片";

    public static volatile String TT_V_SHOT = "截图";
    public static volatile String TT_V_OCR = "识别文本";
    public static volatile String TT_V_UI = "查看控件";
    public static volatile String TT_V_TEXTS = "读取文字";
    public static volatile String TT_V_WINDOWS = "查看窗口";
    public static volatile String TT_V_TAP = "点击";
    public static volatile String TT_V_LONG = "长按";
    public static volatile String TT_V_SWIPE = "滑";
    public static volatile String TT_V_KEY = "点击按键";
    public static volatile String TT_V_SHEET_INFO = "表格概况";
    public static volatile String TT_V_SHEET_READ = "读取表格";
    public static volatile String TT_V_SHEET_QUERY = "查询表格";
    public static volatile String TT_V_SHEET_EXPORT = "导出表格";
    public static volatile String TT_V_SHEET_PREVIEW = "预览 PDF";
    public static volatile String TT_V_FILE_FIND = "查找文件";
    public static volatile String TT_V_FILE_DL = "下载文件";
    public static volatile String TT_V_GRADLE_ENV = "装构建环境";
    public static volatile String TT_V_GRADLE_CHECK = "检查构建环境";
    public static volatile String TT_V_RENDER_PDF = "渲染 PDF";
    public static volatile String TT_V_RENDER_HTML = "渲染 HTML";
    public static volatile String TT_V_RENDER_PNG = "渲染 PNG";
    public static volatile String TT_V_INSTALL = "安装 APK";

    public static volatile String TT_C_SEE = "看屏幕";
    public static volatile String TT_C_ACT = "动手";
    public static volatile String TT_C_MSG = "消息与自检";
    public static volatile String TT_C_FILE = "文件与表格";
    public static volatile String TT_C_PKG = "打包 App";
    public static volatile String TT_C_GRADLE = "Gradle";
    public static volatile String TT_C_RENDER = "出图";

    public static volatile String TT_W_A11Y = "需要无障碍服务（眼睛和手都靠它）——先开启 Reticle 的无障碍";
    public static volatile String TT_W_ENV = "需要构建环境：点下面的『一键准备环境』下载 android.jar（25.8MB，官方源）";
    public static volatile String TT_W_SHX = "环境齐了，能出包；但『装包』这一步要 shell 身份（Shizuku）——没通就装不上";
    // 12-09：构建类整簇灰掉的理由。缺这个权限，Home 会退到 App 私有目录，用户摸不到。
    public static volatile String TT_W_FILES = "缺「所有文件访问」：构建环境只能落在 App 私有目录，文件管理器碰不到，装好也用不上。点下面去开通";
    public static volatile String MA_TILE_FILES_SET = "去开通";
    public static volatile String RP_GRADLE_NOFILES = "缺「所有文件访问」权限：构建环境只能放在 App 私有目录，文件管理器和别的 App 都碰不到，装好也用不上。到「配置」页开通「所有文件访问」后重调一次。";

    public static volatile String TT_S_REGION = "指定区域";
    public static volatile String TT_S_FULL = "整屏";
    public static volatile String TT_S_LATEST = "最近产物";
    public static volatile String TT_S_PART = "一段";
    public static volatile String TT_S_FIND_SHEET = "找表格";
    public static volatile String TT_S_COUNT = "计数";
    public static volatile String TT_S_SUM = "求和";
    public static volatile String TT_S_QUERY = "查询";
    public static volatile String TT_S_HIDE = "内容不上屏（%d 字）";
    public static volatile String TT_S_FIND = "找「%s」";
    public static volatile String TT_S_UPTO = "最多 %s 个";
    public static volatile String TT_S_STEPS = "%s 步";
    public static volatile String TT_S_ALL = "全部";
    public static volatile String TT_S_DOWNLOAD = "下载";
    public static volatile String TT_S_SCRIPT = "脚本";
    public static volatile String TT_S_QUOTE = "「%s」";
    public static volatile String TT_S_FILM_ID = "查单 %s";
    public static volatile String TT_S_FILM_STOP = "停单";
    public static volatile String TT_S_FILM_RECENT = "最近 %s 单";

    public static volatile String TT_SH_READ = "读取文件";
    public static volatile String TT_SH_GREP = "查找内容";
    public static volatile String TT_SH_SPACE = "查看空间";
    public static volatile String TT_SH_WRITE = "修改文件";
    public static volatile String TT_SH_APP = "操作应用";
    public static volatile String TT_SH_PKG = "管理应用";
    public static volatile String TT_SH_SYS = "调用系统";
    public static volatile String TT_SH_SET = "修改设置";
    public static volatile String TT_SH_STAT = "读取系统状态";
    public static volatile String TT_SH_LOG = "读取日志";
    public static volatile String TT_SH_PROP = "读取系统属性";
    public static volatile String TT_SH_PS = "查看进程";
    public static volatile String TT_SH_KILL = "结束进程";
    public static volatile String TT_SH_NET = "网络请求";
    public static volatile String TT_SH_RUN = "运行脚本";
    public static volatile String TT_SH_WAIT = "等待";
    public static volatile String TT_SH_TIME = "读取时间";
    public static volatile String TT_SH_UNZIP = "解包";
    public static volatile String TT_SH_HASH = "计算校验";
    public static volatile String TT_SH_EXEC = "执行命令";

    // ═══════════ 形象与构建环境（2026-12-04 英文化）═══════════
    public static volatile String[] CF_HIDE_MODE = { "只留细条", "全隐", "只藏气泡" };
    public static volatile String BE_READY = "已就绪";
    public static volatile String BE_DOWNLOADING = "下载中 %s%%";
    public static volatile String BE_NONE = "未下载";
    public static volatile String BE_START = "开始下载";
    public static volatile String BE_DONE = "下载完成";
    public static volatile String BE_TITLE = "构建环境";
    public static volatile String BE_OK_T = "构建环境 · 完成";
    public static volatile String BE_BAD_T = "构建环境 · 没成";

}
