buildscript { dependencies { classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.10") } }
plugins { id("com.android.application") version "9.3.1" }
android {
    namespace = "cn.fuxi.mpkg"
    compileSdk = 36
    buildTypes.getByName("release").isCrunchPngs = false
    buildToolsVersion = "36.1.0"
    defaultConfig {
        applicationId = "cn.fuxi.foxysky"
        minSdk = 26
        targetSdk = 36
        versionCode = 11
        versionName = "1.8.2"
    }
}


dependencies { compileOnly(project(":bridge")) }

