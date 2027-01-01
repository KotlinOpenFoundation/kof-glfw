package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.GlfwNativeInterop
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwStandardCursorShape
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwImage
import kotlin.test.*

private val IMAGE = GlfwImage(4, 2, ByteArray(4 * 2 * 4))

@OptIn(GlfwNativeInterop::class)
class GlfwCursorTest {

  @Test
  fun `a window has the default cursor until another one is set`() = withNullPlatformWindow { glfw, window ->
    val cursor = glfw.createCursor(IMAGE, IntVector2(3, 1))
    assertNull(window.cursor)

    window.cursor = cursor
    assertSame(cursor, window.cursor)

    window.cursor = null
    assertNull(window.cursor)
  }

  @Test
  fun `several windows can use a cursor`() = withNullPlatformSession { glfw ->
    val windows = List(2) { glfw.createTestWindow() }
    val cursor = glfw.createStandardCursorOrNull(GlfwStandardCursorShape.PointingHand)

    windows.forEach { it.cursor = cursor }

    assertNotNull(cursor)
    windows.forEach { assertSame(cursor, it.cursor) }
  }

  @Test
  fun `a hot spot outside of the image is refused`() = withNullPlatformSession { glfw ->
    for (hotSpot in listOf(IntVector2(4, 0), IntVector2(0, 2), IntVector2(-1, 0), IntVector2(0, -1))) {
      assertFailsWith<IllegalArgumentException> { glfw.createCursor(IMAGE, hotSpot) }
    }
  }

  /** Uses the platform of the test machine, as the Null platform has all of them. */
  @Test
  fun `standard cursors the system does not have cause no failure`(): Unit = Glfw.initialize().use { glfw ->
    for (shape in GlfwStandardCursorShape.entries) {
      val cursor = glfw.createStandardCursorOrNull(shape)
      assertTrue(cursor == null || !cursor.isClosed)
    }
    assertTrue(glfw.createStandardCursorOrNull(GlfwStandardCursorShape.Arrow) != null)
  }

  @Test
  fun `closing a cursor selects the default one`() = withNullPlatformWindow { glfw, window ->
    val cursor = glfw.createCursor(IMAGE, IntVector2(0, 0))
    window.cursor = cursor

    cursor.close()
    cursor.close()

    assertTrue(cursor.isClosed)
    assertNull(window.cursor)
  }

  @Test
  fun `a closed cursor is refused and the previous one kept`() = withNullPlatformWindow { glfw, window ->
    val previous = glfw.createCursor(IMAGE, IntVector2(0, 0))
    val closed = glfw.createCursor(IMAGE, IntVector2(0, 0)).apply(GlfwCursor::close)
    window.cursor = previous

    val failure = assertFailsWith<IllegalStateException> { window.cursor = closed }

    assertEquals("GlfwWindow.cursor was used with a closed cursor", failure.message)
    assertSame(previous, window.cursor)
    assertFailsWith<IllegalStateException> { closed.handle }
  }

  @Test
  fun `a cursor can be closed in a listener`() = withNullPlatformWindow { glfw, window ->
    val cursor = glfw.createCursor(IMAGE, IntVector2(0, 0))
    val next = glfw.createCursor(IMAGE, IntVector2(0, 0))
    window.cursor = cursor
    var cursorAfterClosing: GlfwCursor? = cursor
    window.sizeChanges.listen {
      cursor.close()
      cursorAfterClosing = window.cursor
      window.cursor = next
    }

    window.size = IntVector2(400, 300)

    assertTrue(cursor.isClosed)
    assertNull(cursorAfterClosing)
    assertSame(next, window.cursor)
  }

  @Test
  fun `closing the session closes its cursors`() {
    val glfw = Glfw.initialize { platform = GlfwPlatform.Null }
    val cursor = glfw.createCursor(IMAGE, IntVector2(0, 0))
    val standardCursor = glfw.createStandardCursorOrNull(GlfwStandardCursorShape.Arrow)

    glfw.close()
    cursor.close()

    assertTrue(cursor.isClosed)
    assertEquals(true, standardCursor?.isClosed)
    assertFailsWith<IllegalStateException> { glfw.createCursor(IMAGE, IntVector2(0, 0)) }
    assertFailsWith<IllegalStateException> { glfw.createStandardCursorOrNull(GlfwStandardCursorShape.Arrow) }
  }

  @Test
  fun `a cursor cannot be created or used or closed on another thread`() = withNullPlatformWindow { glfw, window ->
    val cursor = glfw.createCursor(IMAGE, IntVector2(0, 0))

    assertFailsWith<IllegalStateException> { onOtherThread { glfw.createCursor(IMAGE, IntVector2(0, 0)) }.getOrThrow() }
    assertFailsWith<IllegalStateException> { onOtherThread { window.cursor = cursor }.getOrThrow() }
    assertFailsWith<IllegalStateException> { onOtherThread { cursor.close() }.getOrThrow() }

    assertFalse(cursor.isClosed)
  }
}
