# Kotlin GLFW

![GitHub Actions Workflow Status](https://img.shields.io/github/actions/workflow/status/KotlinOpenFoundation/kotlin-glfw/build.yaml)
![GitHub License](https://img.shields.io/github/license/KotlinOpenFoundation/kotlin-glfw)


Kotlin Native bindings for [GLFW](https://www.glfw.org) - an open‑source, 
multi‑platform library for creating windows, contexts,
and managing input for OpenGL, OpenGL ES, and Vulkan on desktop platforms.

This project provides type-safe Kotlin/Native bindings that map closely to the GLFW API,
so you can write Kotlin-first native applications for Windows, macOS, and Linux platforms.

## Features

- Kotlin Multiplatform Native targets:
    - Windows MinGW (x64)
    - macOS (arm64)
    - Linux (x64, arm64)
- Multiple levels of abstraction for all types of use:
    - 1:1 bindings to the GLFW C API for minimal overhead, maximum flexibility, and control
    - Thin low-level type-safe wrapper
    - Kotlin-first API on top of the wrapper
- Ready for OpenGL, OpenGL ES, and Vulkan context creation

## Modules

- `kof-geometry` - GLFW-independent geometry value types (vectors, bounds) used by the wrapper
- `kof-glfw-interop` - C bindings that allow calling GLFW functions from Kotlin/Native directly
- `kof-glfw-wrapper` - type-safe Kotlin/Native wrapper around the C bindings that maps closely to the GLFW API
- `kof-glfw-kotlin` (planned) - library using GLFW API that provides a more Kotlin-friendly API on top of the wrapper

## Getting started

### 1) Add the dependency

Use Gradle Kotlin DSL. Replace VERSION with the version to use.

```kotlin
// build.gradle.kts (consumer project) 
plugins {
  kotlin("multiplatform") version "2.5.20-Beta1"
}

kotlin {
  listOf(mingwX64(), macosArm64(), linuxX64(), linuxArm64()).forEach { target ->
    target.binaries.executable()
  }

  sourceSets {
    commonMain.dependencies {
      implementation("io.github.kotlinopenfoundation:kof-glfw-wrapper:VERSION")
    }
  }
}

repositories {
  mavenCentral()
  maven {
    url = uri("https://maven.pkg.github.com/kotlinopenfoundation/kof-glfw")
    // GitHub Packages requires a token with the read:packages scope also for public packages
    credentials {
      username = providers.gradleProperty("gpr.user").get()
      password = providers.gradleProperty("gpr.key").get()
    }
  }
}
```

The libraries are built with Kotlin 2.5.20-Beta1, and older Kotlin compilers may not be able to use them.

If you only target a subset of platforms, keep only the relevant targets.

Every push to `main` publishes a snapshot, e.g. `0.1.0-SNAPSHOT`, from the same repository.
Snapshots change without notice.
Gradle caches them for 24 hours; run it with `--refresh-dependencies` to get the latest one.

### 2) Basic usage example

Below is a minimal example showing the typical GLFW lifecycle:

1) initialize
2) create a window
3) run a loop
4) then clean up

The functions of the wrapper are named like the GLFW C functions.

```kotlin
// src/nativeMain/kotlin/Main.kt
import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.*

fun main() {
  glfwInit()
  try {
    val window = glfwCreateWindow(IntVector2(800, 600), "Hello World")
    glfwMakeContextCurrent(window)
    glfwSwapInterval(1)
    // Initialize here
    while (!glfwWindowShouldClose(window)) {
      // Render here
      glfwSwapBuffers(window)
      glfwPollEvents()
    }
  } finally {
    glfwTerminate()
  }
}
```

Notes:
- You can register callbacks for input, resize, etc. via the corresponding GLFW-style functions
  (e.g., set key callback, framebuffer size callback).
- To use Vulkan, create a Vulkan instance with required extensions from GLFW and proceed as usual.

## Platform specifics and prerequisites

- Windows (MinGW x64): Requires a Mingw toolchain on the build machine
  (the build uses the platform toolchain configured for Kotlin/Native).
- macOS (arm64): Ensure Xcode command line tools are installed.
  OpenGL availability varies by macOS version; Vulkan requires MoltenVK.
