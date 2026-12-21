// =================================================================== IMPORTS
import java.util.Properties

// =================================================================== PLUGINS
plugins {
    // -- JAVA <FORCE>
    id("java-library")
    // -- SHADOW <FORCE>
    id("com.gradleup.shadow") version "9.6.1"
    // -- PAPER <FORCE>
    id("xyz.jpenilla.run-paper") version "3.1.0"

    // -- IntelliJIDEA <RECOMMENDED>
    id("idea")


}

repositories {
    mavenCentral()

    // Uncomment if needed
    maven("https://repo.papermc.io/repository/maven-public/")

    // -- VAULT <ADD-ON>
    maven("https://jitpack.io")

    // -- PLACEHOLDERAPI <ADD-ON>
    //maven("https://repo.extendedclip.com/releases/")

    // -- WORLDGUARD <ADD-ON>
    //maven("https://maven.enginehub.org/repo/")

    // -- InvUI <API>
    maven("https://repo.xenondevs.xyz/releases")
}

dependencies {
    // -- PAPER <FORCE>
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")

    // Uncomment if needed

    // -- LUCKPERMS <ADD-ON>
    //compileOnly("net.luckperms:api:5.5")

    // -- VAULT <ADD-ON>
    compileOnly("com.github.MilkBowl:VaultAPI:1.7.1") { isTransitive = false }

    // -- PLACEHOLDERAPI <ADD-ON>
    //compileOnly("me.clip:placeholderapi:2.11.6")

    // -- WORLDGUARD <ADD-ON>
    //compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.12") { isTransitive = false; }


    // -- InvUI <API> [2.4.0 - 2.5.x = Minecraft 26.3]
    implementation("xyz.xenondevs.invui:invui:2.5.2")
}

// =================================================================== JAVA VERSION
java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

// =================================================================== EXCLUDER
val excluded = listOf(
    "notes",
    "not_working/stuff"
)

idea {
    module {
        excludeDirs.addAll(excluded.map { file(it) })
    }
}

tasks.processResources {
    excluded.forEach { exclude("$it/**") }
}

// =================================================================== BUILD OPTIONS (gradle.properties)
val propsFile = layout.projectDirectory.file("gradle.properties").asFile
val buildProps = Properties().apply {
    propsFile.reader().use { load(it) }
}

// -- ONLY SHADOW <FEATURE>
val onlyShadow = buildProps.getProperty("onlyShadow", "false").toBoolean()

// -- BUILD NUMERATION <FEATURE>
val numerationEnabled = buildProps.getProperty("buildNumeration.enabled", "false").toBoolean()
val numerationIncrement = buildProps.getProperty("buildNumeration.increment", "false").toBoolean()
val buildNumber = buildProps.getProperty("buildNumeration.number", "1").trim().toIntOrNull() ?: 1

val fileVersion = if (numerationEnabled) {
    "${project.version}-Build-${buildNumber.toString().padStart(4, '0')}"
} else {
    project.version.toString()
}

// =================================================================== TASKS
tasks {

    // ------- COMPILE
    // UTF-8 - the source contains characters like '»'
    withType<JavaCompile> {
        options.encoding = "UTF-8"
    }

    // ------- JAR
    jar {
        archiveVersion = fileVersion
        // -- ONLY SHADOW: disable the normal jar
        if (onlyShadow) enabled = false
    }

    // ------- SHADOW JAR
    shadowJar {
        archiveVersion = fileVersion
        // -- RELOCATE InvUI: keeps our shaded copy away from other plugins' copies
        relocate("xyz.xenondevs.invui", "dev.pewienkot.upgradeTable.libs.invui")
        // -- ONLY SHADOW: remove the "-all" classifier
        if (onlyShadow) archiveClassifier = ""
    }

    // ------- BUILD
    build {
        dependsOn(shadowJar)

        // -- BUILD NUMERATION: increment number after a successful build
        if (numerationEnabled && numerationIncrement) {
            val file = propsFile
            val next = buildNumber + 1
            doLast {
                val text = file.readText()
                val regex = Regex("(?m)^buildNumeration\\.number\\s*=.*$")
                val line = "buildNumeration.number=$next"
                file.writeText(
                    if (regex.containsMatchIn(text)) text.replaceFirst(regex, line)
                    else text.trimEnd() + "\n" + line + "\n"
                )
            }
        }
    }

    // ------- SERVER
    runServer {
        minecraftVersion("26.3")
        jvmArgs("-Xms2G", "-Xmx2G", "-Dcom.mojang.eula.agree=true")
    }

    // ------- RESOURCES
    processResources {
        val props = mapOf("version" to version, "description" to project.description)
        filesMatching("paper-plugin.yml") {
            expand(props)
        }
    }
}