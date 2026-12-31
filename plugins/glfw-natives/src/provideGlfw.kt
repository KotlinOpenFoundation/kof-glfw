package io.github.kotlinopenfoundation.glfw.natives

import org.jetbrains.amper.plugins.Output
import org.jetbrains.amper.plugins.TaskAction
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.zip.ZipInputStream
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.absolutePathString
import kotlin.io.path.copyTo
import kotlin.io.path.createDirectories
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.div
import kotlin.io.path.exists
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.outputStream
import kotlin.io.path.readText
import kotlin.io.path.writeText

private const val GLFW_RELEASES_URL = "https://github.com/glfw/glfw/releases/download"
private const val GLFW_STATIC_LIBRARY = "libglfw3.a"

/**
 * Provides the GLFW static library under [depsDir] and generates the GLFW cinterop definition [defFile]
 * (bindings in [packageName]), which embeds the static library into the klib of each platform.
 *
 * Layout of [depsDir]:
 * - `mingw/` – prebuilt Windows release (`include/`, `lib-mingw-w64/`), downloaded on every host
 * - `macos/` – prebuilt macOS release (`lib-arm64/`), downloaded on macOS
 * - `src/` – source release and `linux/lib-x64/` or `linux/lib-arm64/` – static library built via CMake
 *   for the host architecture on Linux
 *
 * Existing files are kept, so a library can be provided upfront: a patched build, or the Linux libraries
 * built elsewhere when publishing from macOS. A platform whose static library is not available is
 * compiled without it (its klib can't be linked into executables).
 */
@TaskAction
fun provideGlfw(
  version: String,
  packageName: String,
  @Output depsDir: Path,
  @Output defFile: Path,
) {
  depsDir.resetIfVersionChanged(version)

  val mingw = depsDir / "mingw"
  downloadAndExtract(version, ".bin.WIN64", depsDir, mingw)

  when (Host.current) {
    Host.WINDOWS -> {}
    Host.MACOS -> downloadAndExtract(version, ".bin.MACOS", depsDir, depsDir / "macos")
    Host.LINUX -> {
      val src = depsDir / "src"
      downloadAndExtract(version, "", depsDir, src)
      // only the host architecture: cross-compiling would need the X11/Wayland headers of the other one
      val target = LinuxTarget.host
      buildWithCMake(src, depsDir / "linux" / target.libDirName, target)
    }
  }

  val staticLibraryDirs = mapOf(
    "mingw_x64" to mingw / "lib-mingw-w64",
    "macos_arm64" to depsDir / "macos" / "lib-arm64",
    "linux_x64" to depsDir / "linux" / LinuxTarget.X64.libDirName,
    "linux_arm64" to depsDir / "linux" / LinuxTarget.ARM64.libDirName,
  ).filterValues { (it / GLFW_STATIC_LIBRARY).isRegularFile() }

  defFile.createParentDirectories()
  defFile.writeText(glfwDefinition(packageName, mingw / "include", staticLibraryDirs))
  println("Generated GLFW cinterop definition for static libraries of ${staticLibraryDirs.keys}: $defFile")
}

/**
 * Part of the cinterop definition declaring the native access functions GLFW contains on the target platform.
 *
 * The types are opaque like the Vulkan types in [glfwDefinition],
 * as the X11, Wayland, Cocoa, EGL and OSMesa headers are not available on all build machines.
 * Only the Windows types come from the real header: cinterop maps them to the ones of `platform.windows`.
 */
private val NATIVE_ACCESS_DECLARATIONS = """
    |#define GLFW_NATIVE_INCLUDE_NONE
    |
    |#define GLFW_EXPOSE_NATIVE_EGL
    |#define EGLDisplay void*
    |#define EGLContext void*
    |#define EGLSurface void*
    |
    |#define GLFW_EXPOSE_NATIVE_OSMESA
    |struct osmesa_context;
    |#define OSMesaContext struct osmesa_context*
    |
    |#ifdef _WIN32
    |#define GLFW_EXPOSE_NATIVE_WIN32
    |#define GLFW_EXPOSE_NATIVE_WGL
    |#endif
    |
    |#ifdef __APPLE__
    |#define GLFW_EXPOSE_NATIVE_COCOA
    |#define GLFW_EXPOSE_NATIVE_NSGL
    |#define CGDirectDisplayID unsigned int
    |#define id void*
    |#endif
    |
    |#ifdef __linux__
    |#define GLFW_EXPOSE_NATIVE_X11
    |#define GLFW_EXPOSE_NATIVE_GLX
    |#define GLFW_EXPOSE_NATIVE_WAYLAND
    |struct _XDisplay;
    |struct __GLXcontextRec;
    |struct wl_display;
    |struct wl_output;
    |struct wl_surface;
    |#define Display struct _XDisplay
    |#define Window unsigned long
    |#define RRCrtc unsigned long
    |#define RROutput unsigned long
    |#define GLXContext struct __GLXcontextRec*
    |#define GLXWindow unsigned long
    |#endif
    |
    |#include <GLFW/glfw3native.h>
""".trimMargin()

