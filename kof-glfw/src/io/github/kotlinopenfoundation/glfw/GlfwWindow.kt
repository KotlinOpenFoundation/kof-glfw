package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.FloatVector2
import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.*
import io.github.kotlinopenfoundation.glfw.wrapper.exception.*
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwImage
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowFrameSize
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import kotlin.concurrent.Volatile

/**
 * A window, created by [Glfw.createWindow] or [Glfw.createWindowWithoutContext].
 *
 * Unless documented otherwise, it can be used only on the thread that initialized GLFW and until it is closed.
 * Violations throw an [IllegalStateException].
 *
 * The properties return the current state of the window, which may lag behind a change on X11.
 * Actions the platform does not support throw a [FeatureUnavailableGlfwException].
 */
sealed class GlfwWindow(
  private val session: Glfw,
  private val openHandle: GlfwWindowHandle,
  private val initialTitle: String
) : AutoCloseable {

  /** Whether this window was closed, by itself or with its session. Can be used on any thread. */
  @Volatile
  var isClosed: Boolean = false
    private set

  /**
   * Whether the window should be closed, e.g. because the user requested it; always `true` for a closed window.
   *
   * It does not close the window. Can be used on any thread.
   */
  var shouldClose: Boolean
    get() = isClosed || glfwWindowShouldClose(openHandle)
    set(value) {
      checkOpen("GlfwWindow.shouldClose")
      glfwSetWindowShouldClose(openHandle, value)
    }

  /**
   * The handle for calling functions of the wrapper.
   *
   * They bypass the checks of this class, and must not destroy the window.
   * A callback set with them must not close a window while the application calls the wrapper directly.
   */
  @GlfwNativeInterop
  val handle: GlfwWindowHandle
    get() {
      checkOpen("GlfwWindow.handle")
      return openHandle
    }

  /** The title of the window. */
  var title: String
    get() = run("GlfwWindow.title", ::glfwGetWindowTitle)
    set(value) = run("GlfwWindow.title") { glfwSetWindowTitle(it, value) }

  /** The size of the content area in screen coordinates, or the resolution of a full-screen window. */
  var size: IntVector2
    get() = run("GlfwWindow.size", ::glfwGetWindowSize)
    set(value) = run("GlfwWindow.size") { glfwSetWindowSize(it, value) }

  /** The size of the framebuffer in pixels, which may differ from [size]. */
  val framebufferSize: IntVector2
    get() = run("GlfwWindow.framebufferSize", ::glfwGetFramebufferSize)

  /** The size of each edge of the window frame in screen coordinates. */
  val frameSize: GlfwWindowFrameSize
    get() = run("GlfwWindow.frameSize", ::glfwGetWindowFrameSize)

  /** The ratio between the current and the default pixel density of the platform. */
  val contentScale: FloatVector2
    get() = run("GlfwWindow.contentScale", ::glfwGetWindowContentScale)

  /** The opacity of the window including its decorations, from 0 to 1. Cannot be set on Wayland. */
  var opacity: Float
    get() = run("GlfwWindow.opacity", ::glfwGetWindowOpacity)
    set(value) = run("GlfwWindow.opacity") { glfwSetWindowOpacity(it, value) }

  /** Whether the user can resize the window. */
  var isResizable: Boolean
    get() = attribute("GlfwWindow.isResizable", GlfwWindowAttribute.Resizable)
    set(value) = setAttribute("GlfwWindow.isResizable", GlfwWindowAttribute.Resizable, value)

  /** Whether the window has decorations such as a border and a title bar. */
  var isDecorated: Boolean
    get() = attribute("GlfwWindow.isDecorated", GlfwWindowAttribute.Decorated)
    set(value) = setAttribute("GlfwWindow.isDecorated", GlfwWindowAttribute.Decorated, value)

  /** Whether the window stays above other windows. Cannot be set on Wayland. */
  var isFloating: Boolean
    get() = attribute("GlfwWindow.isFloating", GlfwWindowAttribute.Floating)
    set(value) = setAttribute("GlfwWindow.isFloating", GlfwWindowAttribute.Floating, value)

  /** Whether a full-screen window is iconified when it loses the input focus. */
  var iconifiesOnFocusLoss: Boolean
    get() = attribute("GlfwWindow.iconifiesOnFocusLoss", GlfwWindowAttribute.AutoIconify)
    set(value) = setAttribute("GlfwWindow.iconifiesOnFocusLoss", GlfwWindowAttribute.AutoIconify, value)

  /** Whether the window gets the input focus when it is shown. */
  var focusesOnShow: Boolean
    get() = attribute("GlfwWindow.focusesOnShow", GlfwWindowAttribute.FocusOnShow)
    set(value) = setAttribute("GlfwWindow.focusesOnShow", GlfwWindowAttribute.FocusOnShow, value)

  /** Whether mouse events pass through the window, which requires an undecorated window. */
  var passesMouseThrough: Boolean
    get() = attribute("GlfwWindow.passesMouseThrough", GlfwWindowAttribute.MousePassthrough)
    set(value) = setAttribute("GlfwWindow.passesMouseThrough", GlfwWindowAttribute.MousePassthrough, value)

  /** Whether the window has the input focus. */
  val isFocused: Boolean
    get() = attribute("GlfwWindow.isFocused", GlfwWindowAttribute.Focused)

  /** Whether the window is visible. */
  val isVisible: Boolean
    get() = attribute("GlfwWindow.isVisible", GlfwWindowAttribute.Visible)

  /** Whether the window is iconified; always `false` on Wayland, which does not tell it. */
  val isIconified: Boolean
    get() = attribute("GlfwWindow.isIconified", GlfwWindowAttribute.Iconified)

  /** Whether the window is maximized. */
  val isMaximized: Boolean
    get() = attribute("GlfwWindow.isMaximized", GlfwWindowAttribute.Maximized)

  /** Whether the cursor is over the content area, with no other window between. */
  val isHovered: Boolean
    get() = attribute("GlfwWindow.isHovered", GlfwWindowAttribute.Hovered)

  /** Whether the framebuffer is transparent. */
  val hasTransparentFramebuffer: Boolean
    get() = attribute("GlfwWindow.hasTransparentFramebuffer", GlfwWindowAttribute.TransparentFramebuffer)

  /** Shows the window. On Wayland, it becomes visible with its first frame. */
  fun show() = run("GlfwWindow.show", ::glfwShowWindow)

  /** Hides the window. */
  fun hide() = run("GlfwWindow.hide", ::glfwHideWindow)

  /** Brings the window to the front and gives it the input focus, which Wayland usually ignores. */
  fun focus() = run("GlfwWindow.focus", ::glfwFocusWindow)

  /** Iconifies the window. On Wayland, [restore] cannot undo it. */
  fun iconify() = run("GlfwWindow.iconify", ::glfwIconifyWindow)

  /** Maximizes the window. */
  fun maximize() = run("GlfwWindow.maximize", ::glfwMaximizeWindow)

  /** Restores the window after it was iconified or maximized. */
  fun restore() = run("GlfwWindow.restore", ::glfwRestoreWindow)

  /** Draws the attention of the user to the window, or to the application where windows do not support it. */
  fun requestAttention() = run("GlfwWindow.requestAttention", ::glfwRequestWindowAttention)

  /**
   * Sets the icon of the window. Not supported on macOS and Wayland, which use the icon of the application.
   *
   * @param images The icon in different sizes, from which the system selects the best ones;
   *   empty for the default icon.
   */
  fun setIcon(images: List<GlfwImage>) = run("GlfwWindow.setIcon") { glfwSetWindowIcon(it, images) }

  /**
   * Limits the size of the content area. On Wayland, it takes effect once the window is resized.
   *
   * @param minimum The minimum size in screen coordinates, or `null` for no minimum.
   * @param maximum The maximum size in screen coordinates, or `null` for no maximum.
   * @throws InvalidValueGlfwException If a limit is negative or the maximum is smaller than the minimum.
   */
  fun setSizeLimits(minimum: IntVector2?, maximum: IntVector2?) = run("GlfwWindow.setSizeLimits") {
    glfwSetWindowSizeLimits(it, minimum?.x, minimum?.y, maximum?.x, maximum?.y)
  }

  /**
   * Keeps the ratio between width and height of the content area.
   * On Wayland, it takes effect once the window is resized.
   *
   * @throws InvalidValueGlfwException If [numerator] or [denominator] is not positive.
   */
  fun setAspectRatio(numerator: Int, denominator: Int) = run("GlfwWindow.setAspectRatio") {
    glfwSetWindowAspectRatio(it, numerator, denominator)
  }

  /** Allows any ratio between width and height again. */
  fun clearAspectRatio() = run("GlfwWindow.clearAspectRatio") { glfwSetWindowAspectRatio(it) }

  /**
   * Closes the window. It has no effect if the window is closed already.
   *
   * A window closed in a callback counts as closed immediately,
   * and disappears when the call that invoked the callback returns.
   *
   * The context of the window must not be current on another thread.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred. The window is closed nevertheless.
   */
  final override fun close() {
    session.calls.checkMainThread("GlfwWindow.close")
    if (isClosed) return

    markClosed()
    session.forget(this)
    session.calls.release("GlfwWindow.close") { glfwDestroyWindow(openHandle) }
  }

  internal fun markClosed() {
    isClosed = true
  }

  private fun <T> attribute(operation: String, attribute: GlfwWindowAttribute<T>): T =
    run(operation) { glfwGetWindowAttrib(it, attribute) }

  private fun setAttribute(operation: String, attribute: GlfwSettableWindowAttribute, value: Boolean) =
    run(operation) { glfwSetWindowAttrib(it, attribute, value) }

  private fun <T> run(operation: String, nativeCall: (GlfwWindowHandle) -> T): T = session.calls.run(operation) {
    checkOpen(operation)
    nativeCall(openHandle)
  }

  private fun checkOpen(operation: String) {
    check(!isClosed) { "$operation was used after the window created as '$initialTitle' was closed" }
  }
}

/** A window with an OpenGL or OpenGL ES context, created by [Glfw.createWindow]. */
class GlfwContextWindow internal constructor(
  session: Glfw,
  handle: GlfwWindowHandle,
  title: String
) : GlfwWindow(session, handle, title)

/** A window without a context, created by [Glfw.createWindowWithoutContext]. */
class GlfwContextlessWindow internal constructor(
  session: Glfw,
  handle: GlfwWindowHandle,
  title: String
) : GlfwWindow(session, handle, title)
