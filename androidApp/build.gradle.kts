import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
    // Existing shared UI libraries, exposed only to the debug review activity.
    debugImplementation(libs.compose.foundation)
    debugImplementation(libs.compose.material3)
}

val keystoreProps = Properties().apply {
    val propsFile = rootProject.file("keystore.properties")
    if (propsFile.isFile) {
        propsFile.inputStream().use(::load)
    }
}
val releaseStorePath = System.getenv("TAMO_KEYSTORE_PATH")
    ?: keystoreProps.getProperty("storeFile")
    ?: "tamo-release.jks"
val releaseStoreFile = rootProject.file(releaseStorePath).takeIf { it.isFile }
    ?: file(releaseStorePath).takeIf { it.isFile }

val isBundleRequested = gradle.startParameter.taskNames.any {
    it.contains("bundle", ignoreCase = true)
}
val bundleCoachModelInApk = providers.gradleProperty("tamoBundleCoachModel")
    .map { it.toBooleanStrict() }
    .orElse(true)

android {
    namespace = "com.example.tamo"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "dev.jwyet.tamo"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 14
        versionName = "0.12.0"
        val localProps = Properties().apply {
            val f = rootProject.file("local.properties")
            if (f.isFile) f.inputStream().use(::load)
        }
        val arcgisToken = System.getenv("TAMO_ARCGIS_TOKEN")
            ?: localProps.getProperty("arcgis.token")
            ?: ""
        resValue("string", "tamo_arcgis_token", arcgisToken)
        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }
    assetPacks += listOf(":tamo_ai_pack")
    if (!isBundleRequested && bundleCoachModelInApk.get()) {
        sourceSets["main"].assets.srcDir(rootProject.file("tamo_ai_pack/src/main/assets"))
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = System.getenv("TAMO_KEYSTORE_PASSWORD")
                    ?: keystoreProps.getProperty("storePassword")
                keyAlias = System.getenv("TAMO_KEY_ALIAS")
                    ?: keystoreProps.getProperty("keyAlias")
                keyPassword = System.getenv("TAMO_KEY_PASSWORD")
                    ?: keystoreProps.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    androidResources {
        noCompress += "gguf"
    }
    buildFeatures {
        compose = true
        resValues = true
    }
}
