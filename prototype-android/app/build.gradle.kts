plugins { id("com.android.application") }

android {
    namespace = "app.entoru.driveprototype"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.entoru.driveprototype"
        minSdk = 26
        targetSdk = 36
        versionCode = 21
        versionName = "0.21"
    }

    signingConfigs {
        create("prototypeDebug") {
            storeFile = rootProject.file(".local-signing/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    buildTypes { getByName("debug") { signingConfig = signingConfigs.getByName("prototypeDebug") } }
}

dependencies {
    implementation("com.google.android.gms:play-services-auth:22.0.0")
}
