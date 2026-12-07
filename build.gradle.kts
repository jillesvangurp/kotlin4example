@file:Suppress("GradlePackageVersionRange") // bs warning because we use refreshVersions

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    `maven-publish`
    id("org.jetbrains.dokka")
}

repositories {
    mavenCentral()
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(kotlin("stdlib"))
    implementation("io.github.oshai:kotlin-logging:_")
    implementation("org.slf4j:slf4j-api:_")
    implementation(KotlinX.Coroutines.core)

    testImplementation(Testing.junit.jupiter.api)
    testRuntimeOnly(Testing.junit.jupiter.engine)
    testImplementation("org.junit.platform:junit-platform-launcher:_")
    testImplementation(Testing.kotest.assertions.core)

    // Logback is the SLF4J provider for the test JVM.
    testRuntimeOnly("org.slf4j:jcl-over-slf4j:_")
    testRuntimeOnly("org.slf4j:log4j-over-slf4j:_")
    testRuntimeOnly("org.slf4j:jul-to-slf4j:_")
    testRuntimeOnly("org.apache.logging.log4j:log4j-to-slf4j:_")
    testRuntimeOnly("ch.qos.logback:logback-classic:_")

}

tasks.withType<Test> {
    useJUnitPlatform()
    systemProperty("kotlin-logging.logStartupMessage", "false")
    testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    testLogging.showStandardStreams = true
    testLogging.showExceptions = true
    testLogging.showStackTraces = true
    testLogging.events = setOf(
        org.gradle.api.tasks.testing.logging.TestLogEvent.FAILED,
        org.gradle.api.tasks.testing.logging.TestLogEvent.PASSED,
        org.gradle.api.tasks.testing.logging.TestLogEvent.SKIPPED,
        org.gradle.api.tasks.testing.logging.TestLogEvent.STANDARD_ERROR,
        org.gradle.api.tasks.testing.logging.TestLogEvent.STANDARD_OUT
    )
}

val artifactName = "kotlin4example"
val artifactGroup = "com.github.jillesvangurp"


dokka {
    dokkaPublications.html {
        outputDirectory.set(layout.buildDirectory.dir("dokka"))
    }
}

val javadocJar = tasks.register<Jar>("javadocJar") {
    archiveClassifier.set("javadoc")
    from(tasks.dokkaGeneratePublicationHtml.flatMap { it.outputDirectory })
}

publishing {
    publications {
        create<MavenPublication>("lib") {
            groupId = artifactGroup
            artifactId = artifactName
            from(components["java"])
            artifact(javadocJar)
        }
    }
}
