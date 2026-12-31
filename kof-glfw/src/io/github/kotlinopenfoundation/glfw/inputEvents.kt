package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKey
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKeyAction
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwModifierKey
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwMouseButton

/**
 * A key was pressed, repeated or released.
 *
 * @param key The physical key, named after its position on the US keyboard layout; [GlfwKey.Unknown] for special keys.
 * @param scancode The platform-specific code of the key, which identifies also unknown keys.
 * @param action What happened to the key.
 * @param modifiers The modifier keys held down.
 */
data class GlfwKeyEvent(
  val key: GlfwKey,
  val scancode: Int,
  val action: GlfwKeyAction,
  val modifiers: GlfwModifierKey
)

/**
 * A mouse button was pressed or released.
 *
 * @param button The mouse button.
 * @param action Whether it was pressed or released.
 * @param modifiers The modifier keys held down.
 */
data class GlfwMouseButtonEvent(
  val button: GlfwMouseButton,
  val action: GlfwKeyAction,
  val modifiers: GlfwModifierKey
)
