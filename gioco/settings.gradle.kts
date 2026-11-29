pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "animix"

// regole: le regole del gioco in Kotlin puro (lotte, IA, esperienza), senza grafica
// core:   il gioco libGDX, uguale su telefono e PC
// desktop: avvio su PC, per provarlo mentre si sviluppa
// android: avvio sul telefono (serve l'SDK di Android, indicato in local.properties)
include(":regole", ":core", ":desktop")
if (file("local.properties").exists() || System.getenv("ANDROID_HOME") != null) {
    include(":android")
}
