plugins {
    application
    jacoco
    checkstyle
    id("com.gradleup.shadow") version "8.3.11"
}

group = "hexlet.code"
version = "1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

application {
    mainClass.set("hexlet.code.App")
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("io.javalin:javalin:7.3.0")
    implementation("io.javalin:javalin-rendering-jte:7.3.0")
    implementation("gg.jte:jte:3.2.5")
    implementation("org.slf4j:slf4j-simple:2.0.17")
    implementation("com.zaxxer:HikariCP:7.1.0")
    implementation("com.konghq:unirest-java:3.14.5")
    implementation("org.jsoup:jsoup:1.24.1")
    runtimeOnly("com.h2database:h2:2.6.260")
    runtimeOnly("org.postgresql:postgresql:42.7.15")

    testImplementation("io.javalin:javalin-testtools:7.3.0")
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.12.2")
}

tasks.test {
    useJUnitPlatform()
    environment("JDBC_DATABASE_URL", "jdbc:h2:mem:gradle-test-guard;DB_CLOSE_DELAY=-1")
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        html.required.set(true)
        xml.required.set(true)
        csv.required.set(true)
    }
}

jacoco {
    toolVersion = "0.8.14"
}

checkstyle {
    toolVersion = "14.5.0"
}
