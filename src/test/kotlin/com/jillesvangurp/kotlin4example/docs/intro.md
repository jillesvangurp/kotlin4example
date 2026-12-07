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
dependency if you generate docs from tests. The published `1.1.9` artifact
targets Java 21.

```kotlin
repositories {
    mavenCentral()
    maven { url = uri("https://jitpack.io") }
}

dependencies {
    testImplementation("com.github.jillesvangurp:kotlin4example:1.1.9")
}
```
