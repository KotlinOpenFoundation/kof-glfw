package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.cinterop.*
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.exception.*
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwInitHint
import io.github.kotlinopenfoundation.glfw.wrapper.hints.mapToGlfwInt
import io.github.kotlinopenfoundation.geometry.*
import io.github.kotlinopenfoundation.glfw.wrapper.types.*
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.cinterop.*
import kotlin.concurrent.AtomicReference

private val logger = KotlinLogging.logger("GLFW")

// GLFW reference: https://www.glfw.org/docs/3.4/group__init.html

/**
 * Initializes the GLFW library.
 *
 * Before most GLFW functions can be used, GLFW must be initialized, and before an application terminates,
 * GLFW should be terminated to free any resources allocated during or after initialization.
 *
 * If initialization fails, [glfwTerminate] is called before throwing.
 *
 * Additional calls after successful initialization but before termination have no effect.
 *
 * **macOS:** This function changes the current directory of the application to the `Contents/Resources` subdirectory
 * of its bundle, if present, and creates the main menu and dock icon.
 * Disable this with [GlfwInitHint.CocoaChdirResources] and [GlfwInitHint.CocoaMenubar].
 *
 * **X11:** This function sets the `LC_CTYPE` category of the application locale according to the environment
 * if it is still "C", as the "C" locale breaks Unicode text input.
 *
 * This function must only be called from the main thread.
 *
 * @throws PlatformUnavailableGlfwException If no supported platform was found.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 1.0
 */
@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
fun glfwInit() {
  if (isInitialized) return

  activeAllocator.value = nextInitAllocator.value
  try {
    val initialized = glfwCreationCall(
      release = { glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwTerminate() } }
    ) {
      io.github.kotlinopenfoundation.glfw.cinterop.glfwInit().takeIf { it == GLFW_TRUE }
    }
    checkNotNull(initialized) { "GLFW initialization failed without reporting an error" }
  } catch (failure: Throwable) {
    activeAllocator.value = null
    throw failure
  }
  isInitialized = true

  try {
    installMonitorCallback()
  } catch (failure: Throwable) {
    runCatching { glfwTerminate() }.exceptionOrNull()?.let(failure::addSuppressed)
    throw failure
  }
}

/** Whether [glfwInit] succeeded and [glfwTerminate] was not called since; only accessed from the main thread. */
private var isInitialized = false

/**
 * Throws the error GLFW reports when [functionName] is called before initialization,
 * for wrapper functions that keep their state on the Kotlin side instead of calling GLFW.
 */
internal fun checkGlfwInitialized(functionName: String) {
  if (!isInitialized) throw NotInitializedGlfwException("$functionName was called before GLFW was initialized")
}

/**
 * Terminates the GLFW library.
 *
 * This function destroys all remaining windows and cursors,
 * restores any modified gamma ramps, and frees any other allocated resources.
 *
 * Once this function is called, you must again call [glfwInit] successfully
 * before you will be able to use most GLFW functions.
 *
 * If GLFW has been successfully initialized, this function should be called before the application exits.
 * If initialization fails, there is no need to call this function,
 * as it is called by [glfwInit] before it returns failure.
 *
 * This function has no effect if GLFW is not initialized.
 *
 * **Notes:**
 * - The contexts of any remaining windows must not be current on any other thread when this function is called.
 * - This function must not be called from a callback.
 * - This function must only be called from the main thread.
 *
 * The callbacks and user data the wrapper keeps for windows, monitors and joysticks are released as well.
 *
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 1.0
 */
@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
fun glfwTerminate() {
  try {
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwTerminate() }
  } finally {
    isInitialized = false
    activeAllocator.value = null
    releaseAllWindowState()
    releaseMonitorState()
    releaseJoystickState()
  }
}

/**
 * Sets hints for the next initialization of GLFW.
 *
 * The values you set hints to are never reset by GLFW, but they only take effect during initialization.
 * Once GLFW has been initialized,
 * any values you set will be ignored until the library is terminated and initialized again.
 *
 * Some hints are platform-specific.
 * These may be set on any platform, but they will only affect their specific platform.
 * Other platforms will ignore them.
 * Setting these hints requires no platform-specific headers or functions.
 *
 * Can be called before GLFW is initialized.
 *
 * This function must only be called from the main thread.
 *
 * @param hint The init hint to set.
 * @param value The new value of the init hint.
 * @since GLFW 3.3
 */
