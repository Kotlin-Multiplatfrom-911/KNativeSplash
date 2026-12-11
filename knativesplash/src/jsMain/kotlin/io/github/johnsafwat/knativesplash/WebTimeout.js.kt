package io.github.johnsafwat.knativesplash

import kotlinx.browser.window

internal actual fun scheduleWebTimeout(delayMillis: Int, block: () -> Unit) {
    window.setTimeout({ block() }, delayMillis)
}
