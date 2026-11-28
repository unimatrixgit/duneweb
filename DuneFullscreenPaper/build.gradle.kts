plugins {
    java
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.23"
}

dependencies {
    paperweight.paperDevBundle("26.2.build.135-stable")
    compileOnly(files("../DuneRealmsGUI/build/libs/DunerealmsGUI.jar"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

repositories { mavenCentral() }
// Teardown tests exercise the provider's lifecycle without bootstrapping a Paper server.
configurations.testRuntimeClasspath {
    exclude(group = "io.papermc.paper", module = "dev-bundle")
}
tasks.test { useJUnitPlatform() }

java { toolchain.languageVersion.set(JavaLanguageVersion.of(25)) }
tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
tasks.jar { archiveFileName.set("DuneFullscreenPaper.jar") }
