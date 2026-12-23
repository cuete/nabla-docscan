import java.util.Properties
import java.time.LocalDate

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.kapt)
    alias(libs.plugins.hilt)
}

// Load local.properties (never committed to git)
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) load(file.inputStream())
}

// Auto-increment version: YYYY.MM.DD.NN
val versionPropsFile = file("version.properties")
val today = LocalDate.now().toString() // "YYYY-MM-DD"
val todayCompact = today.replace("-", "") // "YYYYMMDD"

val versionProps = Properties()
var buildNumber = 1
if (versionPropsFile.exists()) {
    versionProps.load(versionPropsFile.inputStream())
    val lastDate = versionProps.getProperty("lastDate", "")
    buildNumber = if (lastDate == today) {
        versionProps.getProperty("buildNumber", "0").toInt() + 1
    } else {
        1
    }
}
versionProps.setProperty("lastDate", today)
versionProps.setProperty("buildNumber", buildNumber.toString())
versionPropsFile.writer().use { versionProps.store(it, null) }

val buildNN = buildNumber.toString().padStart(2, '0')
val computedVersionCode = "$todayCompact$buildNN".toInt()
val computedVersionName = "1.0"

// The release key lives outside the repo: local.properties only points at the file that describes it.
val signingProps = localProperties.getProperty("release.signingProperties")?.let { path ->
    val file = file(path.trim())
    require(file.exists()) { "release.signingProperties points at a missing file: $file" }
    Properties().apply { file.inputStream().use { load(it) } }
}

android {
    // Code package only. The installed package name is applicationId below.
    namespace = "com.nabla.docscan"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.nabla.scan"
        minSdk = 26
        targetSdk = 34
        versionCode = computedVersionCode
        versionName = computedVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // MSAL client ID from local.properties (no hardcoded secrets)
        buildConfigField(
            "String",
            "MSAL_CLIENT_ID",
            "\"${localProperties.getProperty("msal.clientId", "YOUR_CLIENT_ID_HERE")}\""
        )
        buildConfigField(
            "String",
            "ONEDRIVE_FOLDER_ID",
            "\"${localProperties.getProperty("onedrive.folderId", "root")}\""
        )
    }

    // APK naming: <applicationId>-debug.apk for debug, <applicationId>.apk for release
    applicationVariants.all {
        val variant = this
        variant.outputs.all {
            val output = this as com.android.build.gradle.internal.api.BaseVariantOutputImpl
            output.outputFileName = if (variant.buildType.name == "debug") "$applicationId-debug.apk" else "$applicationId.apk"
        }
    }

    signingConfigs {
        signingProps?.let { props ->
            create("release") {
                storeFile = file(props.getProperty("storeFile"))
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }

    // Without a release key configured, the release APK is left unsigned.
    buildTypes {
        debug {
            manifestPlaceholders["msalSignaturePath"] = "/3kezWOFkN+leRVL/ddB4wxeCZnM="
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            // Microsoft sign-in checks the signing certificate, so each key has its own redirect.
            manifestPlaceholders["msalSignaturePath"] = "/2VEM3Uit76kUWzd3KlDa/m/rEw8="
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.constraintlayout)
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.livedata.ktx)
    implementation(libs.activity.ktx)
    implementation(libs.fragment.ktx)
    implementation(libs.navigation.fragment.ktx)
    implementation(libs.navigation.ui.ktx)

    // CameraX
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)

    // ML Kit
    implementation(libs.mlkit.doc.scanner)
    implementation(libs.mlkit.text.recognition)

    // DI
    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)

    // Async
    implementation(libs.coroutines.android)

    // Microsoft Auth + Graph
    implementation(libs.msal)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)

    // Image loading
    implementation(libs.coil)
}

