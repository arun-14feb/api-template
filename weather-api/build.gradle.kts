plugins {
    kotlin("jvm") version "2.2.0"
}

group = "com.spond.weather"
version = "1.0"

repositories {
    mavenCentral()
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(17)
}