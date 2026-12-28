package io.github.kotlinopenfoundation.glfw.wrapper.hints

import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_FALSE
import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_TRUE
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwValue
import kotlinx.cinterop.ExperimentalForeignApi

/**
 * Maps a hint, attribute or input mode value to the corresponding GLFW integer.
 *
 * - `Boolean` -> `GLFW_TRUE` / `GLFW_FALSE`
 * - `Int` -> direct value
 * - [GlfwValue] -> [GlfwValue.glfwValue]
 */
@OptIn(ExperimentalForeignApi::class)
internal fun mapToGlfwInt(value: Any): Int = when (value) {
  is Boolean -> if (value) GLFW_TRUE else GLFW_FALSE
  is Int -> value
  is GlfwValue -> value.glfwValue
  else -> error("Unsupported hint value type: ${value::class.simpleName}")
}

@OptIn(ExperimentalForeignApi::class)
internal fun isGlfwTrue(value: Int): Boolean = GLFW_TRUE == value

/** Maps a GLFW integer returned by an attribute or input mode query to the enum entry with that value. */
internal inline fun <reified E> enumFromGlfwInt(value: Int): E where E : Enum<E>, E : GlfwValue =
  checkNotNull(enumValues<E>().find { it.glfwValue == value }) { "GLFW returned unknown ${E::class.simpleName} value $value" }

/** Like [enumFromGlfwInt], but maps the "any"/"none" value [unsetValue] to `null`. */
internal inline fun <reified E> enumFromGlfwIntOrNull(value: Int, unsetValue: Int): E? where E : Enum<E>, E : GlfwValue =
  if (value == unsetValue) null else enumFromGlfwInt<E>(value)
