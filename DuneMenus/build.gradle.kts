plugins { java }
group = "com.dunerealms"
version = "2.0.0"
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
sourceSets.main { java.srcDir("../gui-common/src/main/java/com/dunerealms/npc") }
tasks.withType<JavaCompile> { options.encoding = "UTF-8" }
tasks.jar { archiveFileName.set("DuneMenus.jar") }
tasks.processResources { filesMatching("plugin.yml") { expand("version" to project.version) } }

tasks.test { useJUnitPlatform() }
