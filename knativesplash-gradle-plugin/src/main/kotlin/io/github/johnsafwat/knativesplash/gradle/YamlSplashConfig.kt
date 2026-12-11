package io.github.johnsafwat.knativesplash.gradle

import java.io.File

/**
 * Lightweight zero-dependency reader for `knativesplash.yaml` (two-level YAML mapping supporting
 * top-level keys plus optional `android:`, `ios:`, `desktop:`, and `web:` sections).
 */
internal data class YamlSplashConfig(
    val root: Map<String, String> = emptyMap(),
    val sections: Map<String, Map<String, String>> = emptyMap(),
) {
    fun string(key: String, section: String? = null): String? {
        if (section != null) {
            sections[section]?.get(key)?.let { return it }
        }
        return root[key]
    }

    fun int(key: String, section: String? = null): Int? = string(key, section)?.toIntOrNull()

    fun boolean(key: String, section: String? = null): Boolean? =
        string(key, section)?.lowercase()?.toBooleanStrictOrNull()

    companion object {
        fun parse(file: File): YamlSplashConfig {
            if (!file.exists()) return YamlSplashConfig()
            return parse(file.readText())
        }

        fun parse(content: String): YamlSplashConfig {
            val root = mutableMapOf<String, String>()
            val sections = mutableMapOf<String, MutableMap<String, String>>()
            var currentSection: String? = null

            for (rawLine in content.lineSequence()) {
                val stripped = stripInlineComment(rawLine)
                if (stripped.isBlank()) continue

                val indent = stripped.takeWhile { it == ' ' }.length
                val trimmed = stripped.trim()
                val colonIndex = trimmed.indexOf(':')
                if (colonIndex <= 0) continue

                val key = trimmed.substring(0, colonIndex).trim()
                val rawValue = trimmed.substring(colonIndex + 1).trim()

                if (indent == 0) {
                    if (rawValue.isEmpty()) {
                        currentSection = key
                        sections.getOrPut(key) { mutableMapOf() }
                    } else {
                        currentSection = null
                        root[key] = unquote(rawValue)
                    }
                } else if (currentSection != null && rawValue.isNotEmpty()) {
                    sections.getOrPut(currentSection) { mutableMapOf() }[key] = unquote(rawValue)
                }
            }

            return YamlSplashConfig(root = root, sections = sections)
        }

        private fun stripInlineComment(line: String): String {
            var inSingle = false
            var inDouble = false
            for (i in line.indices) {
                when (val ch = line[i]) {
                    '\'' -> if (!inDouble) inSingle = !inSingle
                    '"' -> if (!inSingle) inDouble = !inDouble
                    '#' -> if (!inSingle && !inDouble && (i == 0 || line[i - 1].isWhitespace())) {
                        return line.substring(0, i)
                    }
                }
            }
            return line
        }

        private fun unquote(value: String): String {
            if (value.length >= 2) {
                if ((value.startsWith("\"") && value.endsWith("\"")) ||
                    (value.startsWith("'") && value.endsWith("'"))
                ) {
                    return value.substring(1, value.length - 1)
                }
            }
            return value
        }
    }
}
