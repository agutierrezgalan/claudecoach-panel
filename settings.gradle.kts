pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}
dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}
rootProject.name = "claudecoach-panel"

// shared: código común (modelos, datos, ViewModels y presentadores), sin APIs del navegador.
// webApp: arranque, implementaciones web de los puertos y vistas DOM.
include(":shared", ":webApp")
