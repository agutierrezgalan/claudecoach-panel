// Raíz: solo declara los plugins (los aplican los módulos) y la política del lock de npm, que es global.
plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

// Seguridad de la cadena de suministro: el lock de npm es obligatorio y no se reescribe solo.
plugins.withType<org.jetbrains.kotlin.gradle.targets.wasm.npm.WasmNpmResolverPlugin> {
    the<org.jetbrains.kotlin.gradle.targets.wasm.npm.WasmNpmExtension>().apply {
        packageLockMismatchReport.set(org.jetbrains.kotlin.gradle.targets.js.npm.LockFileMismatchReport.FAIL)
        packageLockAutoReplace.set(false)
        reportNewPackageLock.set(true)
    }
}
