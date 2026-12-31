package com.ahin042.exitcoderoast.message

import com.intellij.DynamicBundle
import com.intellij.openapi.application.PathManager
import java.io.IOException
import java.nio.file.Path
import java.util.Locale
import kotlin.io.path.readText

/** A language of the notifications. [code] is the content of the settings file. */
enum class Language(val code: String) {
    KOREAN("ko"),
    ENGLISH("en");

    companion object {
        /** Everything that the plugin stores. */
        val settingsDirectory: Path get() = PathManager.getConfigDir().resolve("exit-code-roast")

        /** The `error` command writes the settings file at any time, so it is read for every notification. */
        val current: Language get() = read(settingsDirectory.resolve("language"))

        /** Follows the language of the IDE when nobody has chosen a language yet. */
        internal fun read(file: Path, ideLocale: Locale = DynamicBundle.getLocale()): Language {
            val ideLanguage = if (ideLocale.language == KOREAN.code) KOREAN else ENGLISH
            val code = try {
                file.readText().trim()
            } catch (_: IOException) {
                return ideLanguage
            }
            return entries.find { it.code == code } ?: ideLanguage
        }
    }
}
