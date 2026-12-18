@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.device

import coach.data.DeviceClock

/** Hora y fecha local del dispositivo. */
internal object BrowserClock : DeviceClock {
    override fun now(): Long = nowMillis().toLong()

    override fun today(): String = localToday()
}

private fun nowMillis(): Double = js("Date.now()")

/** «2026-11-26» en la zona horaria del dispositivo. */
private fun localToday(): String = js(
    "(() => { const d = new Date(); return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + " +
        "String(d.getDate()).padStart(2, '0'); })()",
)
