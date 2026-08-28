plugins {
    id("java")
}

group = "com.transformlang"
version = "1.1.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    // Kho chua ProtocolLib
    maven("https://repo.dmulloy2.net/repository/public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
    // ProtocolLib - dung de doc/ghi de cac packet gui toi client (GUI, scoreboard, title,...)
    // Chi can thiet luc bien dich (compileOnly), luc chay se lay tu plugin ProtocolLib
    // da duoc cai san tren server (khai bao la softdepend trong plugin.yml).
    compileOnly("com.comphenix.protocol:ProtocolLib:5.3.0")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks.build {
    dependsOn("jar")
}

tasks.jar {
    archiveBaseName.set("TransformLanguage")
}
