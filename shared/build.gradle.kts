plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("com.android.kotlin.multiplatform.library")
    id("app.cash.sqldelight")
}

kotlin {
    compilerOptions {
        optIn.add("kotlin.time.ExperimentalTime")
    }

    androidLibrary {
        namespace = "com.example.ideagraph.shared"
        compileSdk = 36
        minSdk = 24
        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    iosArm64()
    iosSimulatorArm64()
    iosX64()

    sourceSets {
        commonMain.dependencies {
            api("io.insert-koin:koin-core:4.1.1")
            api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            api("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
            api("app.cash.sqldelight:runtime:2.1.0")
            implementation("app.cash.sqldelight:coroutines-extensions:2.1.0")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
        }
        getByName("androidHostTest").dependencies {
            implementation("app.cash.sqldelight:sqlite-driver:2.1.0")
        }
        androidMain.dependencies {
            implementation("app.cash.sqldelight:android-driver:2.1.0")
            implementation("androidx.sqlite:sqlite-framework:2.5.1")
        }
        iosMain.dependencies {
            implementation("app.cash.sqldelight:native-driver:2.1.0")
        }
    }
}

sqldelight {
    databases {
        create("IdeaGraphDatabase") {
            packageName.set("com.example.ideagraph.shared.db")
        }
    }
}
