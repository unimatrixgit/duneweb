plugins {
    java
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.23"
}

dependencies {
    paperweight.paperDevBundle("26.2.build.135-stable")
    compileOnly(files("../DuneRealmsGUI/build/libs/DunerealmsGUI.jar"))
}

java { toolchain.languageVersion.set(JavaLanguageVersion.of(25)) }
tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
tasks.jar { archiveFileName.set("DuneFullscreenPaper.jar") }
