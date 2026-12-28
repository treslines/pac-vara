import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// a assinatura da Play Store fica no keystore.properties, que não vai para o Git
// sem esse arquivo o projeto abre e roda igual, só a versão release sai sem assinatura
val arquivoDaChave = rootProject.file("keystore.properties")
val chave = Properties().apply {
    if (arquivoDaChave.exists()) arquivoDaChave.inputStream().use(::load)
}

fun dadoDaChave(nome: String): String =
    chave.getProperty(nome)?.takeIf { it.isNotBlank() } ?: error("Falta '$nome' no keystore.properties")

android {
    namespace = "com.dopromptaoplay.capiman"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.dopromptaoplay.capiman"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        if (arquivoDaChave.exists()) {
            create("release") {
                storeFile = rootProject.file(dadoDaChave("storeFile"))
                storePassword = dadoDaChave("storePassword")
                keyAlias = dadoDaChave("keyAlias")
                keyPassword = dadoDaChave("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    // mostra os idiomas do app nas configurações do Android 13 ou mais novo
    androidResources {
        generateLocaleConfig = true
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.play.review)
    testImplementation(libs.junit)
}