@OptIn(ExperimentalForeignApi::class)
fun <T> glfwInitHint(hint: GlfwInitHint<T>, value: T) {
  val glfwValue = if (value == null) hint.unsetGlfwValue else mapToGlfwInt(value)
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwInitHint(hint.glfwConstant, glfwValue) }
}

/** The allocator set by [glfwInitAllocator], which GLFW copies when it is initialized. */
@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
private val nextInitAllocator = AtomicReference<MemoryAllocator<*>?>(null)

/** The allocator of the running GLFW instance, which allocated the memory GLFW frees. */
@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
private val activeAllocator = AtomicReference<MemoryAllocator<*>?>(null)

/**
 * Sets a custom memory allocator for GLFW.
 *
 * The allocator takes effect at the next [glfwInit] and is used for all heap memory allocation by GLFW
 * until [glfwTerminate]; setting another allocator while GLFW is initialized does not affect the running instance.
 * The wrapper keeps a reference to the allocator, but [userData] must stay valid until the library is terminated.
 *
 * To use the default allocator, call this function with a `null` argument.
 *
 * Can be called before GLFW is initialized.
 *
 * This function must only be called from the main thread.
 *
 * @param allocator The new memory allocator, or `null` for the default.
 * @param userData The user data pointer to pass to the allocator.
 * @since GLFW 3.4
 */
@GlfwNativeInterop
@OptIn(ExperimentalForeignApi::class)
fun <T : CPointed> glfwInitAllocator(
  allocator: MemoryAllocator<T>?,
  userData: CPointer<T>? = null
) {
  nextInitAllocator.value = allocator
  if (null == allocator) {
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwInitAllocator(null) }
    logger.debug { "GLFW memory allocator unregistered" }
    return
  }

  memScoped {
    val struct = alloc<GLFWallocator> {
      allocate = staticCFunction { size, userData ->
        captureCallbackFailure(null) { activeAllocator.value?.allocate(size, userData?.reinterpret()) }
      }
      reallocate = staticCFunction { block, size, userData ->
        captureCallbackFailure(null) { activeAllocator.value?.reallocate(block, size, userData?.reinterpret()) }
      }
      deallocate = staticCFunction { block, userData ->
        captureCallbackFailure { activeAllocator.value?.deallocate(block, userData?.reinterpret()) }
      }
      user = userData
    }
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwInitAllocator(struct.ptr) }
  }
  logger.debug { "GLFW memory allocator registered" }
}

/**
 * Retrieves the major, minor, and revision numbers of the GLFW library.
 *
 * It is intended for when you are using GLFW as a shared library
 * and want to ensure that you are using the minimum required version.
 *
 * Can be called before GLFW is initialized.
 *
 * This function may be called from any thread.
 *
 * @return A [GlfwVersion] describing semantic version of the GLFW library.
 * @since GLFW 1.0
 *
 * @see glfwGetVersionString
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetVersion(): GlfwVersion = memScoped {
  val major = alloc<IntVar>()
  val minor = alloc<IntVar>()
  val revision = alloc<IntVar>()
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetVersion(major.ptr, minor.ptr, revision.ptr) }
  GlfwVersion(major.value, minor.value, revision.value)
}

/**
 * Returns the compile-time generated version string of the GLFW library binary.
 *
 * It describes the version, platforms, compiler and any platform or operating system specific compile-time options.
 * It should not be confused with the OpenGL or OpenGL ES version string, queried with `glGetString`.
 *
 * Do not use the version string to parse the GLFW library version.
 * The [glfwGetVersion] function provides the version of the running library binary in numerical format.
 *
 * Do not use the version string to parse what platforms are supported.
 * The [glfwPlatformSupported] function lets you query platform support.
 *
 * Can be called before GLFW is initialized.
 *
 * This function may be called from any thread.
 *
 * @return The GLFW version string.
 * @since GLFW 3.0
 *
 * @see glfwGetVersion
 * @see glfwPlatformSupported
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetVersionString(): String {
  val version = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetVersionString() }
  return checkNotNull(version) { "GLFW returned no version string" }.toKString()
}

/**
 * Callback function signature for error events.
 *
 * @see glfwSetErrorCallback
 */
