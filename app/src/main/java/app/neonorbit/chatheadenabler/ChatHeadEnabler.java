package app.neonorbit.chatheadenabler;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;

public class ChatHeadEnabler implements IXposedHookLoadPackage {
    public static final String PACKAGE = "com.facebook.orca";

    @Override
    public void handleLoadPackage(LoadPackageParam param) {
        if (param.packageName.equals(PACKAGE) && param.processName.equals(PACKAGE)) {
            try {
                registerHooks();
            } catch (Throwable throwable) {
                fallback(throwable);
            }
        }
    }

    private static void registerHooks() {
        Util.runOnApplication((context) -> {
            ChatHeadSettings.attach(context);
            var provider = new DataProvider(context);
            var mode = ChatHeadSettings.getMode(context);
            var methods = provider.getMethods();
            var hook = new XC_MethodReplacement() {
                private boolean reported;

                @Override protected Object replaceHookedMethod(MethodHookParam param) {
                    if (!reported) {
                        reported = true;
                        XposedBridge.log("ChatHeadEnabler: Messenger selected "
                                + (mode ? "bubbles" : "chat heads"));
                    }
                    return mode;
                }
            };
            methods.forEach(m -> XposedBridge.hookMethod(m, hook));
            XposedBridge.log("ChatHeadEnabler: registered " + methods.size() + " mode hook(s)");
        }, ChatHeadEnabler::fallback);
    }

    private static void fallback(Throwable throwable) {
        if (ChatHeadSettings.isDefault) {
            Util.applyUnstableHook();
        }
        ChatHeadSettings.markFallback();
        Log.warnFallback(throwable);
    }
}
