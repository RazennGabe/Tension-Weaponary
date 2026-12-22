import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    id("net.neoforged.moddev") version "2.0.151"
}

version = "${sc.properties["mod.version"]}+${sc.current.version}-neoforge"
group = sc.properties["mod.group"]
base.archivesName = sc.properties["mod.id"]

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    else -> JavaVersion.VERSION_21
}

sourceSets.main { resources.srcDir(rootProject.file("src/generated/${sc.current.version}")) }
// Before 1.21.4 there is no item model generator; it ships the 1.21.4 models and item definitions, which
// LegacyItemModels draws at runtime
if (sc.current.parsed < "1.21.4") {
    tasks.processResources { from(rootProject.file("src/generated/1.21.4")) { include("assets/**") } }
}

neoForge {
    version = sc.properties["deps.neo_loader"]

    mods {
        register(sc.properties["mod.id"]) {
            sourceSet(sourceSets.main.get())
        }
    }

    runs {
        register("client") {
            gameDirectory = rootProject.file("run")
            client()
            // e.g. -PclientArgs="--quickPlaySingleplayer test" (MDG runs have no --args)
            providers.gradleProperty("clientArgs").orNull?.let { programArguments.addAll(it.split(' ')) }
        }
        register("server") {
            gameDirectory = rootProject.file("run")
            server()
            programArgument("--nogui")
        }
    }
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava
    toolchain.languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion)
}

tasks {
    withType<JavaCompile>().configureEach { options.compilerArgs.addAll(listOf("-Xmaxerrs", "5000")) }

    processResources {
        val props = mapOf(
            "id" to sc.properties["mod.id"],
            "name" to sc.properties["mod.name"],
            "version" to version.toString(),
            "minecraft" to sc.properties["mod.mc_compat"],
            // The oldest NeoForge the node runs on: deps.neo_min where a node covers several Minecraft releases
            "neoforge" to "[${sc.properties.getOrNull("deps.neo_min") ?: sc.properties["deps.neo_loader"].substringBeforeLast('.')},)",
            // NeoForge for 26.x renamed logoFile; the icon is square, so it is an iconFile there
            "icon_key" to if (sc.current.parsed >= "26.1") "iconFile" else "logoFile",
        )
        inputs.properties(props)
        filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }
        exclude("fabric.mod.json")
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    // Lets the server console (and CI's "stop") reach the game
    withType<JavaExec>().configureEach { standardInput = System.`in` }

    withType<Jar> {
        from(rootProject.file("LICENSE")) { rename { "${it}_arbalests" } }
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds the mod jar and copies it to the root `build/libs/`"
        from(jar.flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.dir("libs"))
    }
}
