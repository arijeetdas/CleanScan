import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Properties
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val appVersionCode = 2
val appVersionName = "0.2.0"

android {
    namespace = "com.arijeet.cleanscan"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.arijeet.cleanscan"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val keystorePropsFile = rootProject.file("keystore.properties")
    val keystoreProps = Properties().apply {
        if (keystorePropsFile.exists()) {
            keystorePropsFile.inputStream().use { load(it) }
        }
    }
    val releaseStorePath = System.getenv("RELEASE_STORE_FILE")
        ?: keystoreProps.getProperty("storeFile")
    val releaseStorePassword = System.getenv("RELEASE_STORE_PASSWORD")
        ?: keystoreProps.getProperty("storePassword")
    val releaseKeyAlias = System.getenv("RELEASE_KEY_ALIAS")
        ?: keystoreProps.getProperty("keyAlias")
    val releaseKeyPassword = System.getenv("RELEASE_KEY_PASSWORD")
        ?: keystoreProps.getProperty("keyPassword")
    val hasReleaseSigning = !releaseStorePath.isNullOrBlank() &&
        !releaseStorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank() &&
        file(releaseStorePath).exists()

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStorePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            applicationIdSuffix = ".beta"
            versionNameSuffix = "-beta"
            isMinifyEnabled = false
        }
    }

    val requestedSingleAbi = providers.gradleProperty("singleAbi").orNull
    splits {
        abi {
            isEnable = true
            reset()
            if (!requestedSingleAbi.isNullOrBlank()) {
                include(requestedSingleAbi)
                isUniversalApk = false
            } else {
                include("arm64-v8a", "armeabi-v7a", "x86_64")
                isUniversalApk = true
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

val abiVersionCodes = mapOf(
    "armeabi-v7a" to 1,
    "arm64-v8a" to 2,
    "x86_64" to 3,
)

androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            val abiFilter = output.filters.find {
                it.filterType == com.android.build.api.variant.FilterConfiguration.FilterType.ABI
            }?.identifier
            val offset = abiVersionCodes[abiFilter] ?: 0
            output.versionCode.set(appVersionCode * 10 + offset)
        }
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:domain"))
    implementation(project(":core:tasks"))
    implementation(project(":core:data"))
    implementation(project(":core:engine-media"))
    implementation(project(":core:engine-pdf"))
    implementation(project(":core:engine-native"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:scanner"))
    implementation(project(":feature:pdf-studio"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.biometric)
    implementation(libs.mlkit.document.scanner)
    implementation(libs.hilt.android)
    implementation(libs.hilt.work)
    ksp(libs.hilt.compiler)
    ksp(libs.hilt.work.compiler)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}

/**
 * Mandatory Privacy Audit: fails the build if INTERNET, CAMERA, or legacy storage
 * permissions appear in any merged AndroidManifest.xml.
 */
tasks.register("verifyZeroInternetPermission") {
    group = "verification"
    description = "Fails the build if INTERNET, CAMERA, or forbidden storage permissions appear in merged manifests."
    dependsOn("processDebugMainManifest")

    doLast {
        val mergedManifestDir = layout.buildDirectory.dir("intermediates/merged_manifests").get().asFile
        val manifests = mergedManifestDir.walkTopDown().filter { it.name == "AndroidManifest.xml" }.toList()
        if (manifests.isEmpty()) {
            throw GradleException("No merged AndroidManifest.xml found under ${mergedManifestDir.absolutePath}")
        }
        val forbiddenPermissions = setOf(
            "android.permission.INTERNET",
            "android.permission.CAMERA",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.MANAGE_EXTERNAL_STORAGE",
        )
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true

        manifests.forEach { manifest ->
            val doc = factory.newDocumentBuilder().parse(manifest)
            val nodes = doc.getElementsByTagName("uses-permission")
            val found = mutableListOf<String>()
            for (i in 0 until nodes.length) {
                val elem = nodes.item(i)
                val perm = elem.attributes?.getNamedItemNS("http://schemas.android.com/apk/res/android", "name")?.nodeValue
                    ?: elem.attributes?.getNamedItem("android:name")?.nodeValue
                if (perm != null && perm in forbiddenPermissions) {
                    found += perm
                }
            }
            if (found.isNotEmpty()) {
                throw GradleException(
                    "PRIVACY INVARIANT VIOLATED in ${manifest.absolutePath}: forbidden permissions present: $found",
                )
            }
            logger.lifecycle("PASS verifyZeroInternetPermission: ${manifest.relativeTo(projectDir)} has 0 forbidden permissions.")
        }
    }
}

/**
 * Mandatory 16 KB ELF page-size alignment check for packaged native .so libraries.
 */
tasks.register("verify16KbAlignment") {
    group = "verification"
    description = "Checks that any packaged arm64-v8a / x86_64 .so libraries are 16 KB aligned."

    doLast {
        val apkDir = layout.buildDirectory.dir("outputs/apk").get().asFile
        val apks = if (apkDir.exists()) apkDir.walkTopDown().filter { it.extension == "apk" }.toList() else emptyList()
        if (apks.isEmpty()) {
            logger.lifecycle("verify16KbAlignment: No APKs built yet; build an APK first to audit native .so alignment.")
            return@doLast
        }
        var checkedSoCount = 0
        apks.forEach { apk ->
            ZipFile(apk).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (entry.name.startsWith("lib/arm64-v8a/") || entry.name.startsWith("lib/x86_64/")) {
                        if (entry.name.endsWith(".so")) {
                            checkedSoCount++
                            zip.getInputStream(entry).use { input ->
                                val header = input.readNBytes(64)
                                if (header.size >= 64 && header[0] == 0x7f.toByte() && header[1] == 'E'.code.toByte()) {
                                    // Verify ELF64 PT_LOAD p_align >= 16384 when parsing program headers
                                    val ePhOff = ByteBuffer.wrap(header, 32, 8)
                                        .order(ByteOrder.LITTLE_ENDIAN).long
                                    val ePhEntSize = ByteBuffer.wrap(header, 54, 2)
                                        .order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
                                    val ePhNum = ByteBuffer.wrap(header, 56, 2)
                                        .order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
                                    val totalNeeded = (ePhOff + ePhEntSize.toLong() * ePhNum).toInt()
                                    if (totalNeeded <= 1024 * 1024) {
                                        zip.getInputStream(entry).use { fullIn ->
                                            val bytes = fullIn.readNBytes(totalNeeded)
                                            for (i in 0 until ePhNum) {
                                                val off = ePhOff.toInt() + i * ePhEntSize
                                                if (off + 56 <= bytes.size) {
                                                    val pType = ByteBuffer.wrap(bytes, off, 4)
                                                        .order(ByteOrder.LITTLE_ENDIAN).int
                                                    if (pType == 1) { // PT_LOAD
                                                        val pAlign = ByteBuffer.wrap(bytes, off + 48, 8)
                                                            .order(ByteOrder.LITTLE_ENDIAN).long
                                                        if (pAlign < 16384L) {
                                                            throw GradleException(
                                                                "16 KB alignment failed for ${entry.name} in ${apk.name}: PT_LOAD p_align=$pAlign",
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        logger.lifecycle("PASS verify16KbAlignment: audited $checkedSoCount native .so files across ${apks.size} APK(s).")
    }
}
