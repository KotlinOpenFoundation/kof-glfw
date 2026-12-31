package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwAnglePlatformType
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwWaylandLibDecor
import io.github.kotlinopenfoundation.glfw.wrapper.glfwInitHint
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwInitHint

/**
 * Configuration of a session, see [Glfw.initialize].
 *
 * Options for a single platform are ignored on the others.
 */
class GlfwConfiguration internal constructor() {

  /** The platform to use, or `null` to let GLFW select it. */
  var platform: GlfwPlatform? = null

  /** The rendering backend of ANGLE, if it is used for OpenGL ES. */
  var anglePlatformType: GlfwAnglePlatformType = GlfwAnglePlatformType.None

  /** macOS: whether the current directory is changed to `Contents/Resources` of the application bundle. */
  var changesToCocoaResources: Boolean = true

  /** macOS: whether the main menu and the dock icon are created. */
  var createsCocoaMenuBar: Boolean = true

  /** Wayland: whether libdecor is used for window decorations. */
  var waylandLibDecor: GlfwWaylandLibDecor = GlfwWaylandLibDecor.Prefer

  /** X11: whether Vulkan surfaces are created with XCB instead of Xlib. */
  var usesX11XcbVulkanSurface: Boolean = true

  /** Sets all hints, as GLFW keeps the ones of an earlier session. */
  internal fun applyHints() {
    glfwInitHint(GlfwInitHint.Platform, platform)
    glfwInitHint(GlfwInitHint.AnglePlatformType, anglePlatformType)
    glfwInitHint(GlfwInitHint.CocoaChdirResources, changesToCocoaResources)
    glfwInitHint(GlfwInitHint.CocoaMenubar, createsCocoaMenuBar)
    glfwInitHint(GlfwInitHint.WaylandLibDecor, waylandLibDecor)
    glfwInitHint(GlfwInitHint.X11XcbVulkanSurface, usesX11XcbVulkanSurface)
    // hats are reported separately, so they do not need to appear as buttons too
    glfwInitHint(GlfwInitHint.JoystickHatButtons, false)
  }
}