/**
 * GLFW cinterop definition embedding the static library of each target in [staticLibraryDirs].
 * Paths are quoted, so the project may live in a directory with spaces.
 * They are only used by cinterop: the klibs embed the libraries, although their manifests still name the paths.
 *
 * `glfw3.h` declares the functions using Vulkan types only if the Vulkan header is included before.
 * The definition pretends that with opaque types, as cinterop would bind the whole Vulkan API with the real header.
 * The handles are the same Kotlin types as in other Vulkan bindings:
 * cinterop puts structs without a definition into the package `cnames.structs`, shared by all libraries.
 */
private fun glfwDefinition(packageName: String, includeDir: Path, staticLibraryDirs: Map<String, Path>): String {
  val staticLibraries = staticLibraryDirs.entries.joinToString("\n") { (target, dir) ->
    "staticLibraries.$target = $GLFW_STATIC_LIBRARY\nlibraryPaths.$target = \"${dir.invariantPath()}\""
  }

  return """
    |# Generated by the glfw-natives plugin (plugins/glfw-natives), do not edit.
    |package = $packageName
    |
    |compilerOpts = "-I${includeDir.invariantPath()}" -DGLFW_INCLUDE_NONE
    |
    |$staticLibraries
    |
    |# system libraries needed by the static GLFW library (X11 and Wayland libraries are loaded at runtime)
    |linkerOpts.mingw = -lgdi32
    |linkerOpts.macos_arm64 = -framework Cocoa -framework IOKit -framework CoreFoundation -framework QuartzCore
    |linkerOpts.linux = -ldl -lpthread -lm -lrt
    |
    |---
    |
    |struct VkInstance_T;
    |struct VkPhysicalDevice_T;
    |struct VkSurfaceKHR_T;
    |
    |// macros, as cinterop would bind typedefs
    |#define VK_VERSION_1_0
    |#define VkInstance struct VkInstance_T*
    |#define VkPhysicalDevice struct VkPhysicalDevice_T*
    |#define VkSurfaceKHR struct VkSurfaceKHR_T*
    |#define VkResult int
    |// untyped, as a struct declared here would differ from the one of other Vulkan bindings, which define it
    |#define VkAllocationCallbacks void
    |#define PFN_vkGetInstanceProcAddr __typeof__(void (*(*)(struct VkInstance_T* instance, const char* name))(void))
    |
    |#ifdef _WIN32
    |// before glfw3.h, which would define macros of this header otherwise
    |#include <windef.h>
    |#endif
    |
    |#include <GLFW/glfw3.h>
    |
    |$NATIVE_ACCESS_DECLARATIONS
    |""".trimMargin()
}

private enum class Host {
  WINDOWS, MACOS, LINUX;

  companion object {
    val current: Host
      get() {
        val os = System.getProperty("os.name").lowercase()
        return when {
          os.startsWith("windows") -> WINDOWS
          os.startsWith("mac") -> MACOS
          os.startsWith("linux") -> LINUX
          else -> error("Unsupported host OS: $os")
        }
      }
  }
}

private enum class LinuxTarget(val libDirName: String, val processor: String) {
  X64("lib-x64", "x86_64"),
  ARM64("lib-arm64", "aarch64");

  companion object {
    val host: LinuxTarget
      get() = when (val arch = System.getProperty("os.arch").lowercase()) {
        "amd64", "x86_64" -> X64
        "aarch64", "arm64" -> ARM64
        else -> error("Unsupported Linux host architecture: $arch")
      }
  }
}

private fun Path.invariantPath() = absolutePathString().replace('\\', '/')

/**
 * Cleans the directory when it was provisioned for another GLFW version.
 * A directory without version marker is kept, as it may contain libraries provided upfront.
 */
