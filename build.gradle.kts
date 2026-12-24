plugins {
    java
}

group = "id.noffteam"
version = "1.0.1"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.1-R0.1-SNAPSHOT")
    testImplementation("junit:junit:4.13.2")
    testRuntimeOnly("org.xerial:sqlite-jdbc:3.53.4.0")
}

tasks.jar {
    archiveBaseName.set("noffteam")
    archiveVersion.set("1.0.1")
}
