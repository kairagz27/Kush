import org.gradle.api.JavaVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    id("org.jetbrains.compose")
    id("com.android.application")
}

val previewVersion = providers.gradleProperty("kushVersion").map { "$it-preview" }
val previewVersionCode = providers.gradleProperty("kushPreviewVersionCode").map(String::toInt)
val buildCommit = providers.exec {
    workingDir(rootDir)
    commandLine("git", "rev-parse", "HEAD")
    isIgnoreExitValue = true
}.standardOutput.asText.map { output ->
    output.trim().takeIf { it.matches(Regex("[a-f0-9]{40,64}")) }?.take(7) ?: "unknown"
}
val buildIdentityDir = layout.buildDirectory.dir("generated/kushBuildIdentity")
val generateBuildIdentity by tasks.registering {
    inputs.property("previewVersion", previewVersion)
    inputs.property("buildCommit", buildCommit)
    outputs.dir(buildIdentityDir)
    doLast {
        val source = buildIdentityDir.get().file("kz/kush/GeneratedBuildIdentity.kt").asFile
        source.parentFile.mkdirs()
        source.writeText("""
            package kz.kush

            internal const val kushPreviewVersion = "${previewVersion.get()}"
            internal const val kushBuildCommit = "${buildCommit.get()}"
        """.trimIndent() + "\n")
    }
}
val previewSigning = listOf(
    "KUSH_PREVIEW_KEYSTORE", "KUSH_PREVIEW_STORE_PASSWORD", "KUSH_PREVIEW_KEY_ALIAS", "KUSH_PREVIEW_KEY_PASSWORD",
).associateWith { providers.environmentVariable(it).orNull }

kotlin {
    androidTarget { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    jvm("desktop") { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    listOf(iosArm64(), iosSimulatorArm64(), iosX64()).forEach { target ->
        target.binaries.framework {
            baseName = "KushKit"
            isStatic = true
        }
    }
    sourceSets {
        commonMain { kotlin.srcDir(generateBuildIdentity) }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
            implementation(compose.material3)
            implementation(compose.animation)
            implementation(compose.components.resources)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.10.1")
        }
        val desktopMain by getting {
            dependencies { implementation(compose.desktop.currentOs) }
        }
    }
}
android {
    namespace = "kz.kush"
    compileSdk = 35
    defaultConfig {
        applicationId = "kz.kush.preview"
        minSdk = 26
        targetSdk = 35
        versionCode = previewVersionCode.get()
        versionName = previewVersion.get()
    }
    buildFeatures { buildConfig = true }
    if (previewSigning.values.any { it != null }) {
        val required = previewSigning.mapValues { (name, value) ->
            requireNotNull(value?.takeIf(String::isNotBlank)) { "Missing required signing input $name" }
        }
        val distribution = signingConfigs.create("previewDistribution") {
            storeFile = file(required.getValue("KUSH_PREVIEW_KEYSTORE"))
            storePassword = required.getValue("KUSH_PREVIEW_STORE_PASSWORD")
            keyAlias = required.getValue("KUSH_PREVIEW_KEY_ALIAS")
            keyPassword = required.getValue("KUSH_PREVIEW_KEY_PASSWORD")
        }
        buildTypes.getByName("release").signingConfig = distribution
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
compose.desktop { application { mainClass = "kz.kush.DesktopKt" } }

compose.resources {
    packageOfResClass = "kz.kush.resources"
}
