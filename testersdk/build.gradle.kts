plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("maven-publish")
}

android {
    namespace = "com.testerplatform.sdk"
    compileSdk = 34

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    // مطلوب لنشر متغيّر release (AAR) عبر maven-publish.
    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

dependencies {
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.lifecycle:lifecycle-process:2.7.0")
    implementation("com.android.installreferrer:installreferrer:2.2")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
}

// إحداثيات المكتبة عند النشر.
publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = "com.testerplatform"
            artifactId = "testersdk"
            version = "1.0.0"

            afterEvaluate {
                from(components["release"])
            }
        }
    }
    // وجهة محلية اختيارية لاختبار النشر دون خادم.
    repositories {
        maven {
            name = "localRepo"
            url = uri("${rootProject.buildDir}/local-maven")
        }
    }
}
