plugins {
    id("java-library")
    id("xyz.jpenilla.run-paper") version "3.1.0"
    id("com.gradleup.shadow") version "9.6.1"
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
    implementation("com.jeff-media:custom-block-data:2.2.8")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks {
    runServer {
        // Configure the Minecraft version for our task.
        // This is the only required configuration besides applying the plugin.
        // Your plugin's jar (or shadowJar if present) will be used automatically.
        minecraftVersion("26.3")
        jvmArgs("-Xms2G", "-Xmx2G")
        // CraftEngine registers our custom blocks (trees). Version 26.11, Paper build, from Modrinth.
        downloadPlugins {
            modrinth("craftengine", "L1AtPEWP")
        }
        // Copy our CraftEngine pack (craftengine/foodrework) into the server first.
        dependsOn("installCraftEnginePack")
    }

    processResources {
        val props = mapOf("version" to version)
        filesMatching("paper-plugin.yml") {
            expand(props)
        }
    }

    shadowJar {
        // Move the library into our own package so it can't clash with
        // another plugin that bundles a different version of it.
        relocate("com.jeff_media.customblockdata", "io.github.emmett.foodrework.libs.customblockdata")
    }

    build {
        dependsOn(shadowJar)
    }
}

// --- Resource pack ---
// The pack is made of two parts that CraftEngine combines into one zip:
//  - resourcepack/            corn, bonus icons, the HUD shader (merged in by CraftEngine;
//                             see merge-external-folders in run/plugins/CraftEngine/config.yml)
//  - craftengine/foodrework/  our custom blocks (trees) and their textures
// CraftEngine writes the combined pack to run/plugins/CraftEngine/generated/resource_pack.zip
// when the server starts, or when an operator runs /ce reload all.

val craftEnginePack = file("run/plugins/CraftEngine/generated/resource_pack.zip")

// ./gradlew installCraftEnginePack copies craftengine/foodrework into the server's CraftEngine folder.
// runServer does this automatically. After changing it while the server runs, use /ce reload all.
tasks.register<Sync>("installCraftEnginePack") {
    group = "resource pack"
    from("craftengine/foodrework")
    into("run/plugins/CraftEngine/resources/foodrework")
}

// The Minecraft game folder on this computer (Mac, Windows or Linux).
val minecraftDir: File = run {
    val os = System.getProperty("os.name").lowercase()
    val home = System.getProperty("user.home")
    when {
        os.contains("win") -> File(System.getenv("APPDATA"), ".minecraft")
        os.contains("mac") -> File(home, "Library/Application Support/minecraft")
        else -> File(home, ".minecraft")
    }
}

// ./gradlew installResourcePack copies the combined pack into your own game's resourcepacks
// folder, so you can test it without the server sending it.
tasks.register<Copy>("installResourcePack") {
    group = "resource pack"
    // Local copies, because Gradle can't save references to the script itself between runs.
    val pack = craftEnginePack
    val oldFolder = File(minecraftDir, "resourcepacks/foodrework")
    from(pack)
    into(File(minecraftDir, "resourcepacks"))
    rename { "foodrework.zip" }
    doFirst {
        check(pack.exists()) { "Start the server once first, so CraftEngine builds the pack." }
        // The old unzipped copy of the pack, from before CraftEngine.
        oldFolder.deleteRecursively()
    }
}

// ./gradlew zipResourcePack copies the combined pack to build/resourcepack/foodrework-resourcepack.zip,
// the file to upload to GitHub Releases for other players.
tasks.register<Copy>("zipResourcePack") {
    group = "resource pack"
    val pack = craftEnginePack
    from(pack)
    into(layout.buildDirectory.dir("resourcepack"))
    rename { "foodrework-resourcepack.zip" }
    doFirst {
        check(pack.exists()) { "Start the server once first, so CraftEngine builds the pack." }
    }
}
