package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.*
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.exception.*
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import kotlin.concurrent.Volatile
import kotlin.time.Duration

/**
 * A session of using GLFW, from its initialization until [close].
 *
 * It owns the windows created with it and closes the remaining ones when it is closed.
 *
 * Unless documented otherwise, a session and its windows can be used only on the thread that initialized GLFW,
 * and only until they are closed. Violations throw an [IllegalStateException].
 */
class Glfw private constructor() : AutoCloseable {

  internal val calls = MainThreadCalls()

  private val openWindows = mutableSetOf<GlfwWindow>()

  /** Whether this session was closed. Can be used on any thread. */
  @Volatile
  var isClosed: Boolean = false
    private set

  /** The platform GLFW selected during initialization. Can be used on any thread. */
  val platform: GlfwPlatform
    get() {
      checkOpen("Glfw.platform")
      return glfwGetPlatform()
    }

  /**
   * Creates a window with an OpenGL or OpenGL ES context, which is not made current.
   *
   * The window may differ from the configuration, as not all options are hard constraints.
   * On X11, it may take a moment to reach its requested state.
   *
   * @param size The size of the content area in screen coordinates.
   * @param title The title of the window.
   * @param context The configuration of the context.
   * @param configure Changes the defaults of the window.
   * @throws ApiUnavailableGlfwException If the requested API is not available.
   * @throws VersionUnavailableGlfwException If the requested version is not available.
   * @throws FormatUnavailableGlfwException If the requested framebuffer format is not available.
   * @throws InvalidValueGlfwException If the size or the configuration is invalid.
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   */
  fun createWindow(
    size: IntVector2,
    title: String,
    context: GlfwContextConfiguration = GlfwContextConfiguration.OpenGL(),
    configure: GlfwWindowConfiguration.() -> Unit = {}
  ): GlfwContextWindow = createWindow("Glfw.createWindow", configure, applyContextHints = context::applyHints) {
    GlfwContextWindow(this, glfwCreateWindow(size, title), title)
  }

  /**
   * Creates a window without a context, e.g. for rendering with Vulkan.
   *
   * The window may differ from the configuration, as not all options are hard constraints.
   * On X11, it may take a moment to reach its requested state.
   *
   * @param size The size of the content area in screen coordinates.
   * @param title The title of the window.
   * @param configure Changes the defaults of the window.
   * @throws InvalidValueGlfwException If the size is invalid.
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   */
  fun createWindowWithoutContext(
    size: IntVector2,
    title: String,
    configure: GlfwWindowConfiguration.() -> Unit = {}
  ): GlfwContextlessWindow = createWindow(
    "Glfw.createWindowWithoutContext",
    configure,
    applyContextHints = { glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.NoApi) }
  ) {
    GlfwContextlessWindow(this, glfwCreateWindow(size, title), title)
  }

  private fun <W : GlfwWindow> createWindow(
    operation: String,
    configure: GlfwWindowConfiguration.() -> Unit,
    applyContextHints: () -> Unit,
    create: () -> W
  ): W {
    val configuration = GlfwWindowConfiguration().apply(configure)

    return run(operation) {
      // GLFW keeps the hints of the previous window
      glfwDefaultWindowHints()
      configuration.applyHints()
      applyContextHints()
      create().also(openWindows::add)
    }
  }

  /**
   * Processes the pending events without waiting.
   *
   * On some platforms it blocks while the user moves or resizes a window or uses its menu.
   * If a callback throws, this function throws the exception after the events were processed.
   *
   * It cannot be called in a callback.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   */
  fun pollEvents() = processEvents("Glfw.pollEvents", ::glfwPollEvents)

  /** Waits until there is at least one event, then processes the pending events like [pollEvents]. */
  fun waitEvents() = processEvents("Glfw.waitEvents", ::glfwWaitEvents)

  /**
   * Waits until there is at least one event or the [timeout] has elapsed,
   * then processes the pending events like [pollEvents].
   *
   * @param timeout The maximum time to wait; finite and not negative.
   */
  fun waitEvents(timeout: Duration) {
    require(timeout.isFinite() && !timeout.isNegative()) { "The timeout must be finite and not negative, got $timeout" }
    processEvents("Glfw.waitEvents") { glfwWaitEventsTimeout(timeout) }
  }

  private fun processEvents(operation: String, process: () -> Unit) {
    calls.checkMainThread(operation)
    check(!calls.isCallInProgress) { "$operation cannot be called in a callback" }
    run(operation, process)
  }

  /** Makes [waitEvents] return. Can be used on any thread. */
  fun postEmptyEvent() {
    checkOpen("Glfw.postEmptyEvent")
    glfwPostEmptyEvent()
  }

  /**
   * Closes the remaining windows and terminates GLFW.
   *
   * It has no effect if the session is closed already.
   * It cannot be called in a callback: set [GlfwWindow.shouldClose] there and leave the event loop instead.
   *
   * The contexts of the windows must not be current on another thread.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred. The session is closed nevertheless.
   */
  override fun close() {
    calls.checkMainThread("Glfw.close")
    if (isClosed) return
    check(!calls.isCallInProgress) { "Glfw.close cannot be called in a callback" }

    isClosed = true
    openWindows.forEach(GlfwWindow::markClosed)
    openWindows.clear()
    calls.run("Glfw.close", ::glfwTerminate)
  }

  internal fun forget(window: GlfwWindow) {
    openWindows -= window
  }

  private fun <T> run(operation: String, nativeCall: () -> T): T = calls.run(operation) {
    checkOpen(operation)
    nativeCall()
  }

  private fun checkOpen(operation: String) {
    check(!isClosed) { "$operation was called after the GLFW session was closed" }
  }

  companion object {

    /**
     * Initializes GLFW on the calling thread, which must be the main thread of the process on macOS.
     *
     * There can be only one session at a time.
     *
     * @param configure Changes the defaults of the session.
     * @throws IllegalStateException If GLFW is already initialized, by another session or directly.
     * @throws PlatformUnavailableGlfwException If the platform is not available.
     * @throws PlatformErrorGlfwException If a platform-specific error occurred.
     */
    fun initialize(configure: GlfwConfiguration.() -> Unit = {}): Glfw {
      checkProcessMainThread()
      // closing the session would terminate GLFW for its other user too
      check(!isGlfwInitialized()) { "GLFW is already initialized; close the other session first" }

      GlfwConfiguration().apply(configure).applyHints()
      glfwInit()
      return Glfw()
    }

    private fun isGlfwInitialized(): Boolean =
      runCatching { glfwGetPlatform() }.exceptionOrNull() !is NotInitializedGlfwException
  }
}
