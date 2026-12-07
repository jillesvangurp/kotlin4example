package com.jillesvangurp.kotlin4example

/** Locate a call on the JVM-reported line and return the source of its literal lambda. */
internal fun extractKotlinLambda(source: String, callLine: IntRange, callNames: Array<out String>): String? {
    val file = KotlinTokens(source)
    var body: IntRange? = null
    while (true) {
        val name = file.next() ?: break
        if (name.start > callLine.last) break
        if (name.start !in callLine || name.text?.removeSurrounding("`") !in callNames) continue

        val call = KotlinTokens(source, name.end)
        val candidate = call.lambdaArgument() ?: continue
        if (body != null) return null
        body = candidate
    }
    val found = body ?: return null
    val code = source.substring(found.first, found.last + 1)
    return if ('\n' in code) {
        code.lines().dropWhile(String::isBlank).dropLastWhile(String::isBlank).joinToString("\n")
    } else {
        code.trim()
    }
}

private data class Token(val text: String?, val start: Int, val end: Int)

/** Scan only the tokens needed to find a lambda. Literals and comments cannot close its braces. */
private class KotlinTokens(private val source: String, private var offset: Int = 0) {
    fun lambdaArgument(): IntRange? {
        var token = next()
        if (token?.text == "<") {
            closingToken("<", ">") ?: return null
            token = next()
        }
        return when (token?.text) {
            "(" -> lambdaAfterOrInsideArguments()
            else -> lambdaOpening(token)?.let(::lambdaBody)
        }
    }

    private fun lambdaAfterOrInsideArguments(): IntRange? {
        var firstInArgument = true
        var afterBlockName = false
        var afterBlockEquals = false
        var inlineBody: IntRange? = null
        while (true) {
            val token = next() ?: return null
            when (token.text) {
                ")" -> return lambdaOpening(next())?.let(::lambdaBody) ?: inlineBody
                "," -> {
                    firstInArgument = true
                    afterBlockName = false
                    afterBlockEquals = false
                    continue
                }
                else -> {
                    val opening = if (firstInArgument || afterBlockEquals) lambdaOpening(token) else null
                    when {
                        opening != null -> inlineBody = lambdaBody(opening) ?: return null
                        token.text == "(" -> closingToken("(", ")") ?: return null
                        token.text == "[" -> closingToken("[", "]") ?: return null
                        token.text == "{" -> lambdaBody(token) ?: return null
                    }
                }
            }
            afterBlockEquals = afterBlockName && token.text == "="
            afterBlockName = firstInArgument && token.text?.removeSurrounding("`") == "block"
            firstInArgument = false
        }
    }

    private fun lambdaOpening(token: Token?): Token? {
        if (token?.text == "{") return token
        val initial = token?.text?.firstOrNull() ?: return null
        if (!initial.isLetter() && initial != '_' && initial != '`') return null
        val afterName = KotlinTokens(source, token.end)
        if (afterName.next()?.text != "@") return null
        val opening = afterName.next()?.takeIf { it.text == "{" } ?: return null
        offset = opening.end
        return opening
    }

    private fun lambdaBody(opening: Token): IntRange? =
        closingToken("{", "}")?.let { opening.end until it.start }

    private fun closingToken(open: String, close: String): Token? {
        var depth = 1
        while (true) {
            val token = next() ?: return null
            when (token.text) {
                open -> depth++
                close -> if (--depth == 0) return token
            }
        }
    }

    fun next(): Token? {
        skipTrivia()
        val start = offset
        val char = source.getOrNull(offset) ?: return null
        return when {
            char == '"' -> {
                skipString(templateDollars = 1)
                Token(null, start, offset)
            }
            char == '$' -> {
                val count = skipDollars()
                if (count >= 2 && source.getOrNull(offset) == '"') skipString(templateDollars = count)
                Token(null, start, offset)
            }
            char == '\'' -> {
                skipCharacter()
                Token(null, start, offset)
            }
            char == '`' -> {
                skipQuotedName()
                Token(source.substring(start, offset), start, offset)
            }
            char.isLetterOrDigit() || char == '_' -> {
                do {
                    offset++
                    val part = source.getOrNull(offset)
                } while (part != null && (part.isLetterOrDigit() || part == '_'))
                Token(source.substring(start, offset), start, offset)
            }
            source.startsWith("->", start) -> {
                offset += 2
                Token("->", start, offset)
            }
            else -> Token(char.toString(), start, ++offset)
        }
    }

    private fun skipTrivia() {
        while (offset < source.length) {
            when {
                source[offset].isWhitespace() -> offset++
                source.startsWith("//", offset) -> {
                    val end = source.indexOf('\n', offset + 2)
                    offset = if (end < 0) source.length else end + 1
                }
                source.startsWith("/*", offset) -> skipBlockComment()
                else -> return
            }
        }
    }

    private fun skipBlockComment() {
        offset += 2
        var depth = 1
        while (offset < source.length && depth > 0) {
            when {
                source.startsWith("/*", offset) -> {
                    depth++
                    offset += 2
                }
                source.startsWith("*/", offset) -> {
                    depth--
                    offset += 2
                }
                else -> offset++
            }
        }
    }

    private fun skipCharacter() {
        offset++
        while (offset < source.length) {
            when (source[offset++]) {
                '\'' -> return
                '\\' -> if (offset < source.length) offset++
            }
        }
    }

    private fun skipString(templateDollars: Int) {
        val raw = source.startsWith("\"\"\"", offset)
        val delimiter = if (raw) "\"\"\"" else "\""
        offset += delimiter.length
        while (offset < source.length) {
            when {
                source.startsWith(delimiter, offset) -> {
                    offset += delimiter.length
                    if (raw) while (source.getOrNull(offset) == '"') offset++
                    return
                }
                !raw && source[offset] == '\\' -> offset = minOf(source.length, offset + 2)
                source[offset] == '$' -> {
                    val count = skipDollars()
                    if (count >= templateDollars) {
                        when (source.getOrNull(offset)) {
                            '{' -> {
                                offset++
                                closingToken("{", "}") ?: return
                            }
                            '`' -> skipQuotedName()
                        }
                    }
                }
                else -> offset++
            }
        }
    }

    private fun skipQuotedName() {
        val end = source.indexOf('`', offset + 1)
        offset = if (end < 0) source.length else end + 1
    }

    private fun skipDollars(): Int {
        val start = offset
        while (source.getOrNull(offset) == '$') offset++
        return offset - start
    }
}