@OptIn(ExperimentalPathApi::class)
private fun Path.resetIfVersionChanged(version: String) {
  val marker = this / ".version"
  if (marker.isRegularFile() && marker.readText().trim() != version) {
    println("GLFW version changed to $version, cleaning $this")
    deleteRecursively()
  }
  createDirectories()
  marker.writeText(version)
}

private fun downloadAndExtract(version: String, suffix: String, downloadDir: Path, destination: Path) {
  val fileName = "glfw-$version$suffix.zip"
  val archive = downloadDir / fileName
  if (!archive.isRegularFile()) {
    download(URI("$GLFW_RELEASES_URL/$version/$fileName"), archive)
  }
  unzipStrippingRoot(archive, destination)
}

private fun download(uri: URI, destination: Path) {
  println("Downloading $uri")
  val connection = uri.toURL().openConnection() as HttpURLConnection
  connection.instanceFollowRedirects = true
  connection.connect()
  if (connection.responseCode != HttpURLConnection.HTTP_OK) {
    error("Failed to download $uri: HTTP ${connection.responseCode}")
  }
  val partial = destination.resolveSibling("${destination.name}.part")
  partial.createParentDirectories()
  partial.outputStream().use { out -> connection.inputStream.use { it.copyTo(out) } }
  Files.move(partial, destination, StandardCopyOption.REPLACE_EXISTING)
}

/**
 * Extracts [archive] into [destination], dropping the archive's top-level directory.
 * Existing files are kept, so each entry is written to a temporary file first: an interrupted extraction
 * must not leave a truncated file that later builds would keep.
 */
private fun unzipStrippingRoot(archive: Path, destination: Path) {
  val root = destination.toAbsolutePath().normalize()
  ZipInputStream(Files.newInputStream(archive)).use { zip ->
    generateSequence { zip.nextEntry }.forEach { entry ->
      val relative = entry.name.substringAfter('/', "")
      if (relative.isEmpty() || entry.isDirectory) return@forEach
      val target = root.resolve(relative).normalize()
      require(target.startsWith(root)) { "Zip entry outside of destination: ${entry.name}" }
      if (target.exists()) return@forEach
      target.createParentDirectories()
      val partial = target.resolveSibling("${target.name}.part")
      Files.copy(zip, partial, StandardCopyOption.REPLACE_EXISTING)
      Files.move(partial, target, StandardCopyOption.ATOMIC_MOVE)
    }
  }
}

private fun buildWithCMake(sourceDir: Path, libDir: Path, target: LinuxTarget) {
  val library = libDir / GLFW_STATIC_LIBRARY
  if (library.isRegularFile()) return

  val buildDir = sourceDir / "build" / "linux-${target.name.lowercase()}"
  exec(
    sourceDir,
    "cmake", "-S", ".", "-B", buildDir.absolutePathString(),
    "-DCMAKE_SYSTEM_NAME=Linux",
    "-DCMAKE_SYSTEM_PROCESSOR=${target.processor}",
    "-DCMAKE_BUILD_TYPE=Release",
    "-DCMAKE_POSITION_INDEPENDENT_CODE=ON",
    "-DBUILD_SHARED_LIBS=OFF",
    // Kotlin/Native links against its own older glibc sysroot, which lacks memfd_create (glibc 2.27);
    // GLFW then uses its shm_open fallback for Wayland buffers
    "-DHAVE_MEMFD_CREATE=OFF",
    "-DGLFW_BUILD_EXAMPLES=OFF",
    "-DGLFW_BUILD_TESTS=OFF",
    "-DGLFW_BUILD_DOCS=OFF",
    "-DGLFW_INSTALL=OFF",
  )
  exec(
    sourceDir,
    "cmake", "--build", buildDir.absolutePathString(),
    "-j", Runtime.getRuntime().availableProcessors().toString(),
  )

  libDir.createDirectories()
  (buildDir / "src" / GLFW_STATIC_LIBRARY).copyTo(library, overwrite = true)
}

private fun exec(workingDir: Path, vararg command: String) {
  println("Running: ${command.joinToString(" ")}")
  val process = ProcessBuilder(*command)
    .directory(workingDir.toFile())
    .redirectErrorStream(true)
    .start()
  process.inputStream.bufferedReader().lineSequence().forEach(::println)
  val exitCode = process.waitFor()
  check(exitCode == 0) { "Command failed with exit code $exitCode: ${command.joinToString(" ")}" }
}
