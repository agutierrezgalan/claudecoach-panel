import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.targets.js.dsl.ExperimentalDistributionDsl

// Aplicación web: arranque (Main.kt), implementaciones web de los puertos de :shared y vistas DOM.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName.set("coach")
        browser {
            commonWebpackConfig {
                outputFileName = "coach.js"
            }
            // La salida se queda donde la espera .github/workflows/deploy.yml (antes el módulo era la raíz).
            @OptIn(ExperimentalDistributionDsl::class)
            distribution {
                outputDirectory.set(rootProject.layout.buildDirectory.dir("dist/wasmJs/productionExecutable"))
            }
            // La lógica se prueba en :shared (Node); el navegador, con e2e/characterize.mjs.
            testTask { enabled = false }
        }
        binaries.executable()
    }
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
    sourceSets {
        wasmJsMain.dependencies {
            implementation(project(":shared"))
            implementation(libs.kotlinx.browser)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
