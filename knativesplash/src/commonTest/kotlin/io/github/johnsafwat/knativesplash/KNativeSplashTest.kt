package io.github.johnsafwat.knativesplash

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KNativeSplashTest {
    private lateinit var fakeDriver: FakePlatformSplashDriver

    @BeforeTest
    fun setUp() {
        fakeDriver = FakePlatformSplashDriver()
        KNativeSplash.setDriverForTesting(fakeDriver)
    }

    @AfterTest
    fun tearDown() {
        KNativeSplash.resetForTesting()
    }

    @Test
    fun preserveAndCloseTransitionsThroughLifecycle() {
        assertEquals(SplashState.INITIAL, KNativeSplash.state)
        assertFalse(KNativeSplash.isVisible)

        KNativeSplash.preserve()
        assertEquals(SplashState.VISIBLE, KNativeSplash.state)
        assertTrue(KNativeSplash.isVisible)
        assertEquals(1, fakeDriver.preserveCount)

        var closedCallbackCount = 0
        KNativeSplash.close(
            animation = CloseAnimation.SLIDE_UP,
            durationMillis = 450L,
            onClosed = { closedCallbackCount++ },
        )

        assertEquals(SplashState.CLOSING, KNativeSplash.state)
        assertFalse(KNativeSplash.isVisible)
        assertEquals(1, fakeDriver.closeCalls.size)
        assertEquals(CloseAnimation.SLIDE_UP, fakeDriver.closeCalls.single().animation)
        assertEquals(450L, fakeDriver.closeCalls.single().durationMillis)
        assertEquals(0, closedCallbackCount)

        fakeDriver.completePendingClose()

        assertEquals(SplashState.CLOSED, KNativeSplash.state)
        assertEquals(1, closedCallbackCount)
    }

    @Test
    fun callingCloseMultipleTimesIsIdempotent() {
        KNativeSplash.preserve()

        var firstCallback = 0
        var secondCallback = 0
        var thirdCallback = 0

        KNativeSplash.close(CloseAnimation.FADE) { firstCallback++ }
        KNativeSplash.close(CloseAnimation.NONE) { secondCallback++ }

        assertEquals(1, fakeDriver.closeCalls.size)
        assertEquals(0, firstCallback)
        assertEquals(0, secondCallback)

        fakeDriver.completePendingClose()
        assertEquals(1, firstCallback)
        assertEquals(1, secondCallback)

        // Calling close() again after CLOSED should invoke callback immediately without driver call
        KNativeSplash.close(CloseAnimation.SCALE_OUT) { thirdCallback++ }
        assertEquals(1, fakeDriver.closeCalls.size)
        assertEquals(1, thirdCallback)
    }

    @Test
    fun preserveAfterCloseIsSafeNoOp() {
        KNativeSplash.close(CloseAnimation.NONE)
        fakeDriver.completePendingClose()
        assertEquals(SplashState.CLOSED, KNativeSplash.state)

        KNativeSplash.preserve()
        assertEquals(SplashState.CLOSED, KNativeSplash.state)
        assertEquals(0, fakeDriver.preserveCount)
    }

    @Test
    fun addOnClosedListenerFiresWhenClosedAndImmediatelyAfter() {
        var beforeCount = 0
        var afterCount = 0

        KNativeSplash.addOnClosedListener { beforeCount++ }
        assertEquals(0, beforeCount)

        KNativeSplash.close()
        fakeDriver.completePendingClose()
        assertEquals(1, beforeCount)

        KNativeSplash.addOnClosedListener { afterCount++ }
        assertEquals(1, afterCount)
    }

    @Test
    fun closeOptionsValidatesDurationAndNoneCoercion() {
        assertFailsWith<IllegalArgumentException> {
            CloseOptions(durationMillis = -1L)
        }

        val noneOptions = CloseOptions(animation = CloseAnimation.NONE, durationMillis = 500L)
        assertEquals(0L, noneOptions.effectiveDurationMillis)

        val fadeOptions = CloseOptions(animation = CloseAnimation.FADE, durationMillis = 250L)
        assertEquals(250L, fadeOptions.effectiveDurationMillis)
    }

    @Test
    fun splashColorParsesRgbRrggbbAndAarrggbb() {
        assertEquals(SplashColor(255, 255, 0, 170), SplashColor.parse("#f0a"))
        assertEquals(SplashColor(255, 18, 52, 86), SplashColor.parse("#123456"))
        assertEquals(SplashColor(128, 18, 52, 86), SplashColor.parse("80123456"))
        assertEquals(SplashColor.BLACK, SplashColor.parseOrDefault("not-a-color", SplashColor.BLACK))

        assertFailsWith<IllegalArgumentException> {
            SplashColor.parse("#12345")
        }
    }

    private class FakePlatformSplashDriver : PlatformSplashDriver {
        var preserveCount: Int = 0
        val closeCalls: MutableList<CloseOptions> = mutableListOf()
        private var pendingFinish: (() -> Unit)? = null

        override fun preserve() {
            preserveCount++
        }

        override fun close(options: CloseOptions, onFinished: () -> Unit) {
            closeCalls += options
            pendingFinish = onFinished
        }

        fun completePendingClose() {
            val callback = pendingFinish
            pendingFinish = null
            callback?.invoke()
        }
    }
}
