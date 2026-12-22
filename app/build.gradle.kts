import com.android.build.api.variant.BuildConfigField
import com.android.build.api.variant.GeneratesApkBuilder
import com.android.build.api.variant.ResValue
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Properties
import kotlin.text.ifEmpty

plugins {
    alias(libs.plugins.android)
    alias(libs.plugins.android.safeargs)
    id("kotlin-parcelize")
    alias(libs.plugins.kotlin.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Format: yyyyMMddCC (e.g. 2026120600 locally, 2026120605 on CI run #5).
// Stays below Google Play's 2,100,000,000 ceiling through 2099.
val dateCode: Int = providers.of(DateCodeValueSource::class.java) {}.get()
val ciBuildNumber: Int = providers.gradleProperty("ciNumber")
    .orElse(providers.environmentVariable("GITHUB_RUN_NUMBER"))
    .orElse(providers.environmentVariable("CI_PIPELINE_IID"))
    .orElse(providers.environmentVariable("BUILD_NUMBER"))
    .map { it.toIntOrNull()?.coerceAtLeast(0)?.mod(100) ?: 0 }
    .getOrElse(0)
val resolvedVersionCode: Int = providers.gradleProperty("versionCode")
    .orElse(providers.environmentVariable("VERSION_CODE"))
    .map(String::toInt)
    .getOrElse(dateCode * 100 + ciBuildNumber)

android {
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    namespace = "com.ttop.audiodeck"
    testBuildType = "alpha"

    defaultConfig {
        minSdk = 36
        targetSdk = 38

        applicationId = namespace
        versionCode = resolvedVersionCode
        versionName = "3.4.0"
        buildConfigField("Boolean", "DEFAULT_DISPLAY_EXTRA_INFO", "false")
        buildConfigField("Boolean", "ENABLE_PAUSE_FADE", "true")
        buildConfigField("Boolean", "ENABLE_INNERTUBE", "true")
    }

    val signingProperties = getProperties("keystore.properties")
    val releaseSigning = if (System.getenv("KEYSTORE_FILE") != null) {
        signingConfigs.create("release") {
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
            storePassword = System.getenv("STORE_PASSWORD")
            storeFile = file(System.getenv("KEYSTORE_FILE"))
        }
    } else if (signingProperties != null) {
        signingConfigs.create("release") {
            keyAlias = signingProperties.property("keyAlias")
            keyPassword = signingProperties.property("keyPassword")
            storePassword = signingProperties.property("storePassword")
            storeFile = file(signingProperties.property("storeFile"))
        }
    } else {
        signingConfigs.getByName("debug")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = releaseSigning
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = " ALPHA"
            signingConfig = releaseSigning
        }
        create("alpha") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".alpha"
            matchingFallbacks += "debug"
        }

        create("beta") {
            applicationIdSuffix = ".beta"
            versionNameSuffix = " BETA"
            signingConfig = releaseSigning
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        create("playRelease") {
            signingConfig = releaseSigning
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            isMinifyEnabled = true
            isShrinkResources = true
            buildConfigField("Boolean", "DEFAULT_DISPLAY_EXTRA_INFO", "true")
            buildConfigField("Boolean", "ENABLE_PAUSE_FADE", "false")
            buildConfigField("Boolean", "ENABLE_INNERTUBE", "false")
        }
        create("githubRelease") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
        }
    }
    buildFeatures {
        buildConfig = true
        resValues = true
        viewBinding = true
        compose = true
    }

    val isBuildingBundle = project.gradle.startParameter.taskNames.any { it.contains("Bundle", ignoreCase = true) }

    splits {
        abi {
            isEnable = !isBuildingBundle
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
            isUniversalApk = true
        }
    }

    packaging {
        resources {
            excludes += "META-INF/LICENSE"
            excludes += "META-INF/NOTICE"
            excludes += "META-INF/java.properties"
            excludes += "META-INF/androidx/*/*/LICENSE.txt"
            excludes += "DebugProbesKt.bin"
        }
    }
    lint {
        abortOnError = true
        warning += listOf("ImpliedQuantity", "Instantiatable", "MissingQuantity", "MissingTranslation")
    }
    testOptions {
        unitTests {
            // Allows android.util.Log and other framework stubs to return defaults in JVM tests.
            isReturnDefaultValues = true
        }
    }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

androidComponents {
        onVariants { variant ->
            val flavorProps = loadFlavorProperties(variant.flavorName)
            flavorProps.forEach { (key, value) ->
                variant.buildConfigFields?.put(key.toString(), BuildConfigField("String", "\"$value\"", null))
            }

            val lastFmKey = getProperties("local.properties")?.getProperty("LASTFM_API_KEY") ?: System.getenv("LASTFM_API_KEY") ?: ""

            val lastFmSecret = getProperties("local.properties")?.getProperty("LASTFM_SECRET") ?: System.getenv("LASTFM_SECRET") ?: ""

            val youtubeApiKey = getProperties("local.properties")?.getProperty("YOUTUBE_API_KEY") ?: System.getenv("YOUTUBE_API_KEY") ?: ""

            variant.buildConfigFields?.putAll(
                mapOf(
                    "LASTFM_API_KEY" to BuildConfigField("String", "\"$lastFmKey\"", "LastFM API Key"),
                    "LASTFM_SECRET" to BuildConfigField("String", "\"$lastFmSecret\"", "LastFM Secret"),
                    "YOUTUBE_API_KEY" to BuildConfigField("String", "\"$youtubeApiKey\"", "YouTube Data API v3 Key")
                )
            )

            variant.resValues.put(
                variant.makeResValueKey("bool", "enable_lastfm_integration"),
                ResValue(lastFmKey.isNotEmpty().toString(), "Enable LastFM integration")
            )

            variant.outputs.forEach { output ->
                val filter = output.filters.joinToString("-") { it.identifier }
                val abi = filter.ifEmpty { "universal" }
                val versionName = output.versionName.get()
                val resolvedName = when {
                    versionName.contains("DEBUG") -> versionName.replace("DEBUG", "ALPHA")
                    variant.name.equals("playRelease", ignoreCase = true) -> "$versionName PLAY"
                    else -> versionName
                }
                output.outputFileName = "AudioDeck-$resolvedName-$abi.apk"
            }
        }

    beforeVariants(selector().withBuildType("playRelease")) { variantBuilder ->
        variantBuilder.minSdk = 36
        (variantBuilder as GeneratesApkBuilder).targetSdk = 37
    }

    beforeVariants(selector().withBuildType("debug")) { variantBuilder ->
        variantBuilder.enable = false
    }

    beforeVariants(selector().withBuildType("release")) { variantBuilder ->
        variantBuilder.enable = false
    }
}

kotlin {
    compilerOptions {
        optIn.add("kotlin.RequiresOptIn")
    }
    jvmToolchain(21)
}

abstract class DateCodeValueSource : ValueSource<Int, ValueSourceParameters.None> {
    override fun obtain(): Int =
        LocalDate.now(ZoneOffset.UTC)
            .format(DateTimeFormatter.BASIC_ISO_DATE)
            .toInt()
}

fun getProperties(fileName: String): Properties? {
    val file = rootProject.file(fileName)
    return if (file.exists()) {
        Properties().also { properties ->
            file.inputStream().use { properties.load(it) }
        }
    } else null
}

fun Properties.property(key: String) =
    this.getProperty(key) ?: "$key missing"

fun loadFlavorProperties(flavorName: String?): Properties {
    val finalProps = Properties()
    val publicProperties = getProperties("public.properties")
    if (publicProperties != null) {
        for ((key, value) in publicProperties.entries) {
            val keySplit = key.toString().split(".")
            if (keySplit.size == 2) {
                if (keySplit[0].equals(flavorName, ignoreCase = true)) {
                    finalProps[keySplit[1]] = value
                }
            } else {
                finalProps[key] = value
            }
        }
    }
    return finalProps
}

fun runGitCommand(command: String): String {
    return try {
        providers.exec {
            commandLine(command.split(" "))
        }.standardOutput.asText.get().trim()
    } catch (_: Exception) {
        ""
    }
}

dependencies {
    implementation(libs.androidx.ui.graphics)
    implementation(libs.material.components)
    implementation(libs.androidx.core)
    implementation(libs.androidx.concurrent.futures)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.mediarouter)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.palette)
    implementation(libs.androidx.preference)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.cardview)
    implementation(libs.androidx.viewpager)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.runtime.livedata)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    "alphaImplementation"(libs.compose.ui.tooling)

    implementation(libs.bundles.kotlinx)
    implementation(libs.bundles.lifecycle)
    implementation(libs.bundles.media3)
    implementation(libs.bundles.navigation)
    implementation(libs.bundles.glance)
    implementation(libs.bundles.koin)
    implementation(libs.bundles.coil)
    implementation(libs.bundles.ktor)
    implementation(libs.bundles.markwon)
    implementation(libs.bundles.datastore)

    implementation(libs.room)
    ksp(libs.room.compiler)

    implementation(libs.androidx.appfunctions)
    ksp(libs.androidx.appfunctions.compiler)

    implementation(libs.m3color)
    implementation(libs.coil.transformations)

    implementation(libs.balloon)
    implementation(libs.scrollbar)
    implementation(libs.reorderable)
    implementation(libs.compose.markdown)

    implementation(libs.fadingedgelayout)

    implementation(libs.customactivityoncrash)
    implementation(libs.keyboardvisibilityevent)

    implementation(libs.taglib)
    implementation(libs.jaudiotagger)
    implementation(libs.insetter)

    implementation(libs.versioncompare)
    implementation(libs.commons.text)
    implementation(libs.browser)
    implementation(libs.juniversalchardet)

    implementation(libs.window)

    testImplementation(libs.junit)
}
