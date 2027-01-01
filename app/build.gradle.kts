import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.salawati.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.salawati.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 36
        versionName = "4.30.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        val keystoreFile = System.getenv("KEYSTORE_FILE")
        if (!keystoreFile.isNullOrBlank() && file(keystoreFile).exists()) {
            create("release") {
                storeFile = file(keystoreFile)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let {
                signingConfig = it
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// Launcher icon (v4.30): ALaa's chosen artwork (gold «زاد», crescent
// and lit mosque on royal navy). The snapshot push is text-only, so
// the foreground PNG (the picture itself, inset into the adaptive
// safe zone on transparency) travels Base64 in app/icon/ and is
// decoded here at build time into a generated resource. Legacy
// mipmaps for pre-adaptive devices come from the same bytes.
val zadIconResDir = layout.buildDirectory.dir("generated/zadIconRes")
val generateZadLauncherIcon by tasks.registering {
    val iconSource = layout.projectDirectory.file("icon/zad-launcher-icon.b64")
    inputs.file(iconSource)
    outputs.dir(zadIconResDir)
    doLast {
        val bytes = Base64.getMimeDecoder()
            .decode(iconSource.get().asFile.readText())
        val base = zadIconResDir.get().asFile
        listOf(
            "drawable-xxxhdpi/ic_launcher_foreground_img.png",
            "mipmap-xxxhdpi/ic_launcher.png",
            "mipmap-xxxhdpi/ic_launcher_round.png"
        ).forEach { relative ->
            val out = base.resolve(relative)
            out.parentFile.mkdirs()
            out.writeBytes(bytes)
        }
    }
}
android.sourceSets.getByName("main") {
    res.srcDir(files(zadIconResDir).builtBy(generateZadLauncherIcon))
}
tasks.matching { it.name.contains("merge") && it.name.contains("Resources") }
    .configureEach { dependsOn(generateZadLauncherIcon) }

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.6")
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
