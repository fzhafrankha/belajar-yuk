plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.exp4j)
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}
