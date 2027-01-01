# Kotlin GLFW

[![Build](https://github.com/KotlinOpenFoundation/kof-glfw/actions/workflows/build.yaml/badge.svg?branch=main)](https://github.com/KotlinOpenFoundation/kof-glfw/actions/workflows/build.yaml?query=branch%3Amain)
[![Minimum test coverage](https://img.shields.io/badge/dynamic/regex?url=https%3A%2F%2Fraw.githubusercontent.com%2FKotlinOpenFoundation%2Fkof-glfw%2Fmain%2F.github%2Fscripts%2Fmeasure-coverage.sh&search=minimum_coverage%3D%28%5B0-9%5D%2B%29&replace=%E2%89%A5%20%241%20%25&label=coverage&color=brightgreen)](.github/scripts/measure-coverage.sh)
[![Kotlin version](https://img.shields.io/badge/dynamic/yaml?url=https%3A%2F%2Fraw.githubusercontent.com%2FKotlinOpenFoundation%2Fkof-glfw%2Fmain%2Ftemplates%2Fpublished-library.module-template.yaml&query=%24.settings.kotlin.version&label=Kotlin&logo=kotlin&color=7F52FF)](https://kotlinlang.org)
[![GLFW version](https://img.shields.io/badge/dynamic/yaml?url=https%3A%2F%2Fraw.githubusercontent.com%2FKotlinOpenFoundation%2Fkof-glfw%2Fmain%2Fkof-glfw-interop%2Fmodule.yaml&query=%24.plugins.glfw-natives.version&label=GLFW&color=orange)](https://www.glfw.org)
[![License](https://img.shields.io/github/license/KotlinOpenFoundation/kof-glfw)](LICENSE)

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
- `kof-glfw-vulkan-wrapper` - wrapper of the GLFW functions using Vulkan types,
  which come from the wrapper of [kof-vulkan](https://github.com/KotlinOpenFoundation/kof-vulkan),
  e.g. for creating a Vulkan surface of a window
- `kof-glfw` (in development, see the [design](docs/kotlin-api-design.md)) - Kotlin-first API on top of the wrapper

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
- To use Vulkan, see below.

### 3) Using Vulkan

Add the dependency `io.github.kotlinopenfoundation:kof-glfw-vulkan-wrapper:VERSION`,
which includes `kof-glfw-wrapper` and the Vulkan wrapper `kof-vulkan-swapchain-wrapper`.
The Vulkan wrapper is published by a separate project, so add its repository too:

```kotlin
repositories {
  maven {
    url = uri("https://maven.pkg.github.com/kotlinopenfoundation/kof-vulkan")
    credentials {
      username = providers.gradleProperty("gpr.user").get()
      password = providers.gradleProperty("gpr.key").get()
    }
  }
}
```

GLFW loads the Vulkan loader at runtime, so applications don't link it.
Create the instance with the same loader and the extensions GLFW requires,
and the window without a client API:

```kotlin
import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.vulkan.wrapper.*
import io.github.kotlinopenfoundation.glfw.wrapper.*
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import io.github.kotlinopenfoundation.vulkan.wrapper.VulkanNativeInterop
import io.github.kotlinopenfoundation.vulkan.wrapper.functions.*
import io.github.kotlinopenfoundation.vulkan.wrapper.loader.VulkanLoader
import io.github.kotlinopenfoundation.vulkan.wrapper.structs.VulkanInstanceCreateInfo
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.reinterpret

fun main() {
  glfwInit()
  try {
    val createInfo = VulkanInstanceCreateInfo(enabledExtensionNames = glfwGetRequiredInstanceExtensions())
    val instance = vkCreateInstance(loaderOfGlfw(), createInfo)

    glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.NoApi)
    val window = glfwCreateWindow(IntVector2(800, 600), "Hello Vulkan")
    val surface = glfwCreateWindowSurface(instance, window)

    // Create a device and a swapchain for the surface, and render here

    vkDestroySurfaceKHR(instance, surface)
    glfwDestroyWindow(window)
    vkDestroyInstance(instance)
  } finally {
    glfwTerminate()
  }
}

@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class, VulkanNativeInterop::class)
fun loaderOfGlfw(): VulkanLoader {
  val getInstanceProcAddr = checkNotNull(glfwGetInstanceProcAddress(null, "vkGetInstanceProcAddr")) {
    "vkGetInstanceProcAddr is not available"
  }
  return VulkanLoader(getInstanceProcAddr.reinterpret())
}
```

Destroy the surface first, then the window and the instance, and only then call `glfwTerminate()`,
which may unload the Vulkan loader.

On macOS, MoltenVK is listed as a physical device only if the instance is also created
with the extension `VK_KHR_PORTABILITY_ENUMERATION_EXTENSION_NAME`
and the flag `VulkanInstanceCreateFlags.EnumeratePortability`.

### 4) Accessing the native window

The functions of the [native access](https://www.glfw.org/docs/3.4/group__native.html) group
return the objects of the operating system behind a window, e.g. for creating a rendering surface with another library.
Except for the ones only using strings,
they require opting in to `GlfwNativeInterop`, and to `kotlinx.cinterop.ExperimentalForeignApi` if they return pointers.
Most of them are available only in code for their platform:

- Windows: `glfwGetWin32Window`, `glfwGetWGLContext`, ...
- macOS: `glfwGetCocoaWindow`, `glfwGetCocoaView`, `glfwGetNSGLContext`, ...
- Linux: `glfwGetX11Window`, `glfwGetX11Display`, `glfwGetWaylandWindow`, `glfwGetWaylandDisplay`, ...
- all platforms: the functions for EGL and OSMesa, e.g. `glfwGetEGLContext`

On Linux, GLFW selects X11 or Wayland at runtime.
Check `glfwGetPlatform()` first, as the functions of the other one throw a `PlatformUnavailableGlfwException`.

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

The samples in `samples/kof-glfw-samples` use the Kotlin-first API:

- `input` prints the keys, text, mouse input and dropped files of a window
- `opengl` draws a triangle with OpenGL 3.3, also while the window is resized

Run one by its name, after preparing the project as described below:

```bash
# Linux and macOS
./kotlin run -- opengl

# Windows
kotlin.bat run -- opengl
```

## Building from source

The project is built with [Kotlin Toolchain](https://kotlin-toolchain.org/) (Alpha).
The `./kotlin` (macOS/Linux) and `kotlin.bat` (Windows) wrapper scripts download the pinned toolchain version,
so nothing needs to be installed upfront.

The project is described by `project.yaml` and a `module.yaml` per module.
The GLFW static library is provided by the local `plugins/glfw-natives` plugin into `build/deps/glfw`:
pre-built releases are downloaded for Windows and macOS, and GLFW is compiled from source via CMake
for the host architecture on Linux.

The Vulkan bindings and their wrapper are resolved from the GitHub Packages of `kof-vulkan`,
which require a token (classic) with the `read:packages` scope although the packages are public.
Put it into a git-ignored `local.properties` file in the project root;
without this file, no `kotlin` command can read the project:

```properties
gpr.user=<GitHub user name>
gpr.key=<token>
```

To keep the token in your home directory instead, put these properties into `~/.gradle/gradle.properties`,
where Gradle projects find them too, and link the file into the project root.
The link is needed as Kotlin Toolchain reads the credentials of a repository from a single file
and does not expand `~` or environment variables:

```bash
# Linux and macOS
ln -s ~/.gradle/gradle.properties local.properties

# Windows (cmd), a hard link as symbolic links need administrator rights or the developer mode
mklink /H local.properties "%USERPROFILE%\.gradle\gradle.properties"
```

A hard link only works on the same drive.
Some editors replace the file when saving, which detaches a hard link:
if a renewed token is not picked up, delete `local.properties` and link it again.

The container of `compose.yaml` sees only the project directory, so a symbolic link does not work there:
use a real `local.properties` file to build with `docker compose`.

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

Check the code quality with [detekt](https://detekt.dev) (configured in `detekt.yml`), as CI does:

```bash
./kotlin check detekt
```

The files `api/*.klib.api` list the public ABI of the library modules, and CI fails if it differs from them.
The declarations available only on macOS are not listed.
After an intended change of the API, update and commit them
(on Windows in Git Bash, not with the `bash` command of WSL):

```bash
bash .github/scripts/check-abi.sh --update
```

CI also measures the test coverage with [kcov](https://github.com/SimonKagstrom/kcov) on Linux x64,
and fails below the minimum set in `.github/scripts/measure-coverage.sh`.
The container of `compose.yaml` runs the same measurement on every OS
and writes the report to `build/coverage/merged/index.html`:

```bash
docker compose run --build --rm linux-kotlin \
  bash -c "./kotlin build -p linuxX64 && bash .github/scripts/measure-coverage.sh"
```

The tests creating a surface with a real Vulkan driver are skipped on machines without a driver.
Set the environment variable `KOF_REQUIRE_VULKAN` to let them fail instead if no driver is found, as CI does.
On macOS install the driver with `brew install vulkan-loader molten-vk`.
Likewise, the test with OSMesa is skipped without this library, unless `KOF_REQUIRE_OSMESA` is set, as in CI on Linux.

Publishing to GitHub Packages uses the same credentials, whose token then also needs the `write:packages` scope:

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
CI refuses a release while `libs.versions.toml` contains a `-SNAPSHOT` version; snapshots may depend on snapshots.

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
