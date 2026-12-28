package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.cinterop.*
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwCursorMode
import io.github.kotlinopenfoundation.glfw.wrapper.hints.enumFromGlfwInt
import io.github.kotlinopenfoundation.glfw.wrapper.hints.isGlfwTrue
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * Input modes of a window for [glfwGetInputMode] and [glfwSetInputMode].
 *
 * See the [GLFW input guide](https://www.glfw.org/docs/3.4/input_guide.html) for details.
 *
 * @param T The Kotlin type of the input mode value.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
sealed class GlfwInputMode<T>(
  internal val glfwConstant: Int,
  internal val fromGlfwInt: (Int) -> T
) {
  /** How the cursor behaves over the window. */
  data object Cursor : GlfwInputMode<GlfwCursorMode>(GLFW_CURSOR, { enumFromGlfwInt<GlfwCursorMode>(it) })

  /** Whether a key press is remembered until polled with [glfwGetKey], even if released in between. */
  data object StickyKeys : GlfwInputMode<Boolean>(GLFW_STICKY_KEYS, ::isGlfwTrue)

  /** Whether a mouse button press is remembered until polled with [glfwGetMouseButton], even if released in between. */
  data object StickyMouseButtons : GlfwInputMode<Boolean>(GLFW_STICKY_MOUSE_BUTTONS, ::isGlfwTrue)

  /**
   * Whether the modifier bits passed to callbacks include the state of Caps Lock and Num Lock.
   *
   * @since GLFW 3.3
   */
  data object LockKeyMods : GlfwInputMode<Boolean>(GLFW_LOCK_KEY_MODS, ::isGlfwTrue)

  /**
   * Whether raw (unscaled and unaccelerated) mouse motion is used while the cursor is disabled.
   *
   * @since GLFW 3.3
   */
  data object RawMouseMotion : GlfwInputMode<Boolean>(GLFW_RAW_MOUSE_MOTION, ::isGlfwTrue)
}
