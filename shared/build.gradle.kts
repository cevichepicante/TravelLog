import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

// 공용 앱 진입점: 테마, 하단 탭, 내비게이션, DI 조립 (Android 앱과 iOS 앱이 함께 사용)
kotlin {
    android {
        namespace = "com.travellog.shared"
        compileSdk = 37
        minSdk = 26
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:ui"))
            api(project(":core:model"))
            api(project(":core:network"))
            implementation(project(":core:data"))
            implementation(project(":feature:map"))
            implementation(project(":feature:add-record"))
            implementation(libs.jb.navigation.compose)
            implementation(libs.koin.compose)
            api(libs.koin.core)
        }
    }
}
