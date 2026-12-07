package com.jillesvangurp.kotlin4example

import kotlinx.coroutines.yield
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class MarkdownOptionsTest {
    private val source = SourceRepository("https://example.com/docs")

    @Test
    fun `default examples return a failed result and keep generating Markdown`() {
        val failure = IllegalArgumentException("broken example")
        val markdown = source.md {
            val output = example<Unit> {
                println("printed before failure")
                throw failure
            }
            assertSame(failure, output.result.exceptionOrNull())
            renderExampleOutput(output)
            +"After the example."
        }.value

        assertTrue(markdown.contains("```text\nprinted before failure\n```"))
        assertTrue(markdown.contains("After the example."))
    }

    @Test
    fun `strict examples report the call site and preserve the original exception`() {
        val cause = IllegalArgumentException("broken example")
        var callLine = 0
        val failure = assertThrows<IllegalStateException> {
            source.md(MarkdownOptions(strictExamples = true)) {
                callLine = Throwable().stackTrace.first().lineNumber + 1
                example<Unit> {
                    yield()
                    throw cause
                }
            }
        }

        assertSame(cause, failure.cause)
        assertTrue(failure.message.orEmpty().contains("MarkdownOptionsTest.kt:$callLine"))
        assertTrue(failure.message.orEmpty().contains("broken example"))
    }

    @Test
    fun `strict mode allows skipped examples and reports assertions from runnable examples`() {
        val options = MarkdownOptions(strictExamples = true)
        val markdown = md(source, options) {
            val skipped = example(runExample = false) {
                throw AssertionError("this line is display only")
            }
            assertTrue(skipped.result.isSuccess)
            assertNull(skipped.result.getOrThrow())
            assertEquals("", skipped.stdOut)
        }.value
        assertTrue(markdown.contains("AssertionError(\"this line is display only\")"))

        val cause = AssertionError("assertion from example")
        val failure = assertThrows<IllegalStateException> {
            Kotlin4Example.markdown(source, options) {
                example<Unit> {
                    throw cause
                }
            }
        }
        assertSame(cause, failure.cause)
    }

    @Test
    fun `safe snippets handle named multiline lambdas and keep content inside strings`() {
        val markdown = source.md(MarkdownOptions(safeSnippets = true)) {
            val output = example<String>(
                block = {
                    // This brace does not close the lambda: }
                    /* { /* } */ } } */
                    val char = '}'
                    val escaped = "\"}"
                    val template = "${listOf("}", "{").first()}"
                    val raw = """
                        Raw text: }
                    """.trimIndent()
                    val multiDollar = $$"""${literal} $${listOf("}").first()}"""
                    val `}` = "    unchanged"
                    println(`}`)
                    "$char $escaped $template $raw $multiDollar"
                },
            )
            assertEquals("    unchanged", output.stdOut)
            assertTrue(output.result.getOrThrow().orEmpty().contains("Raw text: }"))
            renderExampleOutput(output)
        }.value

        assertTrue(markdown.contains("val char = '}'"))
        assertTrue(markdown.contains("val escaped = \"\\\"}\""))
        assertTrue(markdown.contains("val `}` = \"    unchanged\""))
        assertTrue(markdown.contains("```text\n    unchanged\n```"))
        assertFalse(markdown.contains("assertEquals("))
    }

    @Test
    fun `safe snippets support trailing lambdas after multiline arguments and an explicit type`() {
        val markdown = source.md(MarkdownOptions(safeSnippets = true)) {
            val result = example<List<String>>(
                type = "kotlin",
                allowLongLines = true,
            ) {
                listOf("}", "{").map { "[$it]" }
            }
            assertEquals(listOf("[}]", "[{]"), result.result.getOrThrow())
        }.value

        assertTrue(markdown.contains("listOf(\"}\", \"{\").map { \"[\$it]\" }"))
    }

    @Test
    fun `safe snippets find labelled lambdas`() {
        val markdown = source.md(MarkdownOptions(safeSnippets = true)) {
            val inline = example(block = labelled@ {
                return@labelled "inside"
            })
            assertEquals("inside", inline.result.getOrThrow())
            val trailing = example() labelled@ {
                return@labelled "trailing"
            }
            assertEquals("trailing", trailing.result.getOrThrow())
        }.value

        assertTrue(markdown.contains("return@labelled \"inside\""))
        assertTrue(markdown.contains("return@labelled \"trailing\""))
    }

    @Test
    fun `safe fences are longer than backtick runs in code blocks and captured output`() {
        val markdown = source.md(MarkdownOptions(safeSnippets = true)) {
            mdCodeBlock("before\n`````\nafter", type = "markdown")
            mdCodeBlock("~~~~", type = "~`type")
            val output = example {
                println("```")
            }
            renderExampleOutput(output)
        }.value

        assertTrue(markdown.contains("``````markdown\nbefore\n`````\nafter\n``````\n"))
        assertTrue(markdown.contains("~~~~~ ~`type\n~~~~\n~~~~~\n"))
        assertTrue(markdown.contains("````text\n```\n````\n"))
        val legacy = source.md {
            mdCodeBlock("before\n```\nafter", type = "markdown")
        }.value
        assertEquals("```markdown\nbefore\n```\nafter\n```\n\n", legacy)
    }

    @Test
    fun `safe snippets preserve indentation and whitespace in named source regions`() {
        val markdown = source.md(MarkdownOptions(safeSnippets = true)) {
            exampleFromSnippet(MarkdownOptionsTest::class, "WHITESPACE_" + "EXAMPLE")
        }.value

        assertEquals("```kotlin\n    private val indentedText = \"    four spaces\"\n```\n\n", markdown)
    }

    @Test
    fun `safe snippets report an ambiguous call site`() {
        val code = "example { println(1) }; example { println(2) }"
        assertNull(extractKotlinLambda(code, code.indices, arrayOf("example")))
    }

    // BEGIN_WHITESPACE_EXAMPLE
    private val indentedText = "    four spaces"
    // END_WHITESPACE_EXAMPLE
}
