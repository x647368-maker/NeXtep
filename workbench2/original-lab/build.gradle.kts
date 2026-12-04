plugins { id("com.android.application") version "9.3.0" }
android {
    namespace = "io.atomicworkbench.original.lab"
    compileSdk { version = release(36) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "io.atomicworkbench.original.lab.v02"
        minSdk = 35
        targetSdk = 35
        versionCode = 2
        versionName = "0.2-lab"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("junit:junit:4.13.2")
}
