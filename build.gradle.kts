
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(ktorLibs.plugins.ktor)
    alias(libs.plugins.kotlin.serialization)
}

group = "com.exercise"
version = "1.0.0-SNAPSHOT"

application {
    mainClass = "io.ktor.server.netty.EngineMain"
}

kotlin {
    jvmToolchain(21)
}
dependencies {
    implementation(ktorLibs.serialization.kotlinx.json)
    implementation(ktorLibs.server.config.yaml)
    implementation(ktorLibs.server.contentNegotiation)
    implementation(ktorLibs.server.core)
    implementation(ktorLibs.server.netty)
    implementation(libs.logback.classic)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.ktor)
    implementation(libs.koin.logger.slf4j)
    implementation("com.couchbase.client:kotlin-client:3.12.0")

    testImplementation(kotlin("test"))
    testImplementation(ktorLibs.server.testHost)

    //junit5
    testImplementation(libs.coroutines.test)
    testImplementation(libs.junit.api)
    testRuntimeOnly(libs.junit.engine)

    // MockK & Koin Test
    testImplementation(libs.mockk)
    testImplementation(libs.koin.test.junit5)
}

tasks.withType<Test> {
    useJUnitPlatform()
}