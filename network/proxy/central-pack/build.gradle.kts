plugins { java }
group = "com.dunerealms"
version = "1.0.0"

repositories {
 mavenCentral()
 maven("https://repo.papermc.io/repository/maven-public/")
}
dependencies {
 compileOnly("com.velocitypowered:velocity-api:3.4.0-SNAPSHOT")
 annotationProcessor("com.velocitypowered:velocity-api:3.4.0-SNAPSHOT")
 testImplementation("com.velocitypowered:velocity-api:3.4.0-SNAPSHOT")
 testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
 testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
java { toolchain.languageVersion.set(JavaLanguageVersion.of(21)) }
tasks.withType<JavaCompile> { options.encoding = "UTF-8" }

tasks.test { useJUnitPlatform() }
