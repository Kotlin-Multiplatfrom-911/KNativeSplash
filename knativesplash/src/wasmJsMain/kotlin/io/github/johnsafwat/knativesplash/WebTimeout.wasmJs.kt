package io.github.johnsafwat.knativesplash

import kotlinx.browser.window
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
internal actual fun scheduleWebTimeout(delayMillis: Int, block: () -> Unit) {
    window.setTimeout(
        {
            block()
            null
        },
        delayMillis,
    )
}
