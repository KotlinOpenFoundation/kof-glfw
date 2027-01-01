package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.geometry.Bounds
import io.github.kotlinopenfoundation.geometry.FloatVector2
import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.cinterop.*
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwConnectionEvent
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwGamepadAxis
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwGamepadButton
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwGamepadButtonState
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwStandardCursorShape
import io.github.kotlinopenfoundation.glfw.wrapper.enums.Joystick
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NoCurrentContextGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NotInitializedGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwGammaRamp
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwImage
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwMonitorHandle
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.set
import kotlinx.cinterop.toKString
import kotlin.test.*

// Monitor and joystick connection events cannot be triggered, so these tests call the dispatch functions
// the native callbacks forward to. The GLFW Null platform provides a monitor on every test machine.
@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class)
class GlfwDeviceTest {

  @Test
  fun `the monitor callback receives the disconnection`() = withNullPlatform {
    val monitor = primaryMonitor()
    val events = mutableListOf<GlfwConnectionEvent>()
    glfwSetMonitorCallback { _, event -> events += event }

    dispatchMonitorEvent(monitor.pointer, GLFW_DISCONNECTED)

    assertEquals(listOf(GlfwConnectionEvent.Disconnected), events)
  }

  @Test
  fun `a monitor event does not hide another error of the call`() = withNullPlatform {
    val monitor = primaryMonitor()

    assertFailsWith<NoCurrentContextGlfwException> {
      glfwCall {
        io.github.kotlinopenfoundation.glfw.cinterop.glfwSwapInterval(1)
        dispatchMonitorEvent(monitor.pointer, GLFW_DISCONNECTED)
      }
    }
  }

  @Test
  fun `the monitor user data is forgotten when the monitor is disconnected`() = withNullPlatform {
    val monitor = primaryMonitor()
    glfwSetMonitorUserPointer(monitor, "user data")

    dispatchMonitorEvent(monitor.pointer, GLFW_DISCONNECTED)

    assertNull(glfwGetMonitorUserPointer(monitor))
  }

  @Test
  fun `the joystick callback receives the connection event`() = withNullPlatform {
    val events = mutableListOf<Pair<Joystick, GlfwConnectionEvent>>()
    glfwSetJoystickCallback { joystick, event -> events += joystick to event }

    dispatchJoystickEvent(GLFW_JOYSTICK_3, GLFW_CONNECTED)

    assertEquals(listOf(Joystick.Joystick3 to GlfwConnectionEvent.Connected), events)
  }

  @Test
  fun `the joystick user data is forgotten when the joystick is disconnected`() = withNullPlatform {
    joystickUserData[Joystick.Joystick3] = "user data"

    dispatchJoystickEvent(GLFW_JOYSTICK_3, GLFW_DISCONNECTED)

    assertNull(glfwGetJoystickUserPointer(Joystick.Joystick3))
  }

  @Test
  fun `a gamma ramp set on a monitor is returned for it`() = withNullPlatform {
    val monitor = primaryMonitor()
    val channel = UShortArray(256) { (it * 257).toUShort() }
    val ramp = GlfwGammaRamp(channel, channel.copyOf(), channel.copyOf())

    glfwSetGammaRamp(monitor, ramp)

    assertEquals(ramp, glfwGetGammaRamp(monitor))
  }

  @Test
  fun `a cursor can be created from an image`() = withNullPlatformWindow { window ->
    val cursor = glfwCreateCursor(GlfwImage(2, 2, ByteArray(16) { 0x7F }), 1, 1)

    glfwSetCursor(window, cursor)
    glfwDestroyCursor(cursor)
  }

  @Test
  fun `a window icon can be set from images`() = withNullPlatformWindow { window ->
    glfwSetWindowIcon(window, listOf(GlfwImage(16, 16, ByteArray(16 * 16 * 4)), GlfwImage(32, 32, ByteArray(32 * 32 * 4))))
  }

