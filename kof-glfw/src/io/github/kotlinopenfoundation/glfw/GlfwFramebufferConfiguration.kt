package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.glfwWindowHint
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint

/**
 * The desired format of the default framebuffer of a context.
 *
 * GLFW selects the closest available format, except for [isStereo] and [isDoubleBuffered], which must be met exactly.
 * `null` means no preference.
 *
 * @param redBits The bit depth of the red channel.
 * @param greenBits The bit depth of the green channel.
 * @param blueBits The bit depth of the blue channel.
 * @param alphaBits The bit depth of the alpha channel.
 * @param depthBits The bit depth of the depth buffer.
 * @param stencilBits The bit depth of the stencil buffer.
 * @param samples The number of samples for multisampling, `0` to disable it.
 * @param isSrgbCapable Whether the framebuffer supports sRGB rendering.
 * @param isStereo Whether the framebuffer supports stereoscopic rendering.
 * @param isDoubleBuffered Whether the framebuffer has a front and a back buffer.
 */
data class GlfwFramebufferConfiguration(
  val redBits: Int? = 8,
  val greenBits: Int? = 8,
  val blueBits: Int? = 8,
  val alphaBits: Int? = 8,
  val depthBits: Int? = 24,
  val stencilBits: Int? = 8,
  val samples: Int? = 0,
  val isSrgbCapable: Boolean = false,
  val isStereo: Boolean = false,
  val isDoubleBuffered: Boolean = true
) {
  internal fun applyHints() {
    glfwWindowHint(GlfwWindowHint.RedBits, redBits)
    glfwWindowHint(GlfwWindowHint.GreenBits, greenBits)
    glfwWindowHint(GlfwWindowHint.BlueBits, blueBits)
    glfwWindowHint(GlfwWindowHint.AlphaBits, alphaBits)
    glfwWindowHint(GlfwWindowHint.DepthBits, depthBits)
    glfwWindowHint(GlfwWindowHint.StencilBits, stencilBits)
    glfwWindowHint(GlfwWindowHint.Samples, samples)
    glfwWindowHint(GlfwWindowHint.SrgbCapable, isSrgbCapable)
    glfwWindowHint(GlfwWindowHint.Stereo, isStereo)
    glfwWindowHint(GlfwWindowHint.DoubleBuffer, isDoubleBuffered)
  }
}
