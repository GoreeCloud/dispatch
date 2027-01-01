plugins { id("com.android.application") }
android {
    namespace = "com.goreecloud.dispatch.qasource"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.goreecloud.dispatch.qasource"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0-test-only"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