  @Test
  fun `a native gamepad state is converted by button and axis`() = memScoped {
    val nativeState = alloc<GLFWgamepadstate>()
    nativeState.buttons[GLFW_GAMEPAD_BUTTON_START] = GLFW_PRESS.toUByte()
    nativeState.axes[GLFW_GAMEPAD_AXIS_LEFT_TRIGGER] = 0.5f

    val state = nativeState.toGlfwGamepadState()

    assertEquals(GlfwGamepadButtonState.Pressed, state[GlfwGamepadButton.Start])
    assertEquals(GlfwGamepadButtonState.Released, state[GlfwGamepadButton.A])
    assertEquals(0.5f, state[GlfwGamepadAxis.LeftTrigger])
  }

  @Test
  fun `setting the monitor user data before initialization throws NotInitializedGlfwException`() {
    val monitor = withNullPlatformReturning { primaryMonitor() }

    assertFailsWith<NotInitializedGlfwException> { glfwSetMonitorUserPointer(monitor, "user data") }
  }

  @Test
  fun `reading the monitor user data before initialization throws NotInitializedGlfwException`() {
    val monitor = withNullPlatformReturning { primaryMonitor() }

    assertFailsWith<NotInitializedGlfwException> { glfwGetMonitorUserPointer(monitor) }
  }

  @Test
  fun `setting the monitor callback before initialization throws NotInitializedGlfwException`() {
    assertFailsWith<NotInitializedGlfwException> { glfwSetMonitorCallback { _, _ -> } }
  }

  @Test
  fun `the current video mode is one of the supported video modes`() = withNullPlatform {
    val monitor = primaryMonitor()

    assertContains(glfwGetVideoModes(monitor), glfwGetVideoMode(monitor))
  }

  @Test
  fun `a monitor has a name`() = withNullPlatform {
    assertTrue(glfwGetMonitorName(primaryMonitor()).isNotEmpty())
  }

  @Test
  fun `the primary monitor is at the origin of the virtual screen`() = withNullPlatform {
    assertEquals(IntVector2(0, 0), glfwGetMonitorPos(primaryMonitor()))
  }

  @Test
  fun `the work area is the part of the monitor not covered by the system`() = withNullPlatform {
    val monitor = primaryMonitor()
    val videoMode = glfwGetVideoMode(monitor)

    // the GLFW Null platform reserves the upper 10 rows
    assertEquals(Bounds(0, 10, videoMode.width, videoMode.height - 10), glfwGetMonitorWorkarea(monitor))
  }

  @Test
  fun `the physical size of a monitor has the aspect ratio of its video mode`() = withNullPlatform {
    val monitor = primaryMonitor()
    val videoMode = glfwGetVideoMode(monitor)

    val physicalSize = glfwGetMonitorPhysicalSize(monitor)

    assertEquals(videoMode.width.toDouble() / videoMode.height, physicalSize.x.toDouble() / physicalSize.y, 0.01)
  }

  @Test
  fun `the content scale of an unscaled monitor is one`() = withNullPlatform {
    assertEquals(FloatVector2(1f, 1f), glfwGetMonitorContentScale(primaryMonitor()))
  }

  @Test
  fun `a gamma exponent of one sets a linear gamma ramp`() = withNullPlatform {
    val monitor = primaryMonitor()

    glfwSetGamma(monitor, 1f)

    val linearChannel = UShortArray(256) { (it * 257).toUShort() }
    assertEquals(GlfwGammaRamp(linearChannel, linearChannel, linearChannel), glfwGetGammaRamp(monitor))
  }

  @Test
  fun `every standard cursor shape can be created`() = withNullPlatform {
    GlfwStandardCursorShape.entries.forEach { shape -> glfwDestroyCursor(glfwCreateStandardCursor(shape)) }
  }

  @Test
  fun `the native pointer of a monitor can be passed to GLFW directly`() = withNullPlatform {
    val monitor = primaryMonitor()

    val name = io.github.kotlinopenfoundation.glfw.cinterop.glfwGetMonitorName(monitor.nativePointer)

    assertEquals(glfwGetMonitorName(monitor), name?.toKString())
  }

  private fun primaryMonitor(): GlfwMonitorHandle =
    checkNotNull(glfwGetPrimaryMonitor()) { "The GLFW Null platform provides no primary monitor" }
}