- Linux (x64/arm64): Building GLFW from source may require development packages. 
  If you build from source, install common dependencies such as:
    - For X11: xorg-dev, libx11-dev, libxrandr-dev, libxi-dev, libxcursor-dev, libxinerama-dev
    - For Wayland: wayland-protocols, libwayland-dev, libxkbcommon-dev
    - Package names vary by distro.

GLFW is linked statically: the library is embedded in the published klibs,
so applications don't need GLFW installed or shipped next to them.
On Linux, the X11 and Wayland system libraries are loaded by GLFW at runtime.

## Samples

- Minimal window creation (WIP)
- Input and callbacks (TODO)
- OpenGL rendering loop (TODO)
- Vulkan surface creation (TODO)

Check the samples directory if provided, or see the basic usage section to start.

## Building from source

The project is built with [Kotlin Toolchain](https://kotlin-toolchain.org/) (Alpha).
The `./kotlin` (macOS/Linux) and `kotlin.bat` (Windows) wrapper scripts download the pinned toolchain version,
so nothing needs to be installed upfront.

The project is described by `project.yaml` and a `module.yaml` per module.
The GLFW static library is provided by the local `plugins/glfw-natives` plugin into `build/deps/glfw`:
pre-built releases are downloaded for Windows and macOS, and GLFW is compiled from source via CMake
for the host architecture on Linux.

Build and test the platforms of your host (test binaries of other platforms cannot be linked there):

```bash
# Linux (use linuxArm64 on arm64 hosts)
./kotlin build -p linuxX64
./kotlin test

# macOS
./kotlin build -p macosArm64
./kotlin test

# Windows
kotlin.bat build -p mingwX64
kotlin.bat test
```

Publishing to GitHub Packages reads the credentials from a git-ignored `local.properties` file
in the project root (`gpr.user` and `gpr.key` properties):

```bash
./kotlin publish GitHubPackages
```

Publishing has to run on macOS, the only host that can build the libraries for all platforms.
The GLFW static libraries for Linux can only be built on Linux, so put them into `build/deps/glfw/linux/lib-x64`
and `build/deps/glfw/linux/lib-arm64` first (the CI publish job takes them from the Linux build jobs).
To try a publication locally, use `./kotlin publish mavenLocal`.

The version of all modules is set in `templates/published-library.module-template.yaml`.
CI derives it from the latest `vX.Y.Z` git tag with `.github/scripts/set-version-from-git.sh`:
pushes to `main` publish `X.Y.(Z+1)-SNAPSHOT` (`0.1.0-SNAPSHOT` while there is no tag).
To release `X.Y.Z`, publish a GitHub release with the tag `vX.Y.Z`.

## Troubleshooting

- Linker errors on Linux: Ensure X11/Wayland dev packages are installed if building GLFW locally.
- Undefined OpenGL symbols: Remember to load function pointers for OpenGL if required by your GL binding/loader.
- macOS context/profile issues: Ensure you request a compatible OpenGL core profile and forward compatibility hints as needed.
- Vulkan instance creation fails: Query required instance extensions via GLFW and enable them.

## Versioning

Follows semantic versioning where possible.
Versions may track upstream GLFW releases and Kotlin versions as needed.

## Contributing

Contributions are welcome.
Please run the full build and tests locally before submitting PRs.
See [CONTRIBUTING.md](CONTRIBUTING.md) for more details.

### AI-Generated Code Disclaimer

This project allows contributions authored with the aid of AI coding assistants to help with development.

The following rules apply:
- **All AI-generated code must be carefully reviewed by a human developer before being submitted.**
- AI-generated output MUST NOT be committed or merged without human review and approval.
- AI gents MUST NOT push code, create PRs, or merge branches without explicit human approval.
- AI-generated code HAVE TO meet the same quality, security, and testing standards as human-written code.
- AI-generated output SHALL NOT be used as the primary design decision parameter.

See [CONTRIBUTING.md](CONTRIBUTING.md) for full guidelines.

## License

This project is distributed under the MIT license. 
See the [LICENSE](LICENSE) file for details.
