plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Cloud save needs app/google-services.json. The file holds project keys and is
// not committed, so apply the Google Services plugin only when the file exists.
// Without it, the build still works and the app keeps cloud sync off.
val hasGoogleServices = file("google-services.json").exists()
if (hasGoogleServices) {
    apply(plugin = "com.google.gms.google-services")
}

// When the plugin is absent, nothing defines default_web_client_id. Provide a
// plain fallback resource so BoardCloud.kt compiles.
val googleServicesFallbackRes = layout.buildDirectory.dir("generated/googleServicesFallback/res")
if (!hasGoogleServices) {
    val generateGoogleServicesFallback = tasks.register("generateGoogleServicesFallback") {
        val outFile = googleServicesFallbackRes.map { it.file("values/google_services_fallback.xml") }
        outputs.file(outFile)
        doLast {
            val target = outFile.get().asFile
            target.parentFile.mkdirs()
            target.writeText(
                "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n" +
                    "<resources>\n" +
                    "    <string name=\"default_web_client_id\" translatable=\"false\"></string>\n" +
                    "</resources>\n"
            )
        }
    }
    tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(generateGoogleServicesFallback) }
}

android {
    namespace = "com.example.inkstudio"

    sourceSets {
        getByName("main") {
            if (!hasGoogleServices) res.srcDir(googleServicesFallbackRes)
        }
    }
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.inkstudio.mlabkx"
        minSdk = 26
        targetSdk = 36
        versionCode = 32
        versionName = "1.1.30"
    }

    signingConfigs {
        create("debugConfig") {
            val ks = rootProject.file("debug.keystore")
            if (ks.exists()) {
                storeFile = ks
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
        // Release signing comes from the environment, so no key or password lives in
        // the repo. Without all four variables the release APK stays unsigned.
        val storePath = System.getenv("INK_RELEASE_STORE_FILE")
        val storePassword = System.getenv("INK_RELEASE_STORE_PASSWORD")
        val keyAlias = System.getenv("INK_RELEASE_KEY_ALIAS")
        val keyPassword = System.getenv("INK_RELEASE_KEY_PASSWORD")
        if (!storePath.isNullOrBlank() && !storePassword.isNullOrBlank() &&
            !keyAlias.isNullOrBlank() && !keyPassword.isNullOrBlank()
        ) {
            create("releaseConfig") {
                storeFile = rootProject.file(storePath)
                this.storePassword = storePassword
                this.keyAlias = keyAlias
                this.keyPassword = keyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (rootProject.file("debug.keystore").exists()) {
                signingConfig = signingConfigs.getByName("debugConfig")
            }
        }
        release {
            // R8 removes unused code and resources; the APK gets much smaller.
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfigs.findByName("releaseConfig")?.let { signingConfig = it }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlinOptions {
        jvmTarget = "21"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.window.size)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.pdfbox.android)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.play.services.auth)
    implementation(libs.kotlinx.coroutines.play.services)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    debugImplementation(libs.androidx.ui.tooling)
}
