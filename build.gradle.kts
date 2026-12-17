import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import org.jlleitschuh.gradle.ktlint.KtlintExtension

// Raíz: declara los plugins (los aplican los módulos), el lint común y la política del lock de npm.
plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

// Lint igual en los dos módulos (con dos no compensa un convention plugin): `gradle check` lo pasa todo.
subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "io.gitlab.arturbosch.detekt")

    configure<KtlintExtension> {
        version.set(rootProject.libs.versions.ktlint.cli)
        // El código generado (fixtures del contrato) no se formatea.
        filter { exclude { it.file.path.contains("/build/") } }
    }
    configure<DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
        baseline = file("detekt-baseline.xml")
        source.setFrom("src")
    }
    // Detekt 1.23 está compilado con Kotlin 2.0.21; el plugin de Kotlin forzaría la versión del proyecto.
    configurations.matching { it.name == "detekt" }.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.jetbrains.kotlin") useVersion("2.0.21")
        }
    }
}

// Seguridad de la cadena de suministro: el lock de npm es obligatorio y no se reescribe solo.
plugins.withType<org.jetbrains.kotlin.gradle.targets.wasm.npm.WasmNpmResolverPlugin> {
    the<org.jetbrains.kotlin.gradle.targets.wasm.npm.WasmNpmExtension>().apply {
        packageLockMismatchReport.set(org.jetbrains.kotlin.gradle.targets.js.npm.LockFileMismatchReport.FAIL)
        packageLockAutoReplace.set(false)
        reportNewPackageLock.set(true)
    }
}
