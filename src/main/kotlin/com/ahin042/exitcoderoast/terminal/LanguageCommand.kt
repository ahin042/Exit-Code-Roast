package com.ahin042.exitcoderoast.terminal

import com.ahin042.exitcoderoast.message.Language
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.project.Project
import com.intellij.platform.eel.EelDescriptor
import com.intellij.platform.eel.provider.LocalEelDescriptor
import org.jetbrains.plugins.terminal.LocalTerminalCustomizer
import java.io.File
import java.io.IOException
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.readBytes
import kotlin.io.path.writeBytes

/**
 * Adds the command `error in english` and `error in korea` to the terminal of the IDE.
 * Loaded only when the Terminal plugin is available.
 */
class LanguageCommand : LocalTerminalCustomizer() {
    override fun customizeCommandAndEnvironment(
        project: Project,
        workingDirectory: String?,
        shellCommand: List<String>,
        envs: MutableMap<String, String>,
        eelDescriptor: EelDescriptor,
    ): List<String> {
        // Shells in WSL or a container cannot run the command.
        if (eelDescriptor == LocalEelDescriptor) {
            try {
                addToPath(envs, install(Language.settingsDirectory))
            } catch (e: IOException) {
                logger<LanguageCommand>().warn("The error command is not available", e)
            }
        }
        return shellCommand
    }

    internal companion object {
        private val SCRIPTS = listOf("error", "error.cmd")

        /** Writes the scripts and returns their directory. They store the language in [settingsDirectory]. */
        @Synchronized
        fun install(settingsDirectory: Path): Path {
            val directory = settingsDirectory.resolve("bin").createDirectories()
            for (name in SCRIPTS) {
                val content = checkNotNull(LanguageCommand::class.java.getResourceAsStream("/terminal/$name")) {
                    "Missing script: $name"
                }.use { it.readBytes() }
                val file = directory.resolve(name)
                if (!file.exists() || !file.readBytes().contentEquals(content)) file.writeBytes(content)
                file.toFile().setExecutable(true)
            }
            return directory
        }

        /** Other commands with the same name take precedence. */
        fun addToPath(envs: MutableMap<String, String>, directory: Path) {
            // It is called Path on Windows.
            val key = envs.keys.find { it.equals("PATH", ignoreCase = true) } ?: "PATH"
            val path = envs[key] ?: System.getenv("PATH")
            envs[key] = listOfNotNull(path, directory.toString()).joinToString(File.pathSeparator)
        }
    }
}
