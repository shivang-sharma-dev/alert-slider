package com.alertslider.macro.shizuku;

import com.alertslider.macro.shizuku.ISliderCaptureCallback;

interface IShizukuUserService {
    String runShellCommand(String command);
    boolean launchShortcut(String packageName, String shortcutId, int userId);
    boolean launchComponent(String componentOrPackage);
    String queryShortcutsJson(String targetPackage);
    /** Returns one of the SliderCapture result codes. */
    int startSliderCapture(ISliderCaptureCallback callback);
    void stopSliderCapture(ISliderCaptureCallback callback);
    void destroy();
}
