package ras.notopping.lock

/**
 * Shared configuration between the SystemUI hook and the settings UI.
 *
 * Keep these values stable: they are stored in LSPosed's remote preferences
 * group [PREF_NAME] and read from the hooked SystemUI process.
 */
object ScrollTopConfig {
    const val PREF_NAME = "default"
    const val KEY_MODE = "mode"

    /** Never scroll to top, whether the status bar was tapped once or twice. */
    const val MODE_BLOCK_ALL = 0

    /** Ignore a single tap and scroll to top only on a real double tap. */
    const val MODE_DOUBLE_TAP = 1

    /** Keeping double-tap behavior is the least surprising default. */
    const val DEFAULT_MODE = MODE_DOUBLE_TAP

    fun normalizeMode(mode: Int): Int =
        if (mode == MODE_BLOCK_ALL) MODE_BLOCK_ALL else MODE_DOUBLE_TAP

    /**
     * @param mode value read from the remote preferences
     * @param isDoubleTap the boolean argument SystemUI passes to
     *   `StatusBarClickTool.invokeInputManager`
     * @return true if the scroll-to-top action must be swallowed
     */
    fun shouldBlock(mode: Int, isDoubleTap: Boolean): Boolean =
        when (normalizeMode(mode)) {
            MODE_BLOCK_ALL -> true
            else -> !isDoubleTap
        }
}
