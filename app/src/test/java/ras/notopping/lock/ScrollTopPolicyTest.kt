package ras.notopping.lock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollTopPolicyTest {

    @Test
    fun blockAll_blocksSingleAndDoubleTap() {
        assertTrue(ScrollTopConfig.shouldBlock(ScrollTopConfig.MODE_BLOCK_ALL, isDoubleTap = false))
        assertTrue(ScrollTopConfig.shouldBlock(ScrollTopConfig.MODE_BLOCK_ALL, isDoubleTap = true))
    }

    @Test
    fun doubleTap_blocksSingleTapAndAllowsDoubleTap() {
        assertTrue(ScrollTopConfig.shouldBlock(ScrollTopConfig.MODE_DOUBLE_TAP, isDoubleTap = false))
        assertFalse(ScrollTopConfig.shouldBlock(ScrollTopConfig.MODE_DOUBLE_TAP, isDoubleTap = true))
    }

    @Test
    fun unknownMode_fallsBackToDoubleTap() {
        assertTrue(ScrollTopConfig.shouldBlock(2, isDoubleTap = false))
        assertFalse(ScrollTopConfig.shouldBlock(2, isDoubleTap = true))
    }
}
