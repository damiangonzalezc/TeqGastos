import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    jacoco
}

// Datos de la firma: se leen de keystore.properties (no se sube a GitHub con las claves reales)
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "cl.duoc.teqgastos"
    compileSdk = 35

    defaultConfig {
        applicationId = "cl.duoc.teqgastos"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (keystoreProps.isNotEmpty()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (keystoreProps.isNotEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.navigation.compose)

    // Caché local (funciona sin conexión)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Consumo de los microservicios y de la API externa
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.logging)

    // Carga de la foto del comprobante
    implementation(libs.coil.compose)

    // Mapa para elegir el lugar del gasto (OpenStreetMap, sin API key)
    implementation(libs.osmdroid)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

/*
 * Reporte de cobertura del código lógico (dominio, ViewModels, mapeos y errores de red).
 * Ejecutar:  ./gradlew jacocoLogicaReport
 * Abrir:     app/build/reports/jacoco/jacocoLogicaReport/html/index.html
 */
tasks.register<JacocoReport>("jacocoLogicaReport") {
    dependsOn("testDebugUnitTest")
    group = "verification"
    description = "Cobertura de pruebas unitarias sobre la lógica de la app"

    reports {
        html.required.set(true)
        xml.required.set(true)
    }

    val incluidas = listOf(
        "cl/duoc/teqgastos/domain/**",
        "cl/duoc/teqgastos/data/remote/Mapeos*",
        "cl/duoc/teqgastos/data/remote/ApiErrores*",
        "cl/duoc/teqgastos/data/remote/ApiException*",
        "cl/duoc/teqgastos/ui/screens/**/*ViewModel*",
        "cl/duoc/teqgastos/ui/screens/**/*UiState*",
        "cl/duoc/teqgastos/ui/screens/**/RevisionForm*",
        "cl/duoc/teqgastos/ui/screens/**/RedEstado*",
        "cl/duoc/teqgastos/ui/screens/**/ServidorForm*"
    )
    val excluidas = listOf("**/*\$\$serializer*", "**/*ComposableSingletons*")

    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) {
            include(incluidas)
            exclude(excluidas)
        }
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        fileTree(layout.buildDirectory) {
            include(
                "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec",
                "jacoco/testDebugUnitTest.exec"
            )
        }
    )
}
