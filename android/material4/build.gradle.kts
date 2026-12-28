plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    `maven-publish`
}

android {
    namespace = "com.lvl3234.material4"
    compileSdk = 36
    defaultConfig { minSdk = 24 }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        targetSdk = 35
        unitTests {
            isIncludeAndroidResources = true
            all { it.systemProperty("material4.tokens", rootProject.file("tokens/material4-tokens.json").path) }
        }
    }
    lint { targetSdk = 35 }
    publishing { singleVariant("release") { withSourcesJar() } }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

publishing {
    publications.register<MavenPublication>("release") {
        groupId = "com.lvl3234.material4"
        artifactId = "materiais"
        version = providers.gradleProperty("material4.version").get()
        afterEvaluate { from(components["release"]) }
    }
    repositories.maven(rootProject.layout.buildDirectory.dir("maven")) { name = "pacote" }
}
