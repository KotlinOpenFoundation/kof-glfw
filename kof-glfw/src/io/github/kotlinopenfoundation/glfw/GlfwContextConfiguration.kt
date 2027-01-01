package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwContextCreationApi
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwContextReleaseBehavior
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwContextRobustness
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwOpenGLProfile
import io.github.kotlinopenfoundation.glfw.wrapper.glfwWindowHint
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint

/**
 * A version of OpenGL or OpenGL ES.
 *
 * @param major The major version number.
 * @param minor The minor version number.
 */
data class GlfwContextVersion(val major: Int, val minor: Int)

/** Configuration of the context of a new window, see [Glfw.createWindow]. */
sealed interface GlfwContextConfiguration {

  /** The lowest version the context must be compatible with. */
  val version: GlfwContextVersion

  /** The desired format of the default framebuffer. */
  val framebuffer: GlfwFramebufferConfiguration

  /**
   * The context whose objects, e.g. textures and buffers, the new one can use too, or `null` for none.
   * It must have been created with the same [creationApi],
   * and must not be current on another thread while the window is created.
   */
  val sharedWith: GlfwContext?

  /** The API used to create the context. */
  val creationApi: GlfwContextCreationApi

  /** How the context handles a reset of the graphics device, or `null` for no robustness. */
  val robustness: GlfwContextRobustness?

  /** What happens to pending commands when the context is detached, or `null` for the default of the platform. */
  val releaseBehavior: GlfwContextReleaseBehavior?

  /** Whether the context provides additional error and diagnostic reporting. */
  val isDebug: Boolean

  /** Whether the context reports no errors, so what would have caused one is undefined behavior. */
  val skipsErrorChecks: Boolean

  /**
   * An OpenGL context.
   *
   * macOS supports OpenGL 3.2 and later only with [GlfwOpenGLProfile.Core], and does not support 3.0 and 3.1.
   *
   * @param version The lowest version the context must be compatible with.
   *   For 1.0 GLFW attempts to provide the highest version available.
   * @param profile The profile of the context, or `null` for any; must be `null` for versions below 3.2.
   * @param isForwardCompatible Whether the functionality deprecated in [version] is removed; requires version 3.0.
   * @param allowsCocoaGraphicsSwitching macOS: whether the system may select the integrated graphics device.
   */
  data class OpenGL(
    override val version: GlfwContextVersion = GlfwContextVersion(1, 0),
    val profile: GlfwOpenGLProfile? = null,
    val isForwardCompatible: Boolean = false,
    override val framebuffer: GlfwFramebufferConfiguration = GlfwFramebufferConfiguration(),
    override val sharedWith: GlfwContext? = null,
    override val creationApi: GlfwContextCreationApi = GlfwContextCreationApi.Native,
    override val robustness: GlfwContextRobustness? = null,
    override val releaseBehavior: GlfwContextReleaseBehavior? = null,
    override val isDebug: Boolean = false,
    override val skipsErrorChecks: Boolean = false,
    val allowsCocoaGraphicsSwitching: Boolean = false
  ) : GlfwContextConfiguration

  /**
   * An OpenGL ES context.
   *
   * @param version The lowest version the context must be compatible with.
   */
  data class OpenGLES(
    override val version: GlfwContextVersion,
    override val framebuffer: GlfwFramebufferConfiguration = GlfwFramebufferConfiguration(),
    override val sharedWith: GlfwContext? = null,
    override val creationApi: GlfwContextCreationApi = GlfwContextCreationApi.Native,
    override val robustness: GlfwContextRobustness? = null,
    override val releaseBehavior: GlfwContextReleaseBehavior? = null,
    override val isDebug: Boolean = false,
    override val skipsErrorChecks: Boolean = false
  ) : GlfwContextConfiguration
}

internal fun GlfwContextConfiguration.applyHints() {
  when (this) {
    is GlfwContextConfiguration.OpenGL -> {
      glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.OpenGL)
      glfwWindowHint(GlfwWindowHint.OpenGLProfile, profile)
      glfwWindowHint(GlfwWindowHint.OpenGLForwardCompat, isForwardCompatible)
      glfwWindowHint(GlfwWindowHint.CocoaGraphicsSwitching, allowsCocoaGraphicsSwitching)
    }
    is GlfwContextConfiguration.OpenGLES -> glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.OpenGLES)
  }
  glfwWindowHint(GlfwWindowHint.ContextVersionMajor, version.major)
  glfwWindowHint(GlfwWindowHint.ContextVersionMinor, version.minor)
  glfwWindowHint(GlfwWindowHint.ContextCreationApi, creationApi)
  glfwWindowHint(GlfwWindowHint.ContextRobustness, robustness)
  glfwWindowHint(GlfwWindowHint.ContextReleaseBehavior, releaseBehavior)
  glfwWindowHint(GlfwWindowHint.ContextDebug, isDebug)
  glfwWindowHint(GlfwWindowHint.ContextNoError, skipsErrorChecks)
  framebuffer.applyHints()
}
