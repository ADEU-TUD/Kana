package io.github.thepytales.llmhub

import org.junit.jupiter.api.extension.Extension
import java.io.File
import java.nio.file.Files

/**
 * Every test JVM gets its own data folder (`-Dadeu.data`) before the first test class runs: loaded by JUnit on its own
 * (META-INF/services, junit-platform.properties). Without it, a test that touched `Paths` before one of the tests had set
 * the property sent the whole JVM into the real Kana-Ordner in the home folder – settings changed by tests (Kana lernt
 * nicht, Gedächtnis aus) stayed there for the next run and the user's own app (LoraCorrectionsTest, LoraRound2Test
 * failed from the second run on).
 */
class TestDataFolder : Extension {
    init {
        if (System.getProperty("adeu.data").isNullOrBlank()) {
            val base = Files.createTempDirectory("kana-tests").toFile()
            System.setProperty("adeu.data", File(base, "daten").absolutePath)
            Runtime.getRuntime().addShutdownHook(Thread { base.deleteRecursively() })
        }
    }
}
