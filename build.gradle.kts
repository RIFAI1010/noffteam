plugins {
    java
}

group = "id.noffteam"
version = "2.0.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.4.build.60-alpha")
    testImplementation("junit:junit:4.13.2")
    testRuntimeOnly("org.xerial:sqlite-jdbc:3.53.4.0")
}

tasks.jar {
    archiveBaseName.set("noffteam")
    archiveVersion.set("2.0.0")
}
