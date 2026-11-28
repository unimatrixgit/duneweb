plugins { java }
group = "com.dunerealms"
version = "1.1.31"
repositories { mavenCentral(); maven("https://repo.papermc.io/repository/maven-public/"); maven("https://repo.opencollab.dev/main/") }
dependencies {
 compileOnly("io.papermc.paper:paper-api:1.21.8-R0.1-SNAPSHOT")
 compileOnly("org.geysermc.floodgate:api:2.2.5-SNAPSHOT")
 testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
 testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
java { toolchain.languageVersion.set(JavaLanguageVersion.of(21)) }
sourceSets.main { java.srcDir("../gui-common/src/main/java/com/dunerealms/npc") }
tasks.withType<JavaCompile> { options.encoding = "UTF-8" }
tasks.test { useJUnitPlatform() }
tasks.jar { archiveFileName.set("DunerealmsGUI.jar") }

tasks.processResources {
 from(rootProject.file("../website/web/assets/dunerealms-season-logo-v2.png")) {
  into("mcgui")
 }
 from(rootProject.file("../DuneLobby/artwork/exchange.png")) {
  into("mcgui/native")
 }
 from(rootProject.file("../website/web/assets/seals")) {
  include("house-aerdrecht-v1.png", "house-harkveen-v1.png", "house-korenholt-v1.png", "house-oordwijk-v1.png", "house-vrijduin-v1.png")
  into("mcgui/native")
 }
 from(rootProject.file("../website/web/assets/gui")) {
  include("mentat-atreides-v1.png", "mentat-harkonnen-v1.png", "mentat-corrino-v1.png", "mentat-ordos-v1.png", "mentat-fremen-v1.png")
  into("mcgui/native")
 }
}
