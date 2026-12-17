package io.github.thepytales.llmhub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sun.jna.Native
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Ob das System Animationen ausgeschaltet hat (Android hat seine eigene Fassung dieser Datei):
 * - **Windows**: *Einstellungen › Barrierefreiheit › Visuelle Effekte › Animationseffekte* (`SPI_GETCLIENTAREAANIMATION`),
 * - **macOS**: *Bedienungshilfen › Anzeige › Bewegung reduzieren* (`com.apple.universalaccess reduceMotion`),
 * - **Linux (GNOME)**: `org.gnome.desktop.interface enable-animations`.
 * Wird beim Start und danach regelmäßig gelesen (Windows alle 10 s, sonst jede Minute, dort startet es ein Programm),
 * damit eine Änderung ohne Neustart greift.
 */
@Composable
fun rememberSystemReducedMotion(): Boolean {
    var off by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            off = withContext(Dispatchers.IO) { SystemMotion.animationsOff() }
            delay(SystemMotion.intervalMs)
        }
    }
    return off
}

internal object SystemMotion {
    private val os = System.getProperty("os.name").orEmpty().lowercase()

    private interface User32 : StdCallLibrary {
        fun SystemParametersInfo(uiAction: Int, uiParam: Int, pvParam: IntByReference, fWinIni: Int): Boolean
    }

    private const val SPI_GETCLIENTAREAANIMATION = 0x1042

    val intervalMs: Long get() = if (os.startsWith("windows")) 10_000 else 60_000

    private val user32: User32? by lazy {
        if (!os.startsWith("windows")) null
        else runCatching { Native.load("user32", User32::class.java, W32APIOptions.DEFAULT_OPTIONS) }.getOrNull()
    }

    fun animationsOff(): Boolean = runCatching {
        when {
            os.startsWith("windows") -> {
                val on = IntByReference(1)
                user32?.SystemParametersInfo(SPI_GETCLIENTAREAANIMATION, 0, on, 0) == true && on.value == 0
            }
            os.contains("mac") -> read("defaults", "read", "com.apple.universalaccess", "reduceMotion") == "1"
            else -> read("gsettings", "get", "org.gnome.desktop.interface", "enable-animations") == "false"
        }
    }.getOrDefault(false)

    private fun read(vararg command: String): String? {
        val p = ProcessBuilder(*command).redirectErrorStream(true).start()
        if (!p.waitFor(2, TimeUnit.SECONDS)) { p.destroyForcibly(); return null }
        return p.inputStream.bufferedReader().readText().trim()
    }
}
