package com.alertslider.macro.shizuku;

interface IShizukuUserService {
    String runShellCommand(String command);
    boolean launchShortcut(String packageName, String shortcutId, int userId);
    boolean launchComponent(String componentOrPackage);
    boolean launchDeepLink(String uri);
    String queryShortcutsJson(String targetPackage);
    void destroy();
}
