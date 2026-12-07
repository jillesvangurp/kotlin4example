package com.jillesvangurp.kotlin4example.docs

import com.jillesvangurp.kotlin4example.DocGenTest
import com.jillesvangurp.kotlin4example.MarkdownOptions
import com.jillesvangurp.kotlin4example.Page
import com.jillesvangurp.kotlin4example.SourceRepository
import com.jillesvangurp.kotlin4example.mdPageLink

private val k4ERepo = SourceRepository(
    repoUrl = "https://github.com/jillesvangurp/kotlin4example",
    branch = "master",
)

val readmeMarkdown by k4ERepo.md {
    // for larger bits of text, it's nice to just load them from a markdown file
    includeMdFile("intro.md")

    section("Quick start") {
        +"""
            Add this function to a Kotlin file in your JVM test sources. Import
            `com.jillesvangurp.kotlin4example.SourceRepository` and set `repoUrl` to your
            repository URL. The branch defaults to `main`.

            Kotlin4Example reads source files at generation time. Its default source roots are
            `src/main/kotlin` and `src/test/kotlin`, relative to the test's working directory.
            Set `sourcePaths` if you use other roots, such as `src/jvmTest/kotlin` in a
            Kotlin Multiplatform project.
        """.trimIndent()
        exampleFromSnippet(
            sourceFileName = "com/jillesvangurp/kotlin4example/docs/readme.kt",
            snippetId = "QUICK_" + "START",
            reIndent = false,
        )
        +"""
            Call this from a test in the same file to write the README. Import
            `com.jillesvangurp.kotlin4example.Page` for the file and its top-level heading.
        """.trimIndent()
        mdCodeBlock(
            code = """Page(title = "My Library", fileName = "README.md").write(readmeBody())""",
            type = "kotlin",
        )
        +"The generated `README.md` contains both the Kotlin block and its output."
        val preview = Page(title = "My Library").markdownContent(readmeBody()).trimEnd()
        +"````markdown\n$preview\n````"

        subSection("How this README is built") {
            +"""
                This project's test suite generates this page the same way. To regenerate it
                locally, run `./gradlew test --tests '*DocGenTest' --rerun-tasks`.

                See the ${mdLink(DocGenTest::class, "test that writes the README")} and
                ${mdLinkToSelf("the Kotlin source that builds this page")}.
            """.trimIndent()
            exampleFromSnippet(DocGenTest::class, "READMEWRITE")
        }
    }

    section("Example blocks") {
        +"""
            `example { ... }` adds the body of the block to the Markdown and runs it by default.
            Inside the block, `print` and `println` write to the example's output buffer.
            `renderExampleOutput` adds that text below the code, or you can use `stdOut` directly
            in your prose. Pass `stdOutOnly = false` to also render a non-null return value.

            The block can call suspending functions. Kotlin4Example runs it with `runBlocking`.
            By default, an exception thrown by the block is available in `ExampleOutput.result`. Call
            `result.getOrThrow()`, as in the quick start, if a failed example should fail
            documentation generation.
        """.trimIndent()

        subSection("Strict examples") {
            +"""
                Pass `MarkdownOptions(strictExamples = true)` when an example failure should fail
                the whole document. A thrown exception or assertion reports the source file and
                line of the `example` call and keeps the original failure as its cause.
                Display-only blocks with `runExample = false` are still skipped.
            """.trimIndent()
            example(runExample = false) {
                val docs = k4ERepo.md(MarkdownOptions(strictExamples = true)) {
                    val result = example {
                        println("Ready to publish")
                    }
                    renderExampleOutput(result)
                }.value
                println(docs)
            }
        }

        subSection("Configuring examples") {

            +"""
                Use `runExample = false` for examples that need credentials, external services,
                or other setup you want to skip during doc generation.
            """.trimIndent()
            example(runExample = false) {
                example(runExample = false) {
                    println("This line appears in the docs without running")
                }
            }
            +"""
                Examples default to an 80-character line limit. Change it with `lineLength`
                or use `allowLongLines = true` to keep longer lines intact. Use `wrap = true`
                when splitting long lines is acceptable for the displayed code or output.
            """.trimIndent()
            example(runExample = false) {
                example(lineLength = 120, allowLongLines = true) {
                    println("Long lines in this example are kept intact")
                }
            }
        }

        subSection("Code snippets") {
            +"""
                While it is nice to have executable blocks as examples, 
                sometimes you just want to grab
                code directly from some Kotlin file. You can do that with snippets.
            """.trimIndent()

            example {
                // BEGIN_MY_CODE_SNIPPET
                println("Example code that shows in a snippet")
                // END_MY_CODE_SNIPPET
            }
            // little hack to avoid picking up this line ;-)
            exampleFromSnippet("com/jillesvangurp/kotlin4example/docs/readme.kt","MY_" + "CODE_SNIPPET")
            +"""
                The `BEGIN_` and `END_` prefix are optional but it helps readability.
                
                You include the code in your markdown as follows:
            """.trimIndent()

            example(runExample = false) {
                exampleFromSnippet(
                    // relative path to your source file
                    // setup your source modules in the repository
                    sourceFileName = "com/jillesvangurp/kotlin4example/docs/readme.kt",
                    snippetId = "MY_CODE_SNIPPET"
                )
            }
        }

        subSection("Snippets with braces and backticks") {
            +"""
                Pass `MarkdownOptions(safeSnippets = true)` for examples containing braces in
                strings, string templates, or comments. Pass the lambda directly and put
                each `example` call on its own line so the generator can locate the source
                from the JVM stack trace.

                Safe snippets keep indentation when displaying source and captured output.
                Markdown fences grow to contain the backticks in a snippet. The line length
                limit still applies, and you can set `allowLongLines = true` to show longer lines.
                You can enable `strictExamples` and `safeSnippets` together.
            """.trimIndent()
            exampleFromSnippet(
                sourceFileName = "com/jillesvangurp/kotlin4example/docs/readme.kt",
                snippetId = "SAFE_" + "SNIPPETS",
                reIndent = false,
            )
            +"This renders the Kotlin code and its output."
            +safeSnippetMarkdown(k4ERepo)
        }
        subSection("Misc Markdown") {
            //some more features to help you write markdown

            subSubSection("Simple markdown") {
                +"""
                    This is how you can use the markdown dsl to generate markdown.
                """.trimIndent()
                example(runExample = true) {
                    section("Section") {
                        subSection("Sub Section") {
                            +"""
                                You can use string literals, templates ${1 + 1}, 
                                and [links](https://github.com/jillesvangurp/kotlin4example)
                                or other **markdown** formatting.
                            """.trimIndent()


                            subSubSection("Sub sub section") {
                                +"""
                                    There's more
                                """.trimIndent()

                                unorderedList("bullets","**bold**","*italic")

                                orderedList("one","two","three")

                                blockquote("""
                                    The difference between code and poetry ...
                                     
                                    ... poetry doesn’t need to compile.
                                    """.trimIndent()
                                )

                            }
                        }
                    }
                }
            }
            subSubSection("Links") {
                +"""
                    Linking to different things in your repository.
                """.trimIndent()
                example(runExample = false) {

                    // you can also just include markdown files
                    // useful if you have a lot of markdown
                    // content without code examples
                    includeMdFile("intro.md")

                    // link to things in your git repository
                    mdLink(DocGenTest::class)

                    mdLinkToRepoResource(
                        title = "Issues",
                        relativeUrl = "/issues",
                    )

                    val anotherPage = Page(title = "Page 2", fileName = "page2.md")
                    // link to another page in your manual
                    mdPageLink(anotherPage)

                    // and of course you can link to your self
                    mdLinkToSelf("This class")
                }
            }

            subSubSection("Tables") {
                +"""
                    Including tables is easy if you don't want to manually format them.
                """.trimIndent()

                example(runExample = true) {
                    table(listOf("Function","Explanation"),listOf(
                        listOf("mdLink","Add a link to a class or file in your repository"),
                        listOf("mdLinkToRepoResource","Add a file in your repository"),
                        listOf("includeMdFile","include a markdown file"),
                        listOf("example","Example code block"),
                    ))
                }
            }
        }
        subSection("Source code blocks") {
            +"""
                You can add your own source code blocks as well.
            """.trimIndent()
            example(runExample = false) {
                mdCodeBlock(
                    code = """
                        Useful if you have some **non kotlin code** that you want to show
                    """.trimIndent(),
                    type = "markdown"
                )
            }
        }
    }

    includeMdFile("outro.md")
}

// BEGIN_QUICK_START
private fun readmeBody(): String {
    val sources = SourceRepository(
        repoUrl = "https://github.com/your-org/your-project",
    )
    return sources.md {
        section("Greetings")
        val greeting = example {
            val names = listOf("Ada", "Grace")
            println(names.joinToString(" and ", prefix = "Hello, "))
        }
        greeting.result.getOrThrow()
        renderExampleOutput(greeting)
    }.value
}
// END_QUICK_START

// BEGIN_SAFE_SNIPPETS
private fun safeSnippetMarkdown(source: SourceRepository): String =
    source.md(MarkdownOptions(safeSnippets = true)) {
        val result = example {
            println("The closing brace is }")
            println("```")
        }
        renderExampleOutput(result)
    }.value
// END_SAFE_SNIPPETS
