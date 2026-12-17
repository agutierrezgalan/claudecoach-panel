import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import java.util.Base64

// Código común: contrato, datos, ViewModels y presentadores. Sin APIs del navegador (lo vigila
// checkCommonMainIsPlatformFree). Hoy solo tiene el target web; otra plataforma solo añade el suyo.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

// Fixtures del contrato (copiados de ClaudeCoach/contract) -> objeto Kotlin para los tests.
val contractFixtures = tasks.register("generateContractFixtures") {
    val inDir = rootProject.layout.projectDirectory.dir("contract/fixtures")
    val outDir = layout.buildDirectory.dir("generated/contract/kotlin")
    inputs.dir(inDir)
    outputs.dir(outDir)
    doLast {
        fun b64(name: String) = Base64.getEncoder().encodeToString(inDir.file(name).asFile.readBytes())
        val file = outDir.get().file("coach/fixtures/ContractFixtures.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |// Generado por la tarea generateContractFixtures. No editar.
            |package coach.fixtures
            |
            |import kotlin.io.encoding.Base64
            |
            |object ContractFixtures {
            |    /** Contraseña pública del fixture SINTÉTICO (ver ClaudeCoach/entreno/contract.py). */
            |    const val PASSWORD: String = "contrato-de-prueba-123"
            |    val PLAIN: String = Base64.decode("${b64("panel-v2.json")}").decodeToString()
            |    val ENCRYPTED: String = Base64.decode("${b64("panel-v2.enc.json")}").decodeToString()
            |    /** GET /v1/cuaderno de ejemplo (cuaderno SINTÉTICO, contrato cuaderno v1). */
            |    val CUADERNO: String = Base64.decode("${b64("cuaderno-v1.json")}").decodeToString()
            |}
            |""".trimMargin(),
        )
    }
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        // Los tests corren en Node (wasmJsNodeTest), como antes.
        nodejs()
    }
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.configure { kotlin.srcDir(contractFixtures) }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
