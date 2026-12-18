plugins {
    id("java")
    kotlin("jvm")
    id("org.graalvm.buildtools.native") version "1.1.1"
    application
}

group = "me.cezar"
version = "1.0"

val lwjglVersion = "3.3.6"

repositories {
    mavenCentral()
}

dependencies {
    implementation(platform("org.lwjgl:lwjgl-bom:$lwjglVersion"))

    implementation("org.lwjgl:lwjgl")
    implementation("org.lwjgl:lwjgl-glfw")
    implementation("org.lwjgl:lwjgl-nanovg")
    implementation("org.lwjgl:lwjgl-opengl")

    val nativePlatforms = listOf("natives-windows", "natives-linux", "natives-macos", "natives-macos-arm64")
    for (natives in nativePlatforms) {
        runtimeOnly("org.lwjgl:lwjgl:$lwjglVersion:$natives")
        runtimeOnly("org.lwjgl:lwjgl-glfw:$lwjglVersion:$natives")
        runtimeOnly("org.lwjgl:lwjgl-nanovg:$lwjglVersion:$natives")
        runtimeOnly("org.lwjgl:lwjgl-opengl:$lwjglVersion:$natives")
    }
}

kotlin {
    jvmToolchain(25)
}

application {
    mainClass.set("me.cezar.Main")
}

graalvmNative {
    binaries {
        named("main") {
            imageName.set("DDSpie")
            mainClass.set("me.cezar.Main")

            buildArgs.addAll(
                "--no-fallback",
                "-H:+UnlockExperimentalVMOptions",
                "-H:NativeLinkerOption=/SUBSYSTEM:WINDOWS",
                "-H:NativeLinkerOption=/ENTRY:mainCRTStartup",
                "-H:IncludeResources=.*\\.dll$",
                "-H:IncludeResources=.*\\.so$",
                "-H:IncludeResources=.*\\.dylib$",
                "-H:IncludeResources=.*\\.dll\\.sha1$",
                "-H:IncludeResources=.*\\.so\\.sha1$",
                "-H:IncludeResources=.*\\.dylib\\.sha1$",
                "-H:IncludeResources=shader/.*",
                "-H:IncludeResources=font/.*",
                "--initialize-at-run-time=org.lwjgl",
                "-march=compatibility",
                "--enable-native-access=ALL-UNNAMED",
                "-Dsun.misc.unsafe.memory.access=allow",
                "-Os",
                "-H:+StripDebugInfo",
                "-H:-DeleteLocalSymbols"
            )
        }
    }
    toolchainDetection.set(true)
}