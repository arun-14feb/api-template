plugins {
    kotlin("jvm")
    kotlin("plugin.serialization") version "1.9.10"
}

group = "com.spond"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

sourceSets {
    main {
        kotlin.srcDirs("src/main/kotlin")
    }
}

tasks.register<JavaExec>("runWeatherApp") {
    group = "application"
    description = "Run the Spond weather API server"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.spond.weather.api.MainKt")
}

dependencies {
    implementation("io.vertx:vertx-web:4.5.1")
    implementation("io.vertx:vertx-core:4.5.1")
    implementation("org.apache.httpcomponents.client5:httpclient5:5.2.1")
    implementation("io.lettuce:lettuce-core:6.3.0.RELEASE")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.0")
    implementation("ch.qos.logback:logback-classic:1.5.6")
    testImplementation("io.kotest:kotest-runner-junit5:5.7.2")
    testImplementation("io.kotest:kotest-assertions-core:5.7.2")
    testImplementation("io.vertx:vertx-junit5:4.5.1")

    testImplementation("org.testcontainers:testcontainers:1.19.3")
    testImplementation("org.testcontainers:junit-jupiter:1.19.3")
    testImplementation("io.mockk:mockk:1.13.10")

}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(17)
}
