plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.hilt)   // 의존성 주입
    alias(libs.plugins.ksp)    // Hilt가 빌드할 때 주입 코드를 생성 (어노테이션 처리)
    alias(libs.plugins.navigation.safeargs)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.todo.todo_xml"
    compileSdk {
        version = release(37)   // core-ktx 1.19.1이 37 이상 요구
    }

    defaultConfig {
        applicationId = "com.todo.todo_xml"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    buildFeatures {
        viewBinding = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.navigation.fragment)   // Fragment 화면 이동
    implementation(libs.androidx.navigation.ui)
    implementation(libs.androidx.lifecycle.runtime)     // lifecycleScope (코루틴으로 API 호출)
    implementation(libs.retrofit)                        // API 호출
    implementation(libs.retrofit.gson)                   // JSON ↔ 객체
    implementation(libs.okhttp)                          // CookieJar, SSE 직접 읽기
    implementation(libs.okhttp.logging)                  // 요청/응답 로그 (Logcat)
    implementation(libs.hilt.android)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.markwon.core)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}