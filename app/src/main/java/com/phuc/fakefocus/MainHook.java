package com.phuc.fakefocus;

import android.app.Activity;
import android.view.View;
import android.view.Window;
import android.webkit.WebView;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static final String MODULE_PKG = "com.phuc.fakefocus";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (lpparam.packageName.equals("android")
                || lpparam.packageName.equals(MODULE_PKG)) {
            return;
        }

        XSharedPreferences prefs = new XSharedPreferences(MODULE_PKG, MainActivity.PREF_NAME);
        prefs.reload();

        if (!prefs.getBoolean(lpparam.packageName, false)) {
            return;
        }

        XposedBridge.log("[AlwaysFocus] Kích hoạt Fake Focus cho: " + lpparam.packageName);

        try {
            XposedHelpers.findAndHookMethod(
                View.class,
                "hasWindowFocus",
                XC_MethodReplacement.returnConstant(true)
            );
        } catch (Throwable ignored) {}

        try {
            XposedHelpers.findAndHookMethod(
                Activity.class,
                "hasWindowFocus",
                XC_MethodReplacement.returnConstant(true)
            );
        } catch (Throwable ignored) {}

        try {
            XposedHelpers.findAndHookMethod(
                Activity.class,
                "onWindowFocusChanged",
                boolean.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        param.args[0] = true;
                    }
                }
            );
        } catch (Throwable ignored) {}

        try {
            XposedHelpers.findAndHookMethod(
                View.class,
                "onWindowFocusChanged",
                boolean.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        param.args[0] = true;
                    }
                }
            );
        } catch (Throwable ignored) {}

        try {
            XposedHelpers.findAndHookMethod(
                Window.class,
                "isActive",
                XC_MethodReplacement.returnConstant(true)
            );
        } catch (Throwable ignored) {}

        try {
            XposedHelpers.findAndHookMethod(
                WebView.class,
                "onPause",
                XC_MethodReplacement.DO_NOTHING
            );
            XposedHelpers.findAndHookMethod(
                WebView.class,
                "pauseTimers",
                XC_MethodReplacement.DO_NOTHING
            );
        } catch (Throwable ignored) {}
    }
}
