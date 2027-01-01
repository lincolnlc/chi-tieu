plugins {
    id("com.android.application")
}

android {
    namespace = "com.lincoln.gialap"
    compileSdk = 36

    defaultConfig {
        applicationId = System.getenv("GOI_GIA")
        minSdk = 34
        targetSdk = 36
        versionCode = 1
        versionName = "thu"
    }
}
