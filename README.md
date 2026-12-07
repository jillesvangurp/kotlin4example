# Kotlin4Example

[![](https://jitpack.io/v/jillesvangurp/kotlin4example.svg)](https://jitpack.io/#jillesvangurp/kotlin4example)
[![Actions Status](https://github.com/jillesvangurp/kotlin4example/workflows/CI-gradle-build/badge.svg)](https://github.com/jillesvangurp/kotlin4example/actions)

Kotlin4Example generates your README or manual from Kotlin tests. Write a
runnable `example { ... }` block and put its code and captured output into
Markdown. When you rename a function or change its signature, the compiler
checks the examples alongside the rest of your tests.

Write the surrounding prose with the Kotlin Markdown DSL or include existing
Markdown files. You can also pull named snippets from source files.

## Install

Add JitPack and Kotlin4Example to your JVM project's Gradle build. Use a test
dependency if you generate docs from tests. Version `1.2.0` targets Java 17
and publishes Kotlin 2.4 metadata.

```kotlin
repositories {
    mavenCentral()
    maven { url = uri("https://jitpack.io") }
}

dependencies {
    testImplementation("com.github.jillesvangurp:kotlin4example:1.2.0")
}
```

## Quick start

Add this function to a Kotlin file in your JVM test sources. Import
`com.jillesvangurp.kotlin4example.SourceRepository` and set `repoUrl` to your
repository URL. The branch defaults to `main`.

Kotlin4Example reads source files at generation time. Its default source roots are
`src/main/kotlin` and `src/test/kotlin`, relative to the test's working directory.
Set `sourcePaths` if you use other roots, such as `src/jvmTest/kotlin` in a
Kotlin Multiplatform project.

```kotlin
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
```

Call this from a test in the same file to write the README. Import
`com.jillesvangurp.kotlin4example.Page` for the file and its top-level heading.

```kotlin
Page(title = "My Library", fileName = "README.md").write(readmeBody())
```

The generated `README.md` contains both the Kotlin block and its output.

````markdown
# My Library

## Greetings

```kotlin
val names = listOf("Ada", "Grace")
println(names.joinToString(" and ", prefix = "Hello, "))
```

```text
Hello, Ada and Grace
```
````

### How this README is built

This project's test suite generates this page the same way. To regenerate it
locally, run `./gradlew test --tests '*DocGenTest' --rerun-tasks`.

See the [test that writes the README](https://github.com/jillesvangurp/kotlin4example/blob/master/src/test/kotlin/com/jillesvangurp/kotlin4example/DocGenTest.kt) and
[the Kotlin source that builds this page](https://github.com/jillesvangurp/kotlin4example/blob/master/src/test/kotlin/com/jillesvangurp/kotlin4example/docs/readme.kt).

```kotlin
/**
 * The readme is generated when the tests run.
 */
class DocGenTest {
  @Test
  fun `generate readme for this project`() {
    val readmePage = Page(
      title = "Kotlin4Example",
      fileName = "README.md"
    )
    readmePage.write(markdown = readmeMarkdown)
  }
}
```

## Example blocks

`example { ... }` adds the body of the block to the Markdown and runs it by default.
Inside the block, `print` and `println` write to the example's output buffer.
`renderExampleOutput` adds that text below the code, or you can use `stdOut` directly
in your prose. Pass `stdOutOnly = false` to also render a non-null return value.

The block can call suspending functions. Kotlin4Example runs it with `runBlocking`.
By default, an exception thrown by the block is available in `ExampleOutput.result`. Call
`result.getOrThrow()`, as in the quick start, if a failed example should fail
documentation generation.

### Strict examples

Pass `MarkdownOptions(strictExamples = true)` when an example failure should fail
the whole document. A thrown exception or assertion reports the source file and
line of the `example` call and keeps the original failure as its cause.
Display-only blocks with `runExample = false` are still skipped.

```kotlin
val docs = k4ERepo.md(MarkdownOptions(strictExamples = true)) {
  val result = example {
    println("Ready to publish")
  }
  renderExampleOutput(result)
}.value
println(docs)
```

### Configuring examples

Use `runExample = false` for examples that need credentials, external services,
or other setup you want to skip during doc generation.

```kotlin
example(runExample = false) {
  println("This line appears in the docs without running")
}
```

Examples default to an 80-character line limit. Change it with `lineLength`
or use `allowLongLines = true` to keep longer lines intact. Use `wrap = true`
when splitting long lines is acceptable for the displayed code or output.

```kotlin
example(lineLength = 120, allowLongLines = true) {
  println("Long lines in this example are kept intact")
}
```

### Code snippets

While it is nice to have executable blocks as examples, 
sometimes you just want to grab
code directly from some Kotlin file. You can do that with snippets.

```kotlin
// BEGIN_MY_CODE_SNIPPET
println("Example code that shows in a snippet")
// END_MY_CODE_SNIPPET
```

```kotlin
println("Example code that shows in a snippet")
```

The `BEGIN_` and `END_` prefix are optional but it helps readability.

You include the code in your markdown as follows:

```kotlin
exampleFromSnippet(
  // relative path to your source file
  // setup your source modules in the repository
  sourceFileName = "com/jillesvangurp/kotlin4example/docs/readme.kt",
  snippetId = "MY_CODE_SNIPPET"
)
```

### Snippets with braces and backticks

Pass `MarkdownOptions(safeSnippets = true)` for examples containing braces in
strings, string templates, or comments. Pass the lambda directly and put
each `example` call on its own line so the generator can locate the source
from the JVM stack trace.

Safe snippets keep indentation when displaying source and captured output.
Markdown fences grow to contain the backticks in a snippet. The line length
limit still applies, and you can set `allowLongLines = true` to show longer lines.
You can enable `strictExamples` and `safeSnippets` together.

```kotlin
private fun safeSnippetMarkdown(source: SourceRepository): String =
    source.md(MarkdownOptions(safeSnippets = true)) {
        val result = example {
            println("The closing brace is }")
            println("```")
        }
        renderExampleOutput(result)
    }.value
```

This renders the Kotlin code and its output.

````kotlin
            println("The closing brace is }")
            println("```")
````

````text
The closing brace is }
```
````

### Misc Markdown

#### Simple markdown

This is how you can use the markdown dsl to generate markdown.

## Section

### Sub Section

You can use string literals, templates 2, 
and [links](https://github.com/jillesvangurp/kotlin4example)
or other **markdown** formatting.

#### Sub sub section

There's more

- bullets
- **bold**
- *italic

1. one
2. two
3. three

> The difference between code and poetry ...
>  
> ... poetry doesn’t need to compile.

```kotlin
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
```

#### Links

Linking to different things in your repository.

```kotlin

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
```

#### Tables

Including tables is easy if you don't want to manually format them.

| Function             | Explanation                                      |
| -------------------- | ------------------------------------------------ |
| mdLink               | Add a link to a class or file in your repository |
| mdLinkToRepoResource | Add a file in your repository                    |
| includeMdFile        | include a markdown file                          |
| example              | Example code block                               |

```kotlin
table(listOf("Function","Explanation"),listOf(
  listOf("mdLink","Add a link to a class or file in your repository"),
  listOf("mdLinkToRepoResource","Add a file in your repository"),
  listOf("includeMdFile","include a markdown file"),
  listOf("example","Example code block"),
))
```

### Source code blocks

You can add your own source code blocks as well.

```kotlin
mdCodeBlock(
  code = """
    Useful if you have some **non kotlin code** that you want to show
  """.trimIndent(),
  type = "markdown"
)
```

Kotlin4Example grew out of the documentation for a Kotlin Elasticsearch
client, where API renames regularly left copied examples out of date.
The manuals in the projects below show how to use it beyond a single README.

## Projects that use kotlin4example

- [kt-search](https://github.com/jillesvangurp/kt-search)
- [kotlin-opencage-client](https://github.com/jillesvangurp/kotlin-opencage-client)
- [json-dsl](https://github.com/jillesvangurp/json-dsl)

Create a pull request against [outro.md](https://github.com/jillesvangurp/kotlin4example/blob/master/src/test/kotlin/com/jillesvangurp/kotlin4example/docs/outro.md) if you want to add your project here.

