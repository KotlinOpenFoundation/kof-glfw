package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.cinterop.*
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKey
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKeyAction
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwMouseButton
import io.github.kotlinopenfoundation.geometry.DoubleVector2
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.allocArrayOf
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// GLFW cannot inject input events, so these tests call the dispatch functions the native callbacks forward to.
@OptIn(ExperimentalForeignApi::class)
class GlfwInputCallbackTest {

  @Test
  fun `a key event is delivered with the mapped key and action and modifiers`() = withNullPlatformWindow { window ->
    val events = mutableListOf<List<Any>>()
    glfwSetKeyCallback(window) { _, key, scancode, action, mods -> events += listOf(key, scancode, action, mods.shift) }

    dispatchKeyEvent(window.pointer, GLFW_KEY_A, 30, GLFW_PRESS, GLFW_MOD_SHIFT)

    assertEquals(listOf<List<Any>>(listOf(GlfwKey.A, 30, GlfwKeyAction.Press, true)), events)
  }

  @Test
  fun `a key GLFW does not know is delivered as the unknown key`() = withNullPlatformWindow { window ->
    val keys = mutableListOf<GlfwKey>()
    glfwSetKeyCallback(window) { _, key, _, _, _ -> keys += key }

    dispatchKeyEvent(window.pointer, GLFW_KEY_UNKNOWN, 0, GLFW_RELEASE, 0)

    assertEquals(listOf(GlfwKey.Unknown), keys)
  }

  @Test
  fun `a key event with an unknown action fails the dispatching call`() = withNullPlatformWindow { window ->
    glfwSetKeyCallback(window) { _, _, _, _, _ -> }

    assertFailsWith<IllegalStateException> { glfwCall { dispatchKeyEvent(window.pointer, GLFW_KEY_A, 30, 99, 0) } }
  }

  @Test
  fun `a character event is delivered with its code point`() = withNullPlatformWindow { window ->
    val codepoints = mutableListOf<UInt>()
    glfwSetCharCallback(window) { _, codepoint -> codepoints += codepoint }

    dispatchCharEvent(window.pointer, 0x20ACu)

    assertEquals(listOf(0x20ACu), codepoints)
  }

  @Test
  fun `a mouse button event is delivered with the mapped button and action`() = withNullPlatformWindow { window ->
    val events = mutableListOf<List<Any>>()
    glfwSetMouseButtonCallback(window) { _, button, action, mods -> events += listOf(button, action, mods.control) }

    dispatchMouseButtonEvent(window.pointer, GLFW_MOUSE_BUTTON_RIGHT, GLFW_RELEASE, GLFW_MOD_CONTROL)

    assertEquals(listOf<List<Any>>(listOf(GlfwMouseButton.Right, GlfwKeyAction.Release, true)), events)
  }

  @Test
  fun `a cursor position event is delivered with the position`() = withNullPlatformWindow { window ->
    val positions = mutableListOf<DoubleVector2>()
    glfwSetCursorPosCallback(window) { _, x, y -> positions += DoubleVector2(x, y) }

    dispatchCursorPosEvent(window.pointer, 1.5, 2.5)

    assertEquals(listOf(DoubleVector2(1.5, 2.5)), positions)
  }

  @Test
  fun `a cursor enter event is delivered as a boolean`() = withNullPlatformWindow { window ->
    val enteredStates = mutableListOf<Boolean>()
    glfwSetCursorEnterCallback(window) { _, entered -> enteredStates += entered }

    dispatchCursorEnterEvent(window.pointer, GLFW_TRUE)
    dispatchCursorEnterEvent(window.pointer, GLFW_FALSE)

    assertEquals(listOf(true, false), enteredStates)
  }

  @Test
  fun `a scroll event is delivered with the offsets`() = withNullPlatformWindow { window ->
    val offsets = mutableListOf<DoubleVector2>()
    glfwSetScrollCallback(window) { _, x, y -> offsets += DoubleVector2(x, y) }

    dispatchScrollEvent(window.pointer, 0.0, -1.0)

    assertEquals(listOf(DoubleVector2(0.0, -1.0)), offsets)
  }

  /** X11 sends such an event if the dropped data contains only comments or empty lines. */
  @Test
  fun `a drop event without paths is ignored`() = withNullPlatformWindow { window ->
    val droppedPaths = mutableListOf<List<String>>()
    glfwSetDropCallback(window) { _, paths -> droppedPaths += paths }

    glfwCall { dispatchDropEvent(window.pointer, 0, null) }

    assertEquals(emptyList(), droppedPaths)
  }

  @Test
  fun `a drop event is delivered with the dropped paths`() = withNullPlatformWindow { window ->
    val droppedPaths = mutableListOf<List<String>>()
    glfwSetDropCallback(window) { _, paths -> droppedPaths += paths }

    memScoped {
      val paths = allocArrayOf(listOf("first.txt", "second.txt").map { it.cstr.ptr })
      dispatchDropEvent(window.pointer, 2, paths)
    }

    assertEquals(listOf(listOf("first.txt", "second.txt")), droppedPaths)
  }
}
