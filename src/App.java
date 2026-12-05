package app.reticle;

import android.app.Application;

/** 进程里唯一该先跑的东西：把下巴那层光挂到窗口上 */
public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        try { Lang.load(this); } catch (Throwable t) { }   // 2026-12-04：语言的第一次落定，早于一切界面
        try { GlowPulse.install(this); } catch (Throwable t) { }
        try { OcrEng.init(this); } catch (Throwable t) { }
    }
}
