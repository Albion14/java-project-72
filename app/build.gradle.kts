plugins {
    application
    jacoco
    checkstyle
    id("com.diffplug.spotless") version "6.25.0"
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

val npmCommand = if (System.getProperty("os.name").startsWith("Windows")) {
    listOf("cmd", "/c", "npm.cmd")
} else {
    listOf("npm")
}

val npmCi by tasks.registering(Exec::class) {
    commandLine(npmCommand + "ci")
    inputs.files("package.json", "package-lock.json")
    outputs.dir("node_modules")
}

val buildCss by tasks.registering(Exec::class) {
    dependsOn(npmCi)
    commandLine(npmCommand + listOf("run", "build:css"))
    inputs.dir("assets/css")
    inputs.dir("src/main/resources/templates")
    outputs.file("src/main/resources/static/css/main.css")
}

tasks.processResources {
    dependsOn(buildCss)
}

dependencies {
    implementation("io.javalin:javalin:7.3.0")
    implementation("io.javalin:javalin-rendering-jte:7.3.0")
    implementation("gg.jte:jte:3.2.5")
    implementation("org.slf4j:slf4j-simple:2.0.17")
    implementation("com.zaxxer:HikariCP:7.1.0")
    implementation("com.konghq:unirest-java:3.14.5")
    implementation("org.jsoup:jsoup:1.24.1")
    compileOnly("org.projectlombok:lombok:1.18.42")
    annotationProcessor("org.projectlombok:lombok:1.18.42")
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

spotless {
    java {
        googleJavaFormat("1.24.0").aosp()
        importOrder()
        removeUnusedImports()
        endWithNewline()
    }
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.jacocoTestReport)
    violationRules {
        rule {
            limit {
                counter = "INSTRUCTION"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification)
}

checkstyle {
    toolVersion = "14.5.0"
}
