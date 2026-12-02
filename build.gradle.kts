plugins {
    kotlin("jvm") version "2.5.0"
    application
}

group = "jd.mg.ships"
version = "1.0.0"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    jvmToolchain(25)
}

application {
    mainClass = "jd.mg.ships.MainKt"
}

tasks.test {
    useJUnitPlatform()
}

tasks.register<JavaExec>("simulate") {
    group = "application"
    description = "Plays many games without logs and prints statistics."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "jd.mg.ships.sim.SimulateMainKt"
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(25) }
}

tasks.register<JavaExec>("validateLog") {
    group = "verification"
    description = "Checks a game log against the tournament format: ./gradlew validateLog --args=\"<file>\""
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "jd.mg.ships.log.GameLogValidatorKt"
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(25) }
}
