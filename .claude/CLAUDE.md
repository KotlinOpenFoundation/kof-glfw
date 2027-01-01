# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Kotlin Multiplatform Native bindings for GLFW 3.4. Provides type-safe Kotlin/Native wrappers around the GLFW C library for windowing and input. Part of the Kotlin Open Foundation.

Three-tier API design:
1. **C interop** — 1:1 bindings to the GLFW C API
2. **Wrapper** — Thin type-safe wrapper around the C bindings
3. **Kotlin API** — Kotlin-first idiomatic API (in development)

## Build Commands

Built with [Kotlin Toolchain](https://kotlin-toolchain.org/) (Alpha, version pinned in the `kotlin`/`kotlin.bat` wrappers).

```bash
./kotlin build -p <platform> # Build for the host platform (mingwX64, linuxX64, linuxArm64, macosArm64); test binaries of other platforms cannot be linked
./kotlin test                # Run tests for the current platform
./kotlin check detekt        # Static analysis of all modules (configuration: detekt.yml)
bash .github/scripts/check-abi.sh --update # Update the public ABI files (api/*.klib.api) after changing the public API
```

On Windows use `kotlin.bat`.

GLFW is linked statically: the local `plugins/glfw-natives` plugin provides `libglfw3.a` in `build/deps/glfw` (pre-built for Windows/macOS, compiled from source via CMake on Linux for the host architecture) and the cinterop embeds it into the klibs. Libraries placed there upfront are kept (CI uses this for the patched macOS build and for publishing the Linux libraries from macOS).

## Architecture

### Module Structure

- **`kof-geometry`** — GLFW-independent geometry value types:
  `IntVector2`, `FloatVector2`, `DoubleVector2`, `Bounds`.
  - Package: `io.github.kotlinopenfoundation.geometry`.
- **`kof-glfw-interop`** — Low-level C interop bindings generated from `glfw.def`.
  - Package: `io.github.kotlinopenfoundation.glfw.cinterop`.
  - GLFW is provisioned by the `plugins/glfw-natives` plugin.
- **`kof-glfw-wrapper`** — Thin type-safe wrapper around C bindings.
  - Package: `io.github.kotlinopenfoundation.glfw.wrapper`.
  - Depends on `kof-glfw-interop` and `kof-geometry`.
- **`kof-glfw-vulkan-wrapper`** — Thin wrapper around the four GLFW functions using Vulkan types,
  and `glfwGetVulkanLoader`, which returns the loader of GLFW for the `kof-vulkan` wrapper.
  - Package: `io.github.kotlinopenfoundation.glfw.vulkan.wrapper`.
  - Depends on `kof-glfw-wrapper` and on two modules of the separate `kof-vulkan` project:
    `kof-vulkan-swapchain-wrapper` has the Vulkan handles,
    and `kof-vulkan-interop` the function pointers and the Vulkan allocator.
- **`kof-glfw`** — High-level idiomatic Kotlin API, designed in `docs/kotlin-api-design.md`.
  - In development: the design lists the implemented steps.
  - Package: `io.github.kotlinopenfoundation.glfw`.
  - Depends on `kof-glfw-wrapper`.
  - Calls restricted to the main thread go through `MainThreadCalls`,
    which checks the thread and defers destroying objects released in a callback until the call returns.
  - Events are `GlfwEventSource`s, which `CallbackEventSource` implements on top of a wrapper callback.
    Tests invoke the native callback for events the Null platform does not send (`invokeCallback` test fixture).
  - `ConnectedMonitors` keeps one `GlfwMonitor` per connected monitor, as GLFW may reuse the handle of another one.
  - `GlfwWaylandTest` is skipped without a Wayland compositor, which CI does not have.
  - `GlfwContext` tracks the thread it is current on, so it can refuse calls GLFW does not check.
    Its tests use the platform of the test machine, as the Null platform needs OSMesa for contexts.
- **`samples/kof-glfw-samples`** — Code of the samples of `kof-glfw`, run with `./kotlin run -- <input|opengl>`.
  - `samples/kof-glfw-samples-{windows,linux,macos}` only contain the `main` function,
    as Kotlin Toolchain has a separate application type for each operating system.
  - Not published, and neither part of the coverage nor of the ABI check.
- **`plugins/detekt`** — Kotlin Toolchain plugin that registers the `detekt` check,
  enabled for the library modules and samples by their module templates,
  and for `plugins/glfw-natives` by its `module.yaml`.
- **`plugins/glfw-natives`** — Kotlin Toolchain plugin (`jvm/amper-plugin`) that provisions GLFW and generates the cinterop definition.

### Native Targets

MinGW x64 (Windows), macOS arm64, Linux x64/arm64.
Configured per module in `module.yaml`.

### Source Layout

Kotlin Toolchain layout: `src/` (common), `src@linux/`, `src@mingw/`, `src@macos/` (platform code),
`test/` (common tests), `test@linux/`, `test@mingw/`, `test@macos/`, `test@apple/` (platform tests), `testResources/`.

### C Interop

- `glfw.def` is not in the repo: the plugin's `provideGlfw` task generates it (with `staticLibraries`/`libraryPaths` for each target whose `libglfw3.a` is available) into its task output and contributes it via `generated.cinteropDefinitions`; edit `glfwDefinition` in `plugins/glfw-natives/src/provideGlfw.kt` to change it
- Bindings package: `plugins.glfw-natives.packageName` in `kof-glfw-interop/module.yaml`
- `glfw3.h` declares the functions using Vulkan types only after the Vulkan header, so the definition fakes that header
  with opaque types; the bindings neither contain the Vulkan API nor need the Vulkan loader for linking.
  A GLFW update that uses another Vulkan type needs another fake type there
- `glfw3native.h` gets fake types of X11, Wayland, EGL, OSMesa and Cocoa the same way;
  only the Windows types come from the real header, which cinterop maps to `platform.windows`
- Platform-specific compiler/linker options are set per target in the generated `.def`
- Do not add `cnames.structs` typealiases (e.g. `GLFWwindow = COpaque`): they shadow the cinterop forward declarations and cause `IrLinkageError` at runtime
- Kotlin Toolchain does not support test-only cinterop, so Linux tests load OpenGL functions at runtime via `glfwGetProcAddress`

### Wrapper Module Patterns

The wrapper lives under `kof-glfw-wrapper/src/.../wrapper/`:

- **Root package** — Top-level GLFW functions in one file per GLFW reference group (`CoreModule.kt`, `WindowModule.kt`, `MonitorModule.kt`, `InputModule.kt`, `ContextModule.kt`, `VulkanModule.kt`, `NativeModule.kt`), named like the C functions (`glfwCreateWindow`, ...). Typed queries (`GlfwWindowAttribute`, `GlfwSettableWindowAttribute`, `GlfwInputMode`) are sealed classes with a data object per GLFW constant. `GlfwCallGuard.kt` holds the error handling, `GlfwNativeInterop.kt` the opt-in marker.
- **`enums/`** — Enum classes wrapping GLFW integer constants in a `glfwValue: Int` property. Enums used as hint, attribute or input mode values implement `GlfwValue`; several enums have a `fromGlfwValue()` companion for reverse lookup. `GlfwModifierKey` is a value class over bitmask flags.
- **`exception/`** — sealed `GlfwException` base class with 14 typed subclasses, one per `GlfwErrorCode`. All extend `RuntimeException`.
- **`hints/`** — Window and init hints (`GlfwWindowHint`, `GlfwInitHint`) as sealed classes with a data object per hint, and the internal value conversions (`mapToGlfwInt.kt`).
- **`types/`** — Handle types (`GlfwWindowHandle`, `GlfwMonitorHandle`, `GlfwCursorHandle`
  as inline value classes with an `internal` `CPointer`),
  data classes (`GlfwVideoMode`, `GlfwImage`, `GlfwGamepadState`, `GlfwGammaRamp`, `GlfwError`, `GlfwVersion`,
  `GlfwWindowFrameSize`, `GlfwOSMesaColorBuffer`, `GlfwOSMesaDepthBuffer`),
  the `JoystickHatState` value class and the internal `CallbackStore`.
  Positions, sizes and areas use the `kof-geometry` types.

Key conventions:
- Wrapper types are prefixed with `Glfw`, except joystick types (`Joystick`, `JoystickButtonState`, `JoystickHatDirection`, `JoystickHatState`) and `MemoryAllocator`
- A symbol GLFW ignores on other platforms (hints, `GlfwPlatform`) stays in common code;
  one GLFW does not contain there (native access) belongs to `src@<platform>`, in `NativeModule.<platform>.kt`
- The public API must not expose C interop types; the exceptions (OpenGL proc address, custom allocator, native access, `nativePointer` of the handles) are marked `@GlfwNativeInterop` (opt-in). GLFW functions taking Vulkan types are in `kof-glfw-vulkan-wrapper`, which uses the handles of the `kof-vulkan` wrapper: only its functions with function pointers, the Vulkan allocator or the Vulkan loader are marked `@GlfwNativeInterop`, while the pointers of the handles need the opt-in `VulkanNativeInterop` of `kof-vulkan`; the deprecated `glfwSetCharModsCallback` is not wrapped
- User pointers hold Kotlin objects (`Any?`) kept on the Kotlin side; per-object callbacks and user data are released by `glfwDestroyWindow`, `glfwTerminate` and monitor/joystick disconnection (`glfwInit` installs the monitor callback, the joystick callback is installed once joysticks are used, as it initializes joystick support)
- `@OptIn(ExperimentalForeignApi::class)` on all FFI-touching code
- KDoc on all public APIs with `@property`, `@since`, and GLFW doc references; each module file references its GLFW reference group in a `// GLFW reference:` line instead of section banners
- Every native call goes through `glfwCall { }` (`GlfwCallGuard.kt`), which throws the `GlfwException` for the error GLFW reported during the call (logged at DEBUG via `kotlin-logging`); an error left by an earlier direct GLFW call is only logged
- Other modules use the public, opt-in `glfwNativeCall { }` and `glfwNativeCreationCall(release) { }` instead,
  as `glfwCall` and `glfwCreationCall` are internal
- `GlfwVulkanTest` of `kof-glfw-vulkan-wrapper` replaces the Vulkan loader with `FakeVulkan`, so it needs no driver.
  `GlfwVulkanDriverTest` uses the driver of the test machine: without one it is skipped,
  or fails if `KOF_REQUIRE_VULKAN` is set, as in CI
- The OSMesa test of `GlfwNativeAccessTest` is skipped without OSMesa, or fails if `KOF_REQUIRE_OSMESA` is set,
  as in CI on Linux
- Calls creating something GLFW keeps (`glfwInit`, windows, cursors) go through `glfwCreationCall(release) { }` instead: errors GLFW reports although the creation succeeded are only logged, and the created object is released before a callback failure is rethrown
- Callback bodies passed to `staticCFunction` run in `captureCallbackFailure { }`: Kotlin exceptions must not propagate through C frames, so a failure is rethrown by the outermost `glfwCall` after the dispatching GLFW call returns; calls nested in callbacks throw only their own GLFW error
- Input, monitor, joystick, window close and window content scale callback bodies live in internal `dispatch*Event` functions that the `staticCFunction`s forward to; tests call them directly, as GLFW cannot inject these events. Other window callbacks are tested on the GLFW Null platform (`withNullPlatform` test fixture), which delivers window events synchronously on every OS

### Build Configuration

- Shared settings of the library modules (Kotlin version, power assert, publishing, repositories): `templates/published-library.module-template.yaml`, applied by each `module.yaml`
- Settings of the samples: `templates/sample.module-template.yaml`, whose Kotlin version must be the same
- Version catalog: `libs.versions.toml` (referenced as `$libs.<alias>`)
- Dependency on `kof-vulkan` with its GitHub Packages repository: `kof-glfw-vulkan-wrapper/module.yaml`.
  The repository needs credentials in `local.properties`: without this file, every `kotlin` command fails.
  It may be a link to `~/.gradle/gradle.properties` (see README), as Kotlin Toolchain supports no fallback file;
  CI jobs write it with the `setup-github-packages` action
- Power assert enabled for test assertions
- detekt runs without type information, as it cannot read Kotlin/Native libraries:
  rules needing it, such as the one for `!!`, are silently skipped
- `test-settings@linuxX64` of the module template links the tests without `--gc-sections`,
  so the coverage includes functions no test calls; compare it with `konan.properties` when updating Kotlin
- `kof-glfw-wrapper` exports its `kof-glfw-interop` and `kof-geometry` dependencies,
  as its public API exposes their types; `kof-glfw-vulkan-wrapper` exports its dependencies for the same reason
- Publishing version: `settings.publishing.version` in the module template; CI sets it from the latest `vX.Y.Z` git tag via `.github/scripts/set-version-from-git.sh`
- Publishing only works on macOS (needs the Linux `libglfw3.a` in `build/deps/glfw/linux/`); GitHub Packages credentials in git-ignored `local.properties` (`gpr.user`, `gpr.key`)

### Code

- Comments explain why, briefly; match the density and tone of the surrounding code.
  Comments and Markdown prose (README, CLAUDE.md) have one sentence per line, of at most 120 columns.
  A longer sentence breaks after a comma, colon or semicolon, else before a conjunction or a phrase,
  never inside a code span, link or parenthesis, and not wherever the limit falls;
  a Markdown continuation line must not start with a Markdown marker.

### CI

GitHub Actions (`.github/workflows/build.yaml`)
- One job per host platform (Windows, Linux x64, macOS), each building and testing it
- `code-quality` job: runs detekt and uploads its findings to GitHub code scanning
- The Linux x64 job measures the line coverage with kcov (Kover only supports the JVM)
  and fails below `minimum_coverage` of `.github/scripts/measure-coverage.sh`;
  GitHub shows the coverage in pull requests if Code Quality is enabled in the repository settings
- The Linux x64 job also compares the public ABI of the library modules with their `api/*.klib.api` files,
  except of the generated `kof-glfw-interop` and of the code only for macOS;
  `api/<module>.mingwX64.klib.api` lists how Windows differs from Linux.
  Kotlin Toolchain has no ABI check for klibs, so `.github/scripts/check-abi.sh` uses its klib tool
- Linux arm64: Kotlin/Native has no Linux arm64 host compiler, so GLFW is built on `ubuntu-24.04-arm` (`kotlin task :kof-glfw-interop:provideGlfw@glfw-natives`), the test binaries are linked on x64 and run on `ubuntu-24.04-arm`
- On Windows, `kotlin.bat` must first run from PowerShell/cmd with `System32` first on `PATH`: Git Bash's GNU tar can't extract the toolchain
- `dependency-submission` job: submits the runtime dependencies of the library modules and GLFW to GitHub on pushes to `main`,
  as GitHub cannot read the module files of Kotlin Toolchain (`.github/scripts/create-dependency-snapshot.py`);
  GitHub has no advisories for C libraries, so Dependabot does not raise alerts for GLFW
- `publish` job (macOS, not for pull requests) embeds the Linux static libraries from the Linux jobs and publishes: pushes to `main` a `-SNAPSHOT`, GitHub releases the version of their `vX.Y.Z` tag;
  it refuses a release (not a snapshot) while `libs.versions.toml` contains a `-SNAPSHOT` version
- Windows and Linux tests use Mesa for software OpenGL rendering in headless mode, and its software Vulkan driver;
  macOS tests use MoltenVK from Homebrew and pass its loader to `glfwInitVulkanLoader`,
  as macOS does not search the Homebrew directory for libraries

## For AI Assistants

All contributions go through code review before being merged:
- Do not push, merge, or create PRs without explicit human instruction.
- Flag uncertainty rather than guessing.
- Prefer minimal, focused changes over broad refactoring.
- Follow existing code conventions and patterns.
- Cover all code paths with meaningful tests.
