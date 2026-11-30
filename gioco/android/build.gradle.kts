import java.io.File
import java.util.zip.ZipFile

plugins {
    id("com.android.application")
}

val gdxVersion = project.property("gdxVersion") as String

android {
    namespace = "it.animix.gioco"
    compileSdk = 37

    defaultConfig {
        applicationId = "it.animix.gioco"
        minSdk = 24
        targetSdk = 37
        versionCode = 10
        versionName = "0.10"
    }

    sourceSets.getByName("main") {
        assets.directories.add("../assets")
        jniLibs.directories.add("libs")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

val natives = configurations.create("natives")

dependencies {
    implementation(project(":core"))
    implementation("com.badlogicgames.gdx:gdx-backend-android:$gdxVersion")
    for (abi in listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")) {
        natives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-$abi")
        natives("com.badlogicgames.gdx:gdx-freetype-platform:$gdxVersion:natives-$abi")
    }
}

// Copia le librerie native di libGDX in libs/<abi>, dove Android le cerca.
val copiaNativi = tasks.register("copiaNativiAndroid") {
    val jars = natives
    val cartella = layout.projectDirectory.dir("libs")
    inputs.files(jars)
    outputs.dir(cartella)
    doLast {
        for (jar in jars.files) {
            val abi = jar.nameWithoutExtension.substringAfter("natives-")
            val dest = cartella.dir(abi).asFile
            dest.mkdirs()
            ZipFile(jar).use { zip ->
                for (voce in zip.entries().asSequence()) {
                    if (voce.name.endsWith(".so")) {
                        zip.getInputStream(voce).use { input -> File(dest, voce.name.substringAfterLast('/')).outputStream().use { input.copyTo(it) } }
                    }
                }
            }
        }
    }
}

tasks.matching { it.name.contains("merge") && it.name.contains("JniLibFolders") }.configureEach {
    dependsOn(copiaNativi)
}
