import java.util.zip.ZipFile

plugins {
    java
}

group = "com.fadedmods.fadeddepths"
version = "1.1.2"

val loaderApiJar = providers.environmentVariable("FJL_API_JAR")
    .orElse("C:/Users/Luis/OneDrive/Desktop/Faded's Java Loader/loader-api/build/libs/loader-api-0.5.3.jar")
val loaderAgentJar = providers.environmentVariable("FJL_AGENT_JAR")
    .orElse("C:/Users/Luis/OneDrive/Desktop/Faded's Java Loader/release/FadedJavaLoader-Agent-0.5.3.jar")
val pzGameJar = providers.environmentVariable("PZ_GAME_JAR")
    .orElse("E:/SteamLibrary/steamapps/common/ProjectZomboid/projectzomboid.jar")

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/") {
        content { includeGroup("net.fabricmc") }
    }
}

dependencies {
    compileOnly(files(loaderApiJar))
    compileOnly(files(loaderAgentJar))
    compileOnly(files(pzGameJar))
    compileOnly("net.fabricmc:sponge-mixin:0.17.3+mixin.0.8.7")
    testCompileOnly(files(loaderApiJar))
    testCompileOnly(files(loaderAgentJar))
    testCompileOnly(files(pzGameJar))
    testRuntimeOnly(files(loaderApiJar))
    testRuntimeOnly(files(loaderAgentJar))
    testRuntimeOnly(files(pzGameJar))
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(25)
    options.encoding = "UTF-8"
}

tasks.test {
    failOnNoDiscoveredTests = false
}

tasks.jar {
    archiveFileName.set("FadedDepths-${project.version}.jar")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.register<JavaExec>("depthsSelfTest") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.fadedmods.fadeddepths.DepthsSelfTest")
}

tasks.register<JavaExec>("pzTargetAudit") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.fadedmods.fadeddepths.PzTargetAudit")
}

tasks.register<JavaExec>("undergroundSelfTest") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.fadedmods.fadeddepths.UndergroundSelfTest")
}

tasks.register("verifyNoBundledGameClasses") {
    dependsOn("jar")
    doLast {
        val jarFile = tasks.named<Jar>("jar").get().archiveFile.get().asFile
        ZipFile(jarFile).use { zip ->
            val protectedPrefixes = listOf(
                "zombie/", "se/krka/", "org/spongepowered/", "org/objectweb/asm/",
                "org/lwjgl/", "org/lwjglx/", "com/fadedmods/fjl/"
            )
            val bad = zip.entries().asSequence()
                .map { it.name }
                .filter { name -> name.endsWith(".class") && protectedPrefixes.any(name::startsWith) }
                .toList()
            check(bad.isEmpty()) { "Bundled protected runtime classes: $bad" }
            check(zip.getEntry("fadeddepths/underground-entrances.csv") != null) {
                "Packaged underground entrance catalog missing (resource paths are case-sensitive)"
            }
        }
    }
}

tasks.register<Copy>("installPlugin") {
    dependsOn(tasks.jar, "depthsSelfTest", "undergroundSelfTest", "pzTargetAudit", "verifyNoBundledGameClasses")
    doFirst {
        delete(fileTree(layout.projectDirectory.dir("../42/java")) {
            include("FadedDepths-*.jar")
        })
    }
    from(tasks.jar)
    into(layout.projectDirectory.dir("../42/java"))
}

tasks.named("build") {
    dependsOn("depthsSelfTest", "undergroundSelfTest", "pzTargetAudit", "verifyNoBundledGameClasses")
}
