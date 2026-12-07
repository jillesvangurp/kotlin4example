package com.jillesvangurp.kotlin4example

/** Options for a single Markdown document. */
data class MarkdownOptions(
    /** Throw with the example's source location when a runnable example fails. */
    val strictExamples: Boolean = false,
    /** Respect Kotlin lexical boundaries, preserve indentation, and escape Markdown fences. */
    val safeSnippets: Boolean = false,
)
