package ras.notopping.lock.hook

import android.util.Log
import ras.notopping.lock.ScrollTopConfig
import io.github.libxposed.api.XposedInterface.Chain
import io.github.libxposed.api.XposedInterface.ExceptionMode
import io.github.libxposed.api.XposedInterface.Hooker
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam

/**
 * HyperOS 3 status-bar scroll-to-top controller.
 *
 * SystemUI call chain:
 *   PhoneStatusBarView.onTouchEvent
 *     -> StatusBarLongPressGestureDetector.onSingleTapConfirmed / onDoubleTapEvent
 *       -> StatusBarClickTool.invokeInputManager(boolean isDoubleTap)
 *         -> MiuiInputManager.scrollToTop()
 *
 * `isDoubleTap` is the only argument, so intercepting at this single exit is
 * enough to implement both policies without touching touch-event dispatch.
 *
 * This module targets the legacy libxposed API 101, matching LSPosed API 101
 * (for example LSPosed 2.0.1 / build 7639). Do not switch the dependency to
 * API 102: those artifacts are not loadable by an API 101 framework.
 */
class HookEntry : XposedModule() {

    companion object {
        private const val TAG = "FuckScrollTopLegacy"
        private const val TARGET_PACKAGE = "com.android.systemui"
        private const val TARGET_CLASS = "com.miui.systemui.statusbar.StatusBarClickTool"
        private const val TARGET_METHOD = "invokeInputManager"
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (param.packageName != TARGET_PACKAGE) return

        try {
            val clazz = param.classLoader.loadClass(TARGET_CLASS)
            val method = clazz.getDeclaredMethod(
                TARGET_METHOD,
                Boolean::class.javaPrimitiveType,
            )

            hook(method)
                .setExceptionMode(ExceptionMode.PROTECTIVE)
                .intercept(object : Hooker {
                    override fun intercept(chain: Chain): Any? {
                        val isDoubleTap = chain.getArg(0) as? Boolean == true
                        val mode = runCatching {
                            getRemotePreferences(ScrollTopConfig.PREF_NAME)
                                .getInt(ScrollTopConfig.KEY_MODE, ScrollTopConfig.DEFAULT_MODE)
                        }.getOrDefault(ScrollTopConfig.DEFAULT_MODE)

                        if (!ScrollTopConfig.shouldBlock(mode, isDoubleTap)) {
                            return chain.proceed()
                        }

                        log(
                            Log.INFO,
                            TAG,
                            "Blocked scroll-to-top (doubleTap=$isDoubleTap, mode=$mode)",
                        )
                        return null
                    }
                })

            log(Log.INFO, TAG, "Hook installed: $TARGET_CLASS#$TARGET_METHOD(boolean)")
        } catch (t: Throwable) {
            log(Log.ERROR, TAG, "Hook install failed on $TARGET_CLASS#$TARGET_METHOD", t)
        }
    }
}
