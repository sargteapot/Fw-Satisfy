plugins { id("com.android.application") }
android {
    namespace = "nz.co.fordwalls.fwsatisfy"
    compileSdk = 35
    defaultConfig {
        applicationId = "nz.co.fordwalls.fwsatisfy"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0-alpha"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildTypes { release { isMinifyEnabled = false } }
}
