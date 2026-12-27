package com.ridecomp.core.engine.update

/** One change of a release: a short [title] and what it means ([detail], may be empty). Plain text. */
public data class ReleaseChange(val title: String, val detail: String)

/**
 * What a release changes (T33.2), read from the text of its GitHub page. The format is fixed by
 * `docs/templates/RELEASE_NOTES.md`; anything else gives empty lists and the app shows only the version.
 * The text is untrusted input: marks and links are removed, lengths and counts are limited (SEC-IN).
 */
public data class ReleaseNotes(val news: List<ReleaseChange>, val fixes: List<ReleaseChange>) {
    val all: List<ReleaseChange> get() = news + fixes

    public companion object {
        public const val MAX_CHANGES: Int = 20
        public const val MAX_TITLE_CHARS: Int = 80
        public const val MAX_DETAIL_CHARS: Int = 300

        private const val HEADING = "## "
        private const val BULLET = "- "
        private const val ELLIPSIS = "…"

        /** Android still reports Indonesian as "in" on some versions. */
        private val INDONESIAN = setOf("in", "id")
        private val BOLD_TITLE = Regex("""^\*\*(.+?)\*\*(.*)$""")
        private val LINK = Regex("""\[([^\]]*)]\([^)]*\)""")
        private val MARKS = Regex("""[*`\p{C}]""")

        public fun parse(text: String, language: String): ReleaseNotes = if (language in INDONESIAN) {
            ReleaseNotes(changes(text, "Yang baru"), changes(text, "Perbaikan"))
        } else {
            ReleaseNotes(changes(text, "What's new"), changes(text, "Fixes"))
        }

        private fun changes(text: String, heading: String): List<ReleaseChange> = text.lineSequence()
            .map(String::trim)
            .dropWhile { it != HEADING + heading }
            .drop(1)
            .takeWhile { !it.startsWith(HEADING) }
            .filter { it.startsWith(BULLET) }
            .take(MAX_CHANGES)
            .map { change(it.removePrefix(BULLET)) }
            .filter { it.title.isNotEmpty() }
            .toList()

        private fun change(line: String): ReleaseChange {
            val (title, detail) = BOLD_TITLE.matchEntire(line)?.destructured ?: return ReleaseChange(title(line), "")
            return ReleaseChange(title(title), plain(detail).trimStart(',', ':', '.', ' ').limit(MAX_DETAIL_CHARS))
        }

        private fun title(text: String) = plain(text).removeSuffix(".").limit(MAX_TITLE_CHARS)

        private fun plain(text: String) = text.replace(LINK, "$1").replace(MARKS, "").trim()

        private fun String.limit(max: Int) = if (length <= max) this else take(max - 1) + ELLIPSIS
    }
}
