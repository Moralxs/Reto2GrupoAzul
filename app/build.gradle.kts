import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Datos del correo SMTP. Se leen de local.properties (no se sube a git) para que
// la contraseña no quede en el repositorio. Ver LEEME_EXPORTAR.md.
val propiedadesLocales = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

fun local(clave: String, porDefecto: String = ""): String =
    propiedadesLocales.getProperty(clave, porDefecto).trim()

// Convierte un texto en literal Java para BuildConfig ("..." con comillas escapadas).
fun literal(valor: String): String =
    "\"" + valor.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.example.reto1azul"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.reto1azul"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SMTP_HOST", literal(local("smtp.host", "smtp.gmail.com")))
        buildConfigField("int", "SMTP_PORT", (local("smtp.port").toIntOrNull() ?: 587).toString())
        buildConfigField("String", "SMTP_USER", literal(local("smtp.user")))
        // Gmail muestra la contraseña de aplicación en grupos de 4: se quitan los espacios.
        buildConfigField("String", "SMTP_PASSWORD", literal(local("smtp.password").replace(" ", "")))
        buildConfigField("String", "SMTP_TO", literal(local("smtp.to")))
    }

    buildFeatures {
        buildConfig = true
    }

    // Las librerías de correo traen archivos de licencia con el mismo nombre.
    packaging {
        resources {
            pickFirsts += setOf(
                "META-INF/LICENSE.md", "META-INF/NOTICE.md",
                "META-INF/LICENSE.txt", "META-INF/NOTICE.txt"
            )
        }
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("org.bouncycastle:bcprov-jdk18on:1.79")
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.play.services.maps)
    implementation(libs.android.mail)
    implementation(libs.android.activation)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}