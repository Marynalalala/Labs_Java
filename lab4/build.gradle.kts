plugins {
    java
    application
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

application {
    mainClass = "ua.kpi.comsys.vthreads.PerformanceBenchmarkMain"
}

tasks.test {
    useJUnitPlatform()
}

// Параметри бенчмарку: .\gradlew :lab4:run -Prequests=1000 -Pwarmup=100 -Ppool=10
tasks.named<JavaExec>("run") {
    listOf("requests", "warmup", "pool").forEach { key ->
        findProperty(key)?.let { systemProperty("bench.$key", it.toString()) }
    }
}