package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.PlatformErrorGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.glfwGetGammaRamp
import io.github.kotlinopenfoundation.glfw.wrapper.glfwSetGamma
import io.github.kotlinopenfoundation.glfw.wrapper.glfwSetGammaRamp
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwGammaRamp

/**
 * The gamma ramp of a monitor, see [GlfwMonitor.gamma].
 *
 * It is applied in addition to the gamma correction of the hardware, so a linear ramp is usually the right one.
 * Closing the session restores the original ramp, unless the monitor was disconnected before.
 *
 * Windows may refuse to read or change the ramp, e.g. for some drivers, which GLFW does not report.
 */
class GlfwMonitorGamma internal constructor(private val monitor: GlfwMonitor) {

  /**
   * The current gamma ramp, or `null` if the monitor has none although the platform supports it.
   *
   * @throws PlatformErrorGlfwException If a platform-specific error occurred,
   *   e.g. because an X11 server does not support gamma ramps.
   */
  val ramp: GlfwGammaRamp?
    get() = monitor.run("GlfwMonitorGamma.ramp", ::glfwGetGammaRamp)

  /**
   * Sets the gamma ramp.
   *
   * @param ramp The new ramp, which must have the size of the current one.
   * @throws IllegalArgumentException If the size is different or the monitor has no ramp.
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   */
  fun setRamp(ramp: GlfwGammaRamp) = monitor.run("GlfwMonitorGamma.setRamp") {
    // GLFW does not check it on old X11 servers, where it is an error that ends the process
    val currentSize = glfwGetGammaRamp(it)?.size ?: 0
    require(ramp.size == currentSize) { "The gamma ramp of $monitor has $currentSize entries, not ${ramp.size}" }
    glfwSetGammaRamp(it, ramp)
  }

  /**
   * Sets a gamma ramp calculated from [exponent], where 1 is a linear one.
   *
   * @throws InvalidValueGlfwException If [exponent] is not a finite positive number or the monitor has no ramp.
   * @throws PlatformErrorGlfwException If a platform-specific error occurred.
   */
  fun setExponent(exponent: Float) = monitor.run("GlfwMonitorGamma.setExponent") { glfwSetGamma(it, exponent) }
}

/** Whether applications can read and change gamma ramps. GLFW has no query for it. */
internal val GlfwPlatform.supportsMonitorGamma: Boolean
  get() = this != GlfwPlatform.Wayland
