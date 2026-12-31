package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import kotlin.test.*

class GlfwWindowPlacementTest {

  @Test
  fun `a window can be moved and sends its new position`() = withNullPlatformWindow { _, window ->
    val placement = assertNotNull(window.placement)
    val moves = mutableListOf<IntVector2>()
    placement.moves.listen(moves::add)

    placement.position = IntVector2(50, 60)

    assertEquals(IntVector2(50, 60), placement.position)
    assertEquals(listOf(IntVector2(50, 60)), moves)
  }

  @Test
  fun `the placement of a closed window cannot be used`() = withNullPlatformWindow { _, window ->
    val placement = assertNotNull(window.placement)
    window.close()

    assertFailsWith<IllegalStateException> { placement.position }
    assertFailsWith<IllegalStateException> { placement.moves.listen {} }
  }

  @Test
  fun `only Wayland does not support the placement`() {
    assertEquals(listOf(GlfwPlatform.Wayland), GlfwPlatform.entries.filterNot { it.supportsWindowPlacement })
  }
}
