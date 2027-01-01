package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.DoubleVector2
import io.github.kotlinopenfoundation.geometry.FloatVector2
import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.*
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwCursorMode
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKey
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKeyAction
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwMouseButton
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.exception.*
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwImage
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwMonitorHandle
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
 * Unless documented otherwise, actions the platform does not support throw a [FeatureUnavailableGlfwException].
 */
sealed class GlfwWindow(
  private val session: Glfw,
  internal val openHandle: GlfwWindowHandle,
  internal val initialTitle: String
) : AutoCloseable {

  /** Whether this window was closed, by itself or with its session. Can be used on any thread. */
  @Volatile
  var isClosed: Boolean = false
    private set

  private val eventOwner = object : CallbackEventSource.Owner {
    override val isClosed get() = this@GlfwWindow.isClosed
    override fun checkMainThread(operation: String) = session.calls.checkMainThread(operation)
    override fun runCall(operation: String, nativeCall: () -> Unit) = run(operation) { nativeCall() }
    override fun runCallback(callback: () -> Unit) = session.calls.runCallback(callback)
  }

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
   * Setting a callback with them replaces all listeners of its event, including ones added later.
   * Such a callback must not use this module while the application calls the wrapper directly.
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

  /**
   * The placement of the window on the desktop,
   * or `null` on Wayland, where applications can neither read nor change the position of their windows.
   */
  val placement: GlfwWindowPlacement? =
    if (session.platform.supportsWindowPlacement) GlfwWindowPlacement(this) else null

  /** The monitor on which the window is in full screen, or `null` if it is not. */
  val fullScreenMonitor: GlfwMonitor?
    get() = run("GlfwWindow.fullScreenMonitor") { glfwGetWindowMonitor(it)?.let(session.connectedMonitors::get) }

  /** The new [size] after the window was resized. */
  val sizeChanges: GlfwEventSource<IntVector2> = eventSource("GlfwWindow.sizeChanges") { handle, emit ->
    glfwSetWindowSizeCallback(handle) { _, width, height -> emit(IntVector2(width, height)) }
  }

  /** The new [framebufferSize] after it changed. */
  val framebufferSizeChanges: GlfwEventSource<IntVector2> =
    eventSource("GlfwWindow.framebufferSizeChanges") { handle, emit ->
      glfwSetFramebufferSizeCallback(handle) { _, width, height -> emit(IntVector2(width, height)) }
    }

  /** The new [contentScale] after it changed, e.g. because the window was moved to another monitor. */
  val contentScaleChanges: GlfwEventSource<FloatVector2> =
    eventSource("GlfwWindow.contentScaleChanges") { handle, emit ->
      glfwSetWindowContentScaleCallback(handle) { _, x, y -> emit(FloatVector2(x, y)) }
    }

  /**
   * The user requested to close the window, e.g. with its close button.
   *
   * [shouldClose] is `true` already; a listener can set it to `false` to keep the window open.
   * Setting [shouldClose] sends no event.
   */
  val closeRequests: GlfwEventSource<Unit> = eventSource("GlfwWindow.closeRequests") { handle, emit ->
    glfwSetWindowCloseCallback(handle) { emit(Unit) }
  }

  /**
   * The content of the window has to be drawn again.
   *
   * Drawing in a listener keeps the window up to date while the user resizes it,
   * which blocks [Glfw.pollEvents] on some platforms.
   */
  val refreshRequests: GlfwEventSource<Unit> = eventSource("GlfwWindow.refreshRequests") { handle, emit ->
    glfwSetWindowRefreshCallback(handle) { emit(Unit) }
  }

  /**
   * The new value of [isFocused] after it changed.
   *
   * After the window lost the focus, release events are sent for all pressed keys and mouse buttons.
   */
  val focusChanges: GlfwEventSource<Boolean> = eventSource("GlfwWindow.focusChanges") { handle, emit ->
    glfwSetWindowFocusCallback(handle) { _, isFocused -> emit(isFocused) }
  }

  /** The new value of [isIconified] after it changed; not sent on Wayland, which does not tell it. */
  val iconifyChanges: GlfwEventSource<Boolean> = eventSource("GlfwWindow.iconifyChanges") { handle, emit ->
    glfwSetWindowIconifyCallback(handle) { _, isIconified -> emit(isIconified) }
  }

  /** The new value of [isMaximized] after it changed. */
  val maximizeChanges: GlfwEventSource<Boolean> = eventSource("GlfwWindow.maximizeChanges") { handle, emit ->
    glfwSetWindowMaximizeCallback(handle) { _, isMaximized -> emit(isMaximized) }
  }

  /** Keys that were pressed, repeated or released. Use [textInput] for entering text. */
  val keyEvents: GlfwEventSource<GlfwKeyEvent> = eventSource("GlfwWindow.keyEvents") { handle, emit ->
    glfwSetKeyCallback(handle) { _, key, scancode, action, modifiers ->
      emit(GlfwKeyEvent(key, scancode, action, modifiers))
    }
  }

  /** The Unicode code points of entered text, according to the keyboard layout of the user. */
  val textInput: GlfwEventSource<UInt> = eventSource("GlfwWindow.textInput") { handle, emit ->
    glfwSetCharCallback(handle) { _, codePoint -> emit(codePoint) }
  }

  /** Mouse buttons that were pressed or released. */
  val mouseButtonEvents: GlfwEventSource<GlfwMouseButtonEvent> =
    eventSource("GlfwWindow.mouseButtonEvents") { handle, emit ->
      glfwSetMouseButtonCallback(handle) { _, button, action, modifiers ->
        emit(GlfwMouseButtonEvent(button, action, modifiers))
      }
    }

  /** The new [cursorPosition] after the user moved the cursor. */
  val cursorMoves: GlfwEventSource<DoubleVector2> = eventSource("GlfwWindow.cursorMoves") { handle, emit ->
    glfwSetCursorPosCallback(handle) { _, x, y -> emit(DoubleVector2(x, y)) }
  }

  /** Whether the cursor entered (`true`) or left (`false`) the content area. */
  val cursorHoverChanges: GlfwEventSource<Boolean> = eventSource("GlfwWindow.cursorHoverChanges") { handle, emit ->
    glfwSetCursorEnterCallback(handle) { _, isHovered -> emit(isHovered) }
  }

  /** The offsets of scrolling with a mouse wheel or touchpad; a mouse wheel usually has only a vertical offset. */
  val scrolls: GlfwEventSource<DoubleVector2> = eventSource("GlfwWindow.scrolls") { handle, emit ->
    glfwSetScrollCallback(handle) { _, x, y -> emit(DoubleVector2(x, y)) }
  }

  /**
   * The paths of files and directories that were dropped on the window.
   *
   * They come from another application, so they may not exist.
   * On X11 and Wayland, it can also drop other addresses, e.g. of web pages.
   */
  val fileDrops: GlfwEventSource<List<String>> = eventSource("GlfwWindow.fileDrops") { handle, emit ->
    glfwSetDropCallback(handle) { _, paths -> emit(paths) }
  }

  /**
   * The position of the cursor in screen coordinates, relative to the upper-left corner of the content area.
   *
   * It is unlimited while the cursor is disabled.
   * Setting it has no effect unless the window has the input focus.
   * On Wayland, it can be set only while the cursor is disabled.
   */
  var cursorPosition: DoubleVector2
    get() = run("GlfwWindow.cursorPosition", ::glfwGetCursorPos)
    set(value) = run("GlfwWindow.cursorPosition") { glfwSetCursorPos(it, value) }

  private var selectedCursor: GlfwCursor? = null

  /**
   * The cursor shown over the content area, or `null` for the default one.
   *
   * It is visible only while [cursorMode] is [GlfwCursorMode.Normal] or [GlfwCursorMode.Captured].
   * Closing the cursor sets it to `null`.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred while setting it.
   */
  var cursor: GlfwCursor?
    get() = run("GlfwWindow.cursor") { selectedCursor?.takeUnless(GlfwCursor::isClosed) }
    set(value) = run("GlfwWindow.cursor") {
      val cursorHandle = value?.checkedHandle("GlfwWindow.cursor")
      // GLFW keeps it also if showing it fails
      selectedCursor = value
      glfwSetCursor(it, cursorHandle)
    }

  /**
   * Whether the cursor is visible and can leave the window.
   *
   * If setting a mode fails because the platform does not support it, the previous one remains.
   * On Wayland, GLFW may notice this only when the cursor enters the window;
   * then processing the events throws the exception.
   *
   * @throws FeatureNotImplementedGlfwException If it is set to [GlfwCursorMode.Captured] on macOS.
   * @throws FeatureUnavailableGlfwException If it is set to [GlfwCursorMode.Disabled] on Wayland
   *   and the compositor does not support it.
   */
  var cursorMode: GlfwCursorMode
    get() = inputMode("GlfwWindow.cursorMode", GlfwInputMode.Cursor)
    set(value) = run("GlfwWindow.cursorMode") {
      val previousMode = glfwGetInputMode(it, GlfwInputMode.Cursor)
      try {
        glfwSetInputMode(it, GlfwInputMode.Cursor, value)
      } catch (failure: GlfwException) {
        // GLFW stores also a mode it does not support; after other errors, the new mode may be in effect
        if (failure.isUnsupportedFeature) {
          runCatching { glfwSetInputMode(it, GlfwInputMode.Cursor, previousMode) }.onFailure(failure::addSuppressed)
        }
        throw failure
      }
    }

  /** Whether [isPressed] returns `true` once for a key that was pressed and released since the last call. */
  var hasStickyKeys: Boolean
    get() = inputMode("GlfwWindow.hasStickyKeys", GlfwInputMode.StickyKeys)
    set(value) = setInputMode("GlfwWindow.hasStickyKeys", GlfwInputMode.StickyKeys, value)

  /** Whether [isPressed] returns `true` once for a mouse button that was pressed and released since the last call. */
  var hasStickyMouseButtons: Boolean
    get() = inputMode("GlfwWindow.hasStickyMouseButtons", GlfwInputMode.StickyMouseButtons)
    set(value) = setInputMode("GlfwWindow.hasStickyMouseButtons", GlfwInputMode.StickyMouseButtons, value)

  /** Whether the modifiers of events include the state of Caps Lock and Num Lock. */
  var reportsLockKeys: Boolean
    get() = inputMode("GlfwWindow.reportsLockKeys", GlfwInputMode.LockKeyMods)
    set(value) = setInputMode("GlfwWindow.reportsLockKeys", GlfwInputMode.LockKeyMods, value)

  /**
   * Whether the motion of the mouse is reported without scaling and acceleration while the cursor is disabled.
   *
   * @throws PlatformErrorGlfwException If it is enabled although [Glfw.isRawMouseMotionSupported] is `false`.
   */
  var usesRawMouseMotion: Boolean
    get() = inputMode("GlfwWindow.usesRawMouseMotion", GlfwInputMode.RawMouseMotion)
    set(value) = run("GlfwWindow.usesRawMouseMotion") {
      // without support it is always disabled, but GLFW refuses even disabling it
      if (value || glfwRawMouseMotionSupported()) glfwSetInputMode(it, GlfwInputMode.RawMouseMotion, value)
    }

  /**
   * Returns whether [key] is held down, according to the events processed so far.
   *
   * @throws InvalidEnumValueGlfwException If [key] is [GlfwKey.Unknown].
   */
  fun isPressed(key: GlfwKey): Boolean =
    run("GlfwWindow.isPressed") { glfwGetKey(it, key) } == GlfwKeyAction.Press

  /** Returns whether [button] is held down, according to the events processed so far. */
  fun isPressed(button: GlfwMouseButton): Boolean =
    run("GlfwWindow.isPressed") { glfwGetMouseButton(it, button) } == GlfwKeyAction.Press

  /**
   * Shows the window. On Wayland, it becomes visible with its first frame.
   * It has no effect in full screen, where the window is always visible.
   */
  fun show() = run("GlfwWindow.show", ::glfwShowWindow)

  /** Hides the window. It has no effect in full screen. */
  fun hide() = run("GlfwWindow.hide", ::glfwHideWindow)

  /** Brings the window to the front and gives it the input focus, which Wayland usually ignores. */
  fun focus() = run("GlfwWindow.focus", ::glfwFocusWindow)

  /** Iconifies the window. On Wayland, [restore] cannot undo it. */
  fun iconify() = run("GlfwWindow.iconify", ::glfwIconifyWindow)

  /** Maximizes the window. It has no effect in full screen. */
  fun maximize() = run("GlfwWindow.maximize", ::glfwMaximizeWindow)

  /** Restores the window after it was iconified or maximized. */
  fun restore() = run("GlfwWindow.restore", ::glfwRestoreWindow)

  /**
   * Makes the window full screen on [monitor] without changing the current video mode of the monitor,
   * or moves a full-screen window to it.
   *
   * The mode can change nevertheless if the window was created without a color depth or with another one,
   * see [GlfwFramebufferConfiguration].
   *
   * On macOS, entering and leaving full screen process the pending events, also in a listener.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   *   The window can be in full screen nevertheless, see [fullScreenMonitor].
   */
  fun enterFullScreen(monitor: GlfwMonitor) = enterFullScreen(monitor, ::currentVideoMode)

  /**
   * Makes the window full screen on [monitor], or changes the monitor or video mode of a full-screen window.
   *
   * The monitor switches to the supported video mode closest to the parameters,
   * and back while the window is iconified or after it left the full screen.
   * On Wayland, the mode does not change, and the window gets the size of the monitor instead of [size].
   *
   * @param size The size of the video mode in screen coordinates.
   * @param refreshRate The refresh rate of the video mode in Hz, or `null` for the highest one.
   * @throws IllegalArgumentException If [size] is not positive or [refreshRate] is negative.
   * @throws PlatformErrorGlfwException If a platform-specific error occurred, e.g. because the mode could not be set.
   *   The window can be in full screen nevertheless, see [fullScreenMonitor].
   */
  fun enterFullScreen(monitor: GlfwMonitor, size: IntVector2, refreshRate: Int? = null) {
    val videoMode = GlfwRequestedVideoMode(size, refreshRate)
    enterFullScreen(monitor) { videoMode }
  }

  @OptIn(GlfwNativeInterop::class)
  private fun enterFullScreen(monitor: GlfwMonitor, selectVideoMode: (GlfwMonitorHandle) -> GlfwRequestedVideoMode) =
    run("GlfwWindow.enterFullScreen") {
      val monitorHandle = monitor.fullScreenHandle("GlfwWindow.enterFullScreen")
      if (session.platform.showsWindowInFullScreen || isVisible) {
        setFullScreen(monitorHandle, selectVideoMode(monitorHandle))
        return@run
      }

      // one call, so that a listener failing while the window is shown does not keep it out of full screen
      glfwNativeCall {
        // before, as GLFW shows no window in full screen
        glfwShowWindow(it)
        // showing it processes events on Wayland, which can disconnect the monitor
        val currentHandle = monitor.fullScreenHandle("GlfwWindow.enterFullScreen")
        setFullScreen(currentHandle, selectVideoMode(currentHandle))
      }
    }

  private fun setFullScreen(monitor: GlfwMonitorHandle, videoMode: GlfwRequestedVideoMode) =
    glfwSetWindowMonitor(openHandle, monitor, IntVector2(0, 0), videoMode.size, videoMode.refreshRate)

  /**
   * Moves the window from full screen to the desktop.
   * If it is not in full screen, it is only resized and moved to [position].
   *
   * GLFW does not remember the size and position the window had before.
   * On X11, some window managers maximize a window that was created in full screen, instead of giving it [size].
   *
   * @param size The size of the content area in screen coordinates.
   * @param position The position of the upper-left corner of the content area in screen coordinates.
   *   If it is `null`, the window is centered on the monitor it leaves,
   *   or stays where it is if it is not in full screen.
   *   Ignored on Wayland, where applications cannot position their windows.
   * @throws IllegalArgumentException If [size] is not positive.
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   *   The window can have left the full screen nevertheless, see [fullScreenMonitor].
   */
  fun leaveFullScreen(size: IntVector2, position: IntVector2? = null) {
    require(size.x > 0 && size.y > 0) { "The size of the window must be positive, got $size" }
    run("GlfwWindow.leaveFullScreen") {
      val monitor = fullScreenMonitor
      when {
        position != null -> glfwSetWindowMonitor(it, monitor = null, position, size)
        monitor != null -> leaveToCenter(monitor, size)
        else -> glfwSetWindowSize(it, size)
      }
    }
  }

  @OptIn(GlfwNativeInterop::class)
  private fun leaveToCenter(monitor: GlfwMonitor, size: IntVector2) {
    // one call, so that a listener failing while the window leaves the full screen does not keep it from being moved
    glfwNativeCall {
      glfwSetWindowMonitor(openHandle, monitor = null, IntVector2(0, 0), size)
      // only now, as the monitor switched back to its video mode; macOS processes events, which can disconnect it
      if (placement != null && monitor.isConnected) centerOn(monitor, size)
    }
  }

  /** Centers the content area of [size], but keeps the title bar of a large window on the monitor, except on X11. */
  private fun centerOn(monitor: GlfwMonitor, size: IntVector2) {
    val corner = monitor.position
    val mode = monitor.videoMode
    // X11 knows the frame only later, and asking for it now fails with some window managers
    val frame = if (session.platform == GlfwPlatform.X11) null else glfwGetWindowFrameSize(openHandle)
    val left = ((mode.width - size.x) / 2).coerceAtLeast(frame?.left ?: 0)
    val top = ((mode.height - size.y) / 2).coerceAtLeast(frame?.top ?: 0)
    glfwSetWindowPos(openHandle, IntVector2(corner.x + left, corner.y + top))
  }

  /**
   * Leaves the full screen if the window is on the monitor with [handle], which GLFW is about to free.
   *
   * It must be called in a callback, also for a window that a listener closed meanwhile,
   * as GLFW destroys that one only later.
   */
  internal fun leaveDisconnectedMonitor(handle: GlfwMonitorHandle) {
    if (glfwGetWindowMonitor(openHandle) != handle) return

    // an iconified window has no size on Windows, which GLFW refuses
    val size = glfwGetWindowSize(openHandle).let { IntVector2(it.x.coerceAtLeast(1), it.y.coerceAtLeast(1)) }
    glfwSetWindowMonitor(openHandle, monitor = null, IntVector2(0, 0), size)
    if (placement != null) {
      // where GLFW moves it too, so that the title bar is visible
      val frame = glfwGetWindowFrameSize(openHandle)
      glfwSetWindowPos(openHandle, IntVector2(frame.left, frame.top))
    }
  }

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
   * A window closed in a listener counts as closed immediately and gets no more events.
   * It disappears when the call that caused the event returns,
   * or with the next call allowed only on the main thread if the system sent the event without one.
   *
   * @throws IllegalStateException If the context of the window is current on another thread,
   *   or on one that ended without detaching it.
   * @throws PlatformErrorGlfwException If a platform-specific error occurred. The window is closed nevertheless.
   */
  final override fun close() {
    session.calls.checkMainThread("GlfwWindow.close")
    if (isClosed) return
    checkContextNotCurrentElsewhere("GlfwWindow.close")

    markClosed()
    session.calls.release("GlfwWindow.close") {
      session.forget(this)
      glfwDestroyWindow(openHandle)
    }
  }

  /** The context for the rules of closing a window, or `null` if there is none. */
  internal abstract val contextOrNull: GlfwContext?

  internal fun checkContextNotCurrentElsewhere(operation: String) {
    contextOrNull?.checkNotCurrentElsewhere(operation)
  }

  internal fun markClosed() {
    isClosed = true
    contextOrNull?.forgetThread()
  }

  private fun <T> attribute(operation: String, attribute: GlfwWindowAttribute<T>): T =
    run(operation) { glfwGetWindowAttrib(it, attribute) }

  private fun setAttribute(operation: String, attribute: GlfwSettableWindowAttribute, value: Boolean) =
    run(operation) { glfwSetWindowAttrib(it, attribute, value) }

  private fun <T> inputMode(operation: String, mode: GlfwInputMode<T>): T =
    run(operation) { glfwGetInputMode(it, mode) }

  private fun <T : Any> setInputMode(operation: String, mode: GlfwInputMode<T>, value: T) =
    run(operation) { glfwSetInputMode(it, mode, value) }

  internal fun <T> eventSource(
    operation: String,
    setCallback: (GlfwWindowHandle, emit: (T) -> Unit) -> Unit
  ): GlfwEventSource<T> = CallbackEventSource(eventOwner, operation) { emit -> setCallback(openHandle, emit) }

  internal fun <T> run(operation: String, nativeCall: (GlfwWindowHandle) -> T): T = session.calls.run(operation) {
    checkOpen(operation)
    nativeCall(openHandle)
  }

  internal fun checkOpen(operation: String) {
    check(!isClosed) { "$operation was used after the window created as '$initialTitle' was closed" }
  }
}

/** Whether entering full screen shows a hidden window. GLFW has no query for it. */
internal val GlfwPlatform.showsWindowInFullScreen: Boolean
  get() = this != GlfwPlatform.Cocoa && this != GlfwPlatform.Wayland

private val GlfwException.isUnsupportedFeature: Boolean
  get() = this is FeatureUnavailableGlfwException || this is FeatureNotImplementedGlfwException

/** A window with an OpenGL or OpenGL ES context, created by [Glfw.createWindow]. */
class GlfwContextWindow internal constructor(
  session: Glfw,
  handle: GlfwWindowHandle,
  title: String
) : GlfwWindow(session, handle, title) {

  /**
   * The context for drawing in this window, which has to be made current first.
   * Can be used on any thread.
   */
  val context: GlfwContext = GlfwContext(this)

  internal override val contextOrNull: GlfwContext get() = context
}

/** A window without a context, created by [Glfw.createWindowWithoutContext]. */
class GlfwContextlessWindow internal constructor(
  session: Glfw,
  handle: GlfwWindowHandle,
  title: String
) : GlfwWindow(session, handle, title) {

  internal override val contextOrNull: GlfwContext? get() = null
}
