# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Kotlin Multiplatform Native bindings for GLFW 3.4. Provides type-safe Kotlin/Native wrappers around the GLFW C library for windowing and input. Part of the Kotlin Open Foundation.

## Build Commands

Built with [Kotlin Toolchain](https://kotlin-toolchain.org/) (Alpha, version pinned in the `kotlin`/`kotlin.bat` wrappers).

```bash
./kotlin build -p <platform> # Build for the host platform (mingwX64, linuxX64, linuxArm64, macosArm64); test binaries of other platforms cannot be linked
./kotlin test                # Run tests for the current platform
```

On Windows use `kotlin.bat`.

GLFW is linked statically: the local `plugins/glfw-natives` plugin provides `libglfw3.a` in `build/deps/glfw` (pre-built for Windows/macOS, compiled from source via CMake on Linux for the host architecture) and the cinterop embeds it into the klibs. Libraries placed there upfront are kept (CI uses this for the patched macOS build and for publishing the Linux libraries from macOS).

## Architecture

### Module Structure

- **`kof-glfw-interop`** — Active module. Low-level C interop bindings generated from `glfw.def`. Package: `io.github.kotlinopenfoundation.glfw.cinterop`.
- **`kof-glfw-wrapper`** — Planned (commented out in `project.yaml`). Thin type-safe wrapper around C bindings.
- **`kof-glfw-kotlin`** — Planned (commented out in `project.yaml`). High-level idiomatic Kotlin API.
- **`plugins/glfw-natives`** — Kotlin Toolchain plugin (`jvm/amper-plugin`) that provisions GLFW and generates the cinterop definition.

### Native Targets

MinGW x64 (Windows), macOS arm64, Linux x64/arm64.
All configured in `kof-glfw-interop/module.yaml`.

### Source Layout

Kotlin Toolchain layout: `src/` (common), `test/` (common tests), `test@linux/`, `test@mingw/`, `test@apple/` (platform tests), `testResources/`.

### C Interop

- `glfw.def` is not in the repo: the plugin's `provideGlfw` task generates it (with `staticLibraries`/`libraryPaths` for each target whose `libglfw3.a` is available) into its task output and contributes it via `generated.cinteropDefinitions`; edit `glfwDefinition` in `plugins/glfw-natives/src/provideGlfw.kt` to change it
- Bindings package: `plugins.glfw-natives.packageName` in `kof-glfw-interop/module.yaml`
- Platform-specific compiler/linker options are set per target in the generated `.def`
- Do not add `cnames.structs` typealiases (e.g. `GLFWwindow = COpaque`): they shadow the cinterop forward declarations and cause `IrLinkageError` at runtime
- Kotlin Toolchain does not support test-only cinterop, so Linux tests load OpenGL functions at runtime via `glfwGetProcAddress`

### Build Configuration

- Kotlin version: `settings.kotlin.version` in `module.yaml`
- Version catalog: `libs.versions.toml` (referenced as `$libs.<alias>`)
- Power assert enabled for test assertions
- Publishing version: `settings.publishing.version` in `module.yaml`; for releases CI sets it from the latest `vX.Y.Z` git tag via `.github/scripts/set-version-from-git.sh`
- Publishing only works on macOS (needs the Linux `libglfw3.a` in `build/deps/glfw/linux/`); GitHub Packages credentials in git-ignored `local.properties` (`gpr.user`, `gpr.key`)

### CI

GitHub Actions (`.github/workflows/build.yaml`)
- One job per host platform (Windows, Linux x64, macOS), each building and testing it
- Linux arm64: Kotlin/Native has no Linux arm64 host compiler, so GLFW is built on `ubuntu-24.04-arm` (`kotlin task :kof-glfw-interop:provideGlfw@glfw-natives`), the test binary is linked on x64 and run on `ubuntu-24.04-arm`
- On Windows, `kotlin.bat` must first run from PowerShell/cmd with `System32` first on `PATH`: Git Bash's GNU tar can't extract the toolchain
- `publish` job (macOS, release events only) embeds the Linux static libraries from the Linux jobs and publishes
- Windows and Linux tests use Mesa for software OpenGL rendering in headless mode

## For AI Assistants

All contributions go through code review before being merged:
- Do not push, merge, or create PRs without explicit human instruction.
- Flag uncertainty rather than guessing.
- Prefer minimal, focused changes over broad refactoring.
- Follow existing code conventions and patterns.
- Cover all code paths with meaningful tests.
