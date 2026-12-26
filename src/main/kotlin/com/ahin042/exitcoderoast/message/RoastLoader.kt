package com.ahin042.exitcoderoast.message

import java.util.concurrent.ConcurrentHashMap

/** One line of a roast file. [condition] is the tag in brackets, or null when the line always applies. */
data class Roast(val text: String, val condition: String? = null)

/** Reads roast files from the plugin resources. Each file is read once. */
class RoastLoader {
    private val cache = ConcurrentHashMap<String, List<Roast>>()

    fun load(category: RoastCategory, language: Language = Language.current): List<Roast> =
        cache.computeIfAbsent(category.resourcePath(language), ::read)

    private fun read(resourcePath: String): List<Roast> {
        val stream = checkNotNull(RoastLoader::class.java.getResourceAsStream(resourcePath)) {
            "Missing roast file: $resourcePath"
        }
        return stream.bufferedReader(Charsets.UTF_8).useLines { parse(it) }
    }

    companion object {
        private val TAGGED_LINE = Regex("""\[([a-z0-9]+)]\s*(.*)""")

        fun parse(lines: Sequence<String>): List<Roast> =
            lines.map { it.removePrefix("\uFEFF").trim() }
                .map(::parseLine)
                .filter { it.text.isNotEmpty() }
                .toList()

        private fun parseLine(line: String): Roast {
            val (condition, text) = TAGGED_LINE.matchEntire(line)?.destructured ?: return Roast(line)
            return Roast(text, condition)
        }
    }
}
