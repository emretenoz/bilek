plugins { alias(libs.plugins.android.library) }
android {
    namespace = "com.etenoz.bilek.link"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig { minSdk = 30 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies { implementation(project(":protocol")) }
dependencies { testImplementation(libs.junit) }
