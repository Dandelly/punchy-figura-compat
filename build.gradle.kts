plugins {
    id("java-library")
    id("net.neoforged.moddev") version "2.0.149"
}

val modId = "punchy_figura_compat"
version = property("mod_version") as String
group = "punchyfiguracompat"

base {
    archivesName = "punchy-figura-compat-neoforge-1.21.1"
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

neoForge {
    version = "21.1.268"

    runs {
        create("client") {
            client()
        }
    }

    mods {
        create(modId) {
            sourceSet(sourceSets.main.get())
        }
    }
}

tasks.jar {
    from("LICENSE") { rename { "LICENSE_punchy_figura_compat" } }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 21
}

tasks.processResources {
    val props = mapOf(
        "version" to project.version,
        "authors" to project.property("mod_authors"),
        "url" to project.property("mod_url"),
        "issues" to project.property("mod_issues"),
        "figura_range" to project.property("figura_range"),
        "punchy_range" to project.property("punchy_range"),
    )
    inputs.properties(props)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand(props)
    }
}
