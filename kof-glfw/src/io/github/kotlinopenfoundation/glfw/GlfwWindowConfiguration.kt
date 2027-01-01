package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.glfwWindowHint
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint

/**
 * Configuration of a new window, see [Glfw.createWindow] and [Glfw.createWindowWithoutContext].
 *
 * It starts with the defaults of GLFW for each window.
 * Options for a single platform are ignored on the others.
 */
class GlfwWindowConfiguration internal constructor() {

  /** Whether the user can resize the window. */
  var isResizable: Boolean = true

  /** Whether the window is initially visible. */
  var isVisible: Boolean = true

  /** Whether the window has decorations such as a border and a title bar. */
  var isDecorated: Boolean = true

  /**
   * The monitor on which the window is in full screen, or `null` for a window on the desktop.
   *
   * The window gets the size of the monitor, which keeps its current video mode unless [fullScreenVideoMode] is set.
   * The mode can change nevertheless if the framebuffer has no color depth or another one,
   * see [GlfwFramebufferConfiguration].
   *
   * The window is always visible, so [isVisible] has no effect, and neither have [isFocused] and [isMaximized].
   * [isDecorated] and [isFloating] apply after it left the full screen.
   */
  var fullScreenMonitor: GlfwMonitor? = null

  /**
   * The video mode to which [fullScreenMonitor] switches, or `null` to keep its current one.
   *
   * The monitor switches to the supported mode closest to the color depth of the framebuffer,
   * the requested size and the requested refresh rate, in this order.
   * On Wayland, the mode never changes.
   */
  var fullScreenVideoMode: GlfwRequestedVideoMode? = null

  /** Whether the window gets the input focus when it is created. */
  var isFocused: Boolean = true

  /** Whether the window gets the input focus when it is shown. */
  var focusesOnShow: Boolean = true

  /**
   * Whether a full-screen window is iconified when it loses the input focus.
   * On X11 without a window manager supporting full screen (EWMH), losing it makes [Glfw.pollEvents] throw,
   * as GLFW cannot iconify the window then.
   */
  var iconifiesOnFocusLoss: Boolean = true

  /** Whether the window stays above other windows. */
  var isFloating: Boolean = false

  /** Whether the window is maximized when it is created. */
  var isMaximized: Boolean = false

  /** Whether the cursor is centered over a new full-screen window. */
  var centersCursor: Boolean = true

  /** Whether the framebuffer is transparent, if the system supports it. */
  var hasTransparentFramebuffer: Boolean = false

  /** Whether mouse events pass through the window, which requires an undecorated window. */
  var passesMouseThrough: Boolean = false

  /**
   * Whether the content area is resized with the content scale of the monitor,
   * where screen coordinates are pixels, such as on Windows and X11.
   */
  var scalesToMonitor: Boolean = false

  /**
   * Whether the framebuffer is resized with the content scale of the monitor,
   * where screen coordinates are not pixels, such as on macOS and Wayland.
   */
  var scalesFramebuffer: Boolean = true

  /**
   * The initial position of the content area in screen coordinates, or `null` to let the system select it.
   * Ignored on Wayland, where applications cannot position their windows.
   */
  var position: IntVector2? = null

  /** Windows: whether the window menu can be opened with Alt+Space. */
  var hasWin32KeyboardMenu: Boolean = false

  /** Windows: whether the window is shown as specified in the `STARTUPINFO` of the program. */
  var usesWin32StartupInfo: Boolean = false

  /** macOS: the name for saving the size and position of the window, or an empty string to not save them. */
  var cocoaFrameName: String = ""

  /** Wayland: the application ID of the window. */
  var waylandAppId: String = ""

  /** X11: the class part of the `WM_CLASS` property, which is set only together with [x11InstanceName]. */
  var x11ClassName: String = ""

  /** X11: the instance part of the `WM_CLASS` property, which is set only together with [x11ClassName]. */
  var x11InstanceName: String = ""

  internal fun applyHints() {
    glfwWindowHint(GlfwWindowHint.Resizable, isResizable)
    glfwWindowHint(GlfwWindowHint.Visible, isVisible)
    glfwWindowHint(GlfwWindowHint.Decorated, isDecorated)
    glfwWindowHint(GlfwWindowHint.Focused, isFocused)
    glfwWindowHint(GlfwWindowHint.FocusOnShow, focusesOnShow)
    glfwWindowHint(GlfwWindowHint.AutoIconify, iconifiesOnFocusLoss)
    glfwWindowHint(GlfwWindowHint.Floating, isFloating)
    glfwWindowHint(GlfwWindowHint.Maximized, isMaximized)
    glfwWindowHint(GlfwWindowHint.CenterCursor, centersCursor)
    glfwWindowHint(GlfwWindowHint.TransparentFramebuffer, hasTransparentFramebuffer)
    glfwWindowHint(GlfwWindowHint.MousePassthrough, passesMouseThrough)
    glfwWindowHint(GlfwWindowHint.ScaleToMonitor, scalesToMonitor)
    glfwWindowHint(GlfwWindowHint.ScaleFramebuffer, scalesFramebuffer)
    glfwWindowHint(GlfwWindowHint.PositionX, position?.x)
    glfwWindowHint(GlfwWindowHint.PositionY, position?.y)
    glfwWindowHint(GlfwWindowHint.Win32KeyboardMenu, hasWin32KeyboardMenu)
    glfwWindowHint(GlfwWindowHint.Win32ShowDefault, usesWin32StartupInfo)
    glfwWindowHint(GlfwWindowHint.CocoaFrameName, cocoaFrameName)
    glfwWindowHint(GlfwWindowHint.WaylandAppId, waylandAppId)
    glfwWindowHint(GlfwWindowHint.X11ClassName, x11ClassName)
    glfwWindowHint(GlfwWindowHint.X11InstanceName, x11InstanceName)
  }
}

/**
 * A video mode requested for a full-screen window, which gets the closest one its monitor supports.
 *
 * @param size The size in screen coordinates, which must be positive.
 * @param refreshRate The refresh rate in Hz, which must not be negative, or `null` for the highest one.
 * @throws IllegalArgumentException If [size] is not positive or [refreshRate] is negative.
 */
data class GlfwRequestedVideoMode(
  val size: IntVector2,
  val refreshRate: Int? = null
) {
  init {
    require(size.x > 0 && size.y > 0) { "The size of the video mode must be positive, got $size" }
    // GLFW accepts some negative ones, depending on the function, and then selects an unexpected mode
    require(refreshRate == null || refreshRate >= 0) { "The refresh rate must not be negative, got $refreshRate" }
  }
}
