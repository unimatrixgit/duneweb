plugins { java }
group = "com.dunerealms"
version = "2.1.0"
repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.opencollab.dev/main/")
}
dependencies {
    compileOnly(files("../JarvisConnector/build/libs/jarvistranslator.jar"))
    testImplementation(files("../JarvisConnector/build/libs/jarvistranslator.jar"))
    testImplementation("io.papermc.paper:paper-api:1.21.8-R0.1-SNAPSHOT")
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    compileOnly("io.papermc.paper:paper-api:1.21.8-R0.1-SNAPSHOT")
    compileOnly("org.geysermc.floodgate:api:2.2.5-SNAPSHOT")
}
java { toolchain.languageVersion.set(JavaLanguageVersion.of(21)) }
sourceSets.main { java.srcDir("../gui-common/src/main/java/com/dunerealms") }
tasks.withType<JavaCompile> { options.encoding = "UTF-8" }
tasks.jar { archiveFileName.set("DuneMenus.jar") }
tasks.processResources {
    filesMatching("plugin.yml") { expand("version" to project.version) }
    from("../website/web/assets/dunerealms-season-logo-v2.png") { into("mcgui") }
    from("../DuneLobby/artwork/exchange.png") { into("mcgui/native") }
    from("../website/web/assets/seals") {
        include("house-aerdrecht-v1.png", "house-harkveen-v1.png", "house-korenholt-v1.png", "house-oordwijk-v1.png", "house-vrijduin-v1.png")
        into("mcgui/native")
    }
    from("../website/web/assets/gui") {
        include("mentat-atreides-v1.png", "mentat-harkonnen-v1.png", "mentat-corrino-v1.png", "mentat-ordos-v1.png", "mentat-fremen-v1.png")
        into("mcgui/native")
    }
}

tasks.test { useJUnitPlatform() }