typealias GlfwErrorCallback = (error: GlfwError) -> Unit

private val errorCallbackReference = AtomicReference<GlfwErrorCallback?>(null)

/**
 * Returns and clears the error code and human-readable description
 * of the last error that occurred on the calling thread.
 *
 * Wrapper functions already throw (or log, see [glfwSetErrorCallback]) the error they caused and clear it,
 * so this returns `null` unless it is called from the error callback
 * or GLFW was called directly through the C interop bindings.
 * Read the error of such a direct call before the next wrapper call, which logs and clears it.
 * Reading the error from the error callback does not prevent the failing wrapper function from throwing it.
 *
 * Can be called before GLFW is initialized.
 *
 * This function may be called from any thread.
 *
 * @return The last error that occurred on the calling thread, or `null` if no error has occurred.
 * @since GLFW 3.3
 *
 * @see glfwSetErrorCallback
 */
fun glfwGetError(): GlfwError? = takeGlfwErrorForApplication()

/**
 * Sets the error callback, which is called with an error code
 * and a human-readable description each time a GLFW error occurs.
 *
 * The error code is set before the callback is called.
 * Calling [glfwGetError] from the error callback will return the same value as the error code argument.
 *
 * The error callback is called on the thread where the error occurred.
 * If you are using GLFW from multiple threads, your error callback needs to be written accordingly.
 *
 * Once set, the error callback remains set even after the library has been terminated.
 *
 * Can be called before GLFW is initialized.
 *
 * This function must only be called from the main thread.
 *
 * **Reported errors are never fatal.**
 * As long as GLFW was successfully initialized,
 * it will remain initialized and in a safe state until terminated regardless of how many errors occur.
 *
 * The callback is informational: the wrapper function that caused the error still throws the matching
 * [GlfwException] after the callback returns. An exception thrown by the callback is rethrown by that function
 * instead, with the [GlfwException] suppressed.
 *
 * Errors GLFW reports although it initialized or created the requested window or cursor are not thrown,
 * as the created object would be lost.
 * They are passed to the callback and logged.
 *
 * @param callback The new callback, or `null` to remove the currently set callback.
 * @since GLFW 3.0
 *
 * @see glfwGetError
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetErrorCallback(callback: GlfwErrorCallback?) {
  if (null == callback) {
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetErrorCallback(null) }
    errorCallbackReference.value = null
    logger.debug { "GLFW error handler unregistered" }
    return
  }

  errorCallbackReference.value = callback
  glfwCall {
    io.github.kotlinopenfoundation.glfw.cinterop.glfwSetErrorCallback(staticCFunction { errorCode, description ->
      captureCallbackFailure {
        val error = glfwErrorOf(errorCode, description?.toKString())
        errorCallbackReference.value?.invoke(error)
      }
    })
  }
  logger.debug { "GLFW error handler registered" }
}

/**
 * Returns the platform selected during initialization.
 *
 * The returned platform will always be one of the active platforms in the [GlfwPlatform] enum.
 *
 * This function may be called from any thread.
 *
 * @return The currently selected platform.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 3.4
 *
 * @see glfwPlatformSupported
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetPlatform(): GlfwPlatform {
  val platform = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetPlatform() }
  return checkNotNull(GlfwPlatform.entries.find { it.glfwValue == platform }) { "GLFW returned unknown platform $platform" }
}

/**
 * Returns whether the library was compiled with support for the specified [platform].
 *
 * Can be called before GLFW is initialized.
 *
 * This function may be called from any thread.
 *
 * @param platform The platform to query.
 * @return `true` if the platform is supported, `false` otherwise.
 * @since GLFW 3.4
 *
 * @see glfwGetPlatform
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwPlatformSupported(platform: GlfwPlatform): Boolean {
  return GLFW_TRUE == glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwPlatformSupported(platform.glfwValue) }
}
