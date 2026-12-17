plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "it.softairtools.arbitroai"
    compileSdk = 35
    defaultConfig {
        applicationId = "it.softairtools.arbitroai"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "0.2.0"
    }
    // Chiave fissa nel repo (privato): ogni build si installa sopra la precedente.
    // Solo per installazione diretta sul telefono di Marco, non per il Play Store.
    signingConfigs {
        create("sideload") {
            storeFile = file("arbitroai.keystore")
            storePassword = "arbitroai-sideload"
            keyAlias = "arbitroai"
            keyPassword = "arbitroai-sideload"
        }
    }
    buildTypes {
        debug { signingConfig = signingConfigs.getByName("sideload") }
        release { isMinifyEnabled = false; signingConfig = signingConfigs.getByName("sideload") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets["main"].assets.srcDirs(layout.buildDirectory.dir("generated/corpusAssets"))
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

// Copia corpus e glossario dentro gli asset dell'APK
val copyCorpus by tasks.registering(Copy::class) {
    from(rootProject.file("corpus/figt_corpus.jsonl"), rootProject.file("corpus/glossario.json"))
    into(layout.buildDirectory.dir("generated/corpusAssets"))
}
tasks.named("preBuild") { dependsOn(copyCorpus) }

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    // AI on-device (Gemma via LiteRT-LM). Richiede Kotlin >= 2.3.
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.21.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

tasks.withType<Test> {
    systemProperty("repoRoot", rootProject.projectDir.absolutePath)
    testLogging { showStandardStreams = true; events("passed", "failed") }
}
