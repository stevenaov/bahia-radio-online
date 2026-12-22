import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

val keystoreProperties = Properties().apply {
  val propsFile = rootProject.file("keystore/keystore.properties")
  if (propsFile.exists()) {
    propsFile.inputStream().use { load(it) }
  }
}

fun resolveSigningValue(envKey: String, propKey: String): String? {
  return System.getenv(envKey)?.takeIf { it.isNotBlank() }
    ?: (project.findProperty(propKey) as? String)?.takeIf { it.isNotBlank() }
    ?: keystoreProperties.getProperty(propKey)?.takeIf { it.isNotBlank() }
}

android {
  namespace = "com.bahiaradio.online"
  compileSdk = 37

  defaultConfig {
    applicationId = "com.bahiaradio.online"
    minSdk = 26
    targetSdk = 36
    versionCode = 8
    versionName = "1.5.1"
  }

  signingConfigs {
    create("release") {
      val ksFile = rootProject.file("keystore/bahia-radio-release.jks")
      val storeCredential = resolveSigningValue("BAHIA_KS_PASS", "storePassword")
      val aliasValue = resolveSigningValue("BAHIA_KEY_ALIAS", "keyAlias")
      val signingCredential = resolveSigningValue("BAHIA_KEY_PASS", "keyPassword")
      if (ksFile.exists() && storeCredential != null && aliasValue != null && signingCredential != null) {
        storeFile = ksFile
        storePassword = storeCredential
        keyAlias = aliasValue
        keyPassword = signingCredential
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      val releaseSigning = signingConfigs.getByName("release")
      if (releaseSigning.storeFile != null) {
        signingConfig = releaseSigning
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  buildFeatures {
    compose = true
    aidl = false
    buildConfig = true
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
  }
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose UI
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)
  debugImplementation(libs.androidx.compose.ui.tooling)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Media3 (Background playback, HLS fallback, MediaLibraryService / Android Auto)
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.exoplayer.hls)
  implementation(libs.androidx.media3.session)
  implementation(libs.androidx.media3.common)

  // Kyant0 Liquid Glass (Backdrop)
  implementation(libs.kyant.backdrop)

  // Artwork, Dynamic Palette, Preferences, Networking
  implementation(libs.coil.compose)
  implementation(libs.androidx.palette.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.okhttp)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.kotlinx.coroutines.guava)

  // Tests
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
