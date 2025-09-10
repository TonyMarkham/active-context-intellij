plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "1.9.24"
    id("org.jetbrains.intellij") version "1.17.3"
}

group = "com.onlineentity"
version = "1.0.0"

repositories {
    mavenCentral()
}

// Configure Gradle IntelliJ Plugin
// Read more: https://plugins.jetbrains.com/docs/intellij/tools-gradle-intellij-plugin.html
intellij {
    version.set("2024.3")
    type.set("IC") // Target IDE Platform - Community Edition
    
    plugins.set(listOf(/* Plugin Dependencies */))
    
    // Disable instrumentation to avoid JDK path issues
    instrumentCode.set(false)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

dependencies {
    implementation("com.google.code.gson:gson:2.10.1")
    testImplementation("junit:junit:4.13.2")
}

tasks {
    // Set the JVM compatibility versions
    withType<JavaCompile> {
        sourceCompatibility = "17"
        targetCompatibility = "17"
    }
    
    withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
        kotlinOptions.jvmTarget = "17"
    }

    patchPluginXml {
        sinceBuild.set("243")  // Support from 2024.3 (matches our platform version)
        untilBuild.set("259.*") // Support up to 2025.9.x (covers all current 2025 versions including your RustRover 252.x)
        changeNotes.set("""
            <ul>
              <li>Initial release (1.0.0)</li>
              <li>REST API: GET /context returns filePath and selectedText</li>
              <li>Tools → Active Context: Restart Server, Scan Available Ports, Open Settings</li>
              <li>Real-time port validation: reserved/privileged/in-use detection with process details</li>
              <li>Cross-platform process detection (Windows/Linux/macOS)</li>
              <li>Improved UX: copyable error messages and detailed notifications</li>
            </ul>
        """.trimIndent())
    }

    signPlugin {
        certificateChain.set(System.getenv("CERTIFICATE_CHAIN"))
        privateKey.set(System.getenv("PRIVATE_KEY"))
        password.set(System.getenv("PRIVATE_KEY_PASSWORD"))
    }

    publishPlugin {
        token.set(System.getenv("PUBLISH_TOKEN"))
    }
}
