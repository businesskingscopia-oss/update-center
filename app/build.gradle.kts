import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.File
import java.security.MessageDigest

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.otastarter.xkqmvp"
    minSdk = 24
    targetSdk = 36
    versionCode = 3
    versionName = "1.0.2"

    buildConfigField(
      "String",
      "OTA_MANIFEST_URL",
      "\"https://raw.githubusercontent.com/businesskingscopia-oss/update-center/main/spakifix%20apk/version.json\""
    )

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}

// -----------------------------------------------------------------------------
// OTA APK Export Tasks
// Keeps standard Gradle outputs untouched while copying the compiled APK and a
// ready-to-host version.json into a custom target folder on your machine.
//
// Usage:
//   ./gradlew exportOtaDebugApk -PapkOutputDir=/path/to/your/folder
//   ./gradlew exportOtaReleaseApk -PapkOutputDir=/path/to/your/folder
// -----------------------------------------------------------------------------
abstract class ExportOtaApkTask : DefaultTask() {
  @get:InputDirectory
  abstract val apkSourceDir: DirectoryProperty

  @get:Input
  abstract val outputDirPath: Property<String>

  @get:Input
  abstract val variantName: Property<String>

  @get:Input
  abstract val appVersionCode: Property<Int>

  @get:Input
  abstract val appVersionName: Property<String>

  @TaskAction
  fun export() {
    val sourceDir = apkSourceDir.get().asFile
    val sourceApk =
      sourceDir.listFiles()?.firstOrNull { it.isFile && it.extension == "apk" }
        ?: throw GradleException(
          "No .apk found in ${sourceDir.absolutePath} after assemble${variantName.get().replaceFirstChar { it.uppercase() }}"
        )

    val targetDir = File(outputDirPath.get())
    targetDir.mkdirs()

    val variant = variantName.get()
    val vName = appVersionName.get()
    val vCode = appVersionCode.get()

    val versionedName = "ota-starter-v${vName}-${variant}.apk"
    val versionedApk = File(targetDir, versionedName)
    val latestApk = File(targetDir, "latest.apk")

    sourceApk.copyTo(versionedApk, overwrite = true)
    sourceApk.copyTo(latestApk, overwrite = true)

    val digest = MessageDigest.getInstance("SHA-256")
    sourceApk.inputStream().use { input ->
      val buffer = ByteArray(8192)
      var read = input.read(buffer)
      while (read > 0) {
        digest.update(buffer, 0, read)
        read = input.read(buffer)
      }
    }
    val sha256 = digest.digest().joinToString("") { b -> "%02x".format(b) }

    val versionJson =
      """
      |{
      |  "versionCode": $vCode,
      |  "versionName": "$vName",
      |  "apkUrl": "https://raw.githubusercontent.com/businesskingscopia-oss/update-center/main/spakifix%20apk/$versionedName",
      |  "sha256": "$sha256",
      |  "releaseNotes": "Release v$vName (build $vCode)",
      |  "forceUpdate": false
      |}
      |""".trimMargin()

    val manifestFile = File(targetDir, "version.json")
    manifestFile.writeText(versionJson)

    logger.lifecycle("============================================================")
    logger.lifecycle("OTA Export Complete ($variant)")
    logger.lifecycle("  Versioned APK : ${versionedApk.absolutePath}")
    logger.lifecycle("  Latest APK    : ${latestApk.absolutePath}")
    logger.lifecycle("  Manifest JSON : ${manifestFile.absolutePath}")
    logger.lifecycle("  SHA-256       : $sha256")
    logger.lifecycle("============================================================")
  }
}

fun registerOtaExportTask(taskName: String, variant: String, assembleTaskName: String) {
  val outputDirProp =
    providers.gradleProperty("apkOutputDir")
      .orElse(providers.environmentVariable("OTA_OUTPUT_DIR"))
      .orElse(layout.projectDirectory.dir("../spakifix apk").asFile.absolutePath)
  val apkDir = layout.buildDirectory.dir("outputs/apk/$variant")
  val vCode = android.defaultConfig.versionCode ?: 1
  val vName = android.defaultConfig.versionName ?: "1.0.0"

  tasks.register<ExportOtaApkTask>(taskName) {
    group = "ota"
    description =
      "Builds $variant APK and exports it + version.json to -PapkOutputDir (or OTA_OUTPUT_DIR)."
    dependsOn(assembleTaskName)
    apkSourceDir.set(apkDir)
    outputDirPath.set(outputDirProp)
    variantName.set(variant)
    appVersionCode.set(vCode)
    appVersionName.set(vName)
  }
}

registerOtaExportTask(
  taskName = "exportOtaDebugApk",
  variant = "debug",
  assembleTaskName = "assembleDebug",
)

registerOtaExportTask(
  taskName = "exportOtaReleaseApk",
  variant = "release",
  assembleTaskName = "assembleRelease",
)
