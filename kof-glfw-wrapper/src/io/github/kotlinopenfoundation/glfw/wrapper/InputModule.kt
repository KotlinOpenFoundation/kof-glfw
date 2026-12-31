package io.github.kotlinopenfoundation.glfw.wrapper

import cnames.structs.GLFWwindow
import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_TRUE
import io.github.kotlinopenfoundation.glfw.cinterop.GLFWgamepadstate
import io.github.kotlinopenfoundation.glfw.cinterop.GLFWimage
import io.github.kotlinopenfoundation.glfw.wrapper.enums.*
import io.github.kotlinopenfoundation.glfw.wrapper.exception.*
import io.github.kotlinopenfoundation.geometry.*
import io.github.kotlinopenfoundation.glfw.wrapper.types.*
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwInitHint
import io.github.kotlinopenfoundation.glfw.wrapper.hints.mapToGlfwInt
import kotlinx.cinterop.*
import kotlin.concurrent.AtomicReference
import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.toDuration

// GLFW reference: https://www.glfw.org/docs/3.4/group__input.html
// glfwSetCharModsCallback is not part of the wrapper, as GLFW deprecated it and will remove it in version 4.0.

/**
 * Callback for key events.
 *
 * @see glfwSetKeyCallback
 */
typealias GlfwKeyCallback = (window: GlfwWindowHandle, key: GlfwKey, scancode: Int, action: GlfwKeyAction, mods: GlfwModifierKey) -> Unit

/**
 * Callback for Unicode character input events.
 *
 * @see glfwSetCharCallback
 */
typealias GlfwCharCallback = (window: GlfwWindowHandle, codepoint: UInt) -> Unit

/**
 * Callback for mouse button events.
 *
 * @see glfwSetMouseButtonCallback
 */
typealias GlfwMouseButtonCallback = (window: GlfwWindowHandle, button: GlfwMouseButton, action: GlfwKeyAction, mods: GlfwModifierKey) -> Unit

/**
 * Callback for cursor position events.
 *
 * @see glfwSetCursorPosCallback
 */
typealias GlfwCursorPosCallback = (window: GlfwWindowHandle, xPos: Double, yPos: Double) -> Unit

/**
 * Callback for cursor enter/leave events.
 *
 * @see glfwSetCursorEnterCallback
 */
typealias GlfwCursorEnterCallback = (window: GlfwWindowHandle, entered: Boolean) -> Unit

/**
 * Callback for scroll events.
 *
 * @see glfwSetScrollCallback
 */
typealias GlfwScrollCallback = (window: GlfwWindowHandle, xOffset: Double, yOffset: Double) -> Unit

/**
 * Callback for file drop events.
 *
 * @see glfwSetDropCallback
 */
typealias GlfwDropCallback = (window: GlfwWindowHandle, paths: List<String>) -> Unit

/**
 * Callback for joystick connection and disconnection events.
 *
 * @see glfwSetJoystickCallback
 */
typealias GlfwJoystickCallback = (joystick: Joystick, event: GlfwConnectionEvent) -> Unit

@OptIn(ExperimentalForeignApi::class)
private val keyCallbackStore = CallbackStore<GLFWwindow, GlfwKeyCallback>()
@OptIn(ExperimentalForeignApi::class)
private val charCallbackStore = CallbackStore<GLFWwindow, GlfwCharCallback>()
@OptIn(ExperimentalForeignApi::class)
private val mouseButtonCallbackStore = CallbackStore<GLFWwindow, GlfwMouseButtonCallback>()
@OptIn(ExperimentalForeignApi::class)
private val cursorPosCallbackStore = CallbackStore<GLFWwindow, GlfwCursorPosCallback>()
@OptIn(ExperimentalForeignApi::class)
private val cursorEnterCallbackStore = CallbackStore<GLFWwindow, GlfwCursorEnterCallback>()
@OptIn(ExperimentalForeignApi::class)
private val scrollCallbackStore = CallbackStore<GLFWwindow, GlfwScrollCallback>()
@OptIn(ExperimentalForeignApi::class)
private val dropCallbackStore = CallbackStore<GLFWwindow, GlfwDropCallback>()

@OptIn(ExperimentalForeignApi::class)
private val inputCallbackStores = listOf(
  keyCallbackStore, charCallbackStore, mouseButtonCallbackStore, cursorPosCallbackStore, cursorEnterCallbackStore,
  scrollCallbackStore, dropCallbackStore
)

@OptIn(ExperimentalForeignApi::class)
internal fun releaseInputCallbacks(window: GlfwWindowHandle) {
  inputCallbackStores.forEach { it.remove(window.pointer) }
}

@OptIn(ExperimentalForeignApi::class)
internal fun releaseAllInputCallbacks() {
  inputCallbackStores.forEach { it.clear() }
}

/** Internal so that tests can store user data for a connected joystick, which test machines do not have. */
internal val joystickUserData = mutableMapOf<Joystick, Any>()

@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
private val joystickCallbackReference = AtomicReference<GlfwJoystickCallback?>(null)

/**
 * Returns the value of an input mode of the specified window.
 *
 * This function must only be called from the main thread.
 *
 * @param window The window to query.
 * @param mode The input mode whose value to return.
 * @return The current value of the input mode.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
fun <T> glfwGetInputMode(window: GlfwWindowHandle, mode: GlfwInputMode<T>): T {
  val value = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetInputMode(window.pointer, mode.glfwConstant) }
  return mode.fromGlfwInt(value)
}

/**
 * Sets an input mode option for the specified window.
 *
 * This function must only be called from the main thread.
 *
 * @param window The window whose input mode to set.
 * @param mode The input mode to set.
 * @param value The new value of the input mode.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred,
 *   or for any value of [GlfwInputMode.RawMouseMotion] unless [glfwRawMouseMotionSupported].
 * @throws FeatureNotImplementedGlfwException If GLFW does not implement the value on the platform,
 *   e.g. [GlfwCursorMode.Captured] on macOS.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
fun <T> glfwSetInputMode(window: GlfwWindowHandle, mode: GlfwInputMode<T>, value: T & Any) {
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetInputMode(window.pointer, mode.glfwConstant, mapToGlfwInt(value)) }
}

/**
 * Returns whether raw mouse motion is supported on the current system.
 *
 * This function must only be called from the main thread.
 *
 * @return `true` if raw mouse motion is supported.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 3.3
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwRawMouseMotionSupported(): Boolean =
  GLFW_TRUE == glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwRawMouseMotionSupported() }

/**
 * Returns the layout-specific name of the specified printable key.
 *
 * If the key is `GLFW_KEY_UNKNOWN`, the scancode is used to identify the key, otherwise the scancode is ignored.
 *
 * **Wayland:** GLFW crashes if this function is called before it received the keyboard layout.
 * It has the layout once a window got the input focus, or if it uses libdecor, usually after the initialization.
 *
 * This function must only be called from the main thread.
 *
 * @param key The key to query, or [GlfwKey.Unknown] for scancode lookup.
 * @param scancode The scancode of the key to query.
 * @return The UTF-8 encoded, layout-specific name of the key, or `null` if the key is not printable.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidValueGlfwException If [key] is [GlfwKey.Unknown] and the scancode is not valid,
 *   or if [glfwGetKeyScancode] returns -1 for a printable [key].
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.2
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetKeyName(key: GlfwKey, scancode: Int): String? =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetKeyName(key.glfwValue, scancode) }?.toKString()

/**
 * Returns the platform-specific scancode of the specified key.
 *
 * If the specified key token corresponds to a physical key not supported on the current platform,
 * this function returns -1.
 *
 * This function may be called from any thread.
 *
 * @param key The key to query.
 * @return The platform-specific scancode for the key, or -1 if the key is not supported.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the key is not a valid key token.
 * @since GLFW 3.3
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetKeyScancode(key: GlfwKey): Int =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetKeyScancode(key.glfwValue) }

/**
 * Returns the last state reported for the specified key to the specified window.
 *
 * The returned state is one of [GlfwKeyAction.Press] or [GlfwKeyAction.Release].
 *
 * The higher-level action [GlfwKeyAction.Repeat] is only reported to the key callback.
 *
 * This function must only be called from the main thread.
 *
 * @param window The desired window.
 * @param key The desired key.
 * @return The last key action.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the key is not a valid key token.
 * @since GLFW 1.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetKey(window: GlfwWindowHandle, key: GlfwKey): GlfwKeyAction =
  GlfwKeyAction.fromGlfwValue(glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetKey(window.pointer, key.glfwValue) })
    ?: GlfwKeyAction.Release

/**
 * Returns the last state reported for the specified mouse button to the specified window.
 *
 * This function must only be called from the main thread.
 *
 * @param window The desired window.
 * @param button The desired mouse button.
 * @return The last button action.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the button is not a valid mouse button.
 * @since GLFW 1.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetMouseButton(window: GlfwWindowHandle, button: GlfwMouseButton): GlfwKeyAction =
  GlfwKeyAction.fromGlfwValue(
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetMouseButton(window.pointer, button.glfwValue) }
  ) ?: GlfwKeyAction.Release

/**
 * Retrieves the position of the cursor, in screen coordinates, relative to the upper-left
 * corner of the content area of the specified window.
 *
 * If the cursor is disabled, the cursor position is unbounded and limited only by
 * the minimum and maximum values of a `Double`.
 *
 * This function must only be called from the main thread.
 *
 * @param window The desired window.
 * @return The cursor position.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetCursorPos(window: GlfwWindowHandle): DoubleVector2 = memScoped {
  val x = alloc<DoubleVar>()
  val y = alloc<DoubleVar>()
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetCursorPos(window.pointer, x.ptr, y.ptr) }
  DoubleVector2(x.value, y.value)
}

/**
 * Sets the position of the cursor, in screen coordinates, relative to the upper-left
 * corner of the content area of the specified window.
 *
 * The window must have input focus. If the window does not have input focus when this function is called,
 * it fails silently.
 *
 * Do not use this function to implement things like camera controls.
 * [GlfwCursorMode.Disabled] hides the cursor and provides unconstrained cursor motion for them.
 *
 * **Wayland:** This function works only in cursor mode [GlfwCursorMode.Disabled],
 * otherwise it throws [FeatureUnavailableGlfwException].
 *
 * This function must only be called from the main thread.
 *
 * @param window The desired window.
 * @param pos The desired position, relative to the upper-left corner of the content area.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @throws FeatureUnavailableGlfwException If the platform does not support it.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetCursorPos(window: GlfwWindowHandle, pos: DoubleVector2) {
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetCursorPos(window.pointer, pos.x, pos.y) }
}

/**
 * Creates a new custom cursor image that can be set for a window with [glfwSetCursor].
 *
 * The cursor can be destroyed with [glfwDestroyCursor]. Any remaining cursors are destroyed by [glfwTerminate].
 *
 * The pixels are 32-bit, little-endian, non-premultiplied RGBA.
 * The cursor hotspot is specified in pixels, relative to the upper-left corner of the cursor image.
 *
 * This function must only be called from the main thread.
 *
 * @param image The desired cursor image.
 * @param xHotSpot The desired x-coordinate, in pixels, of the cursor hotspot.
 * @param yHotSpot The desired y-coordinate, in pixels, of the cursor hotspot.
 * @return The handle of the created cursor.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.1
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwCreateCursor(image: GlfwImage, xHotSpot: Int, yHotSpot: Int): GlfwCursorHandle {
  val pinned = image.pixels.pin()
  try {
    return memScoped {
      val nativeImage = alloc<GLFWimage>()
      nativeImage.width = image.width
      nativeImage.height = image.height
      nativeImage.pixels = pinned.addressOf(0).reinterpret()
      val cursor = glfwCreationCall(release = { glfwDestroyCursor(GlfwCursorHandle(it)) }) {
        io.github.kotlinopenfoundation.glfw.cinterop.glfwCreateCursor(nativeImage.ptr, xHotSpot, yHotSpot)
      }
      GlfwCursorHandle(checkNotNull(cursor) { "GLFW failed to create a cursor without reporting an error" })
    }
  } finally {
    pinned.unpin()
  }
}

/**
 * Creates a cursor with a standard shape that can be set for a window with [glfwSetCursor].
 *
 * The images for these cursors come from the system cursor theme, and their exact appearance will vary
 * between platforms.
 *
 * This function must only be called from the main thread.
 *
 * @param shape One of the standard cursor shapes.
 * @return The handle of the created cursor.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the shape is not a valid standard cursor shape.
 * @throws CursorUnavailableGlfwException If the cursor shape is not available.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.1
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwCreateStandardCursor(shape: GlfwStandardCursorShape): GlfwCursorHandle {
  val cursor = glfwCreationCall(release = { glfwDestroyCursor(GlfwCursorHandle(it)) }) {
    io.github.kotlinopenfoundation.glfw.cinterop.glfwCreateStandardCursor(shape.glfwValue)
  }
  return GlfwCursorHandle(checkNotNull(cursor) { "GLFW failed to create standard cursor $shape without reporting an error" })
}

/**
 * Destroys a cursor previously created with [glfwCreateCursor] or [glfwCreateStandardCursor].
 *
 * Any remaining cursors will be destroyed by [glfwTerminate].
 *
 * If the specified cursor is current for any window, that window will be reverted to the default cursor.
 * This does not affect the cursor mode.
 *
 * This function must only be called from the main thread.
 * This function must not be called from a callback.
 *
 * @param cursor The cursor to destroy.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.1
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwDestroyCursor(cursor: GlfwCursorHandle) {
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwDestroyCursor(cursor.pointer) }
}

/**
 * Sets the cursor image to be used when the cursor is over the content area of the specified window.
 *
 * The set cursor will only be visible when the cursor mode of the window is [GlfwCursorMode.Normal].
 *
 * On some platforms, the set cursor may not be visible unless the window also has input focus.
 *
 * This function must only be called from the main thread.
 *
 * @param window The window to set the cursor for.
 * @param cursor The cursor to set, or `null` to switch back to the default arrow cursor.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.1
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetCursor(window: GlfwWindowHandle, cursor: GlfwCursorHandle?) {
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetCursor(window.pointer, cursor?.pointer) }
}

/**
 * Sets the key callback of the specified window, which is called when a key is pressed,
 * repeated, or released.
 *
 * The key functions deal with physical keys, with layout-independent key tokens named after their
 * values in the standard US keyboard layout.
 *
 * To input text, use [glfwSetCharCallback] instead.
 *
 * When a window loses input focus, GLFW generates synthetic release events for all pressed keys,
 * after the callback set by [glfwSetWindowFocusCallback] was called.
 * The scancode of synthetic events may be zero.
 * Other scancodes are specific to the platform or even the machine.
 *
 * This function must only be called from the main thread.
 *
 * @param window The window whose callback to set.
 * @param callback The new key callback, or `null` to remove the currently set callback.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 1.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetKeyCallback(window: GlfwWindowHandle, callback: GlfwKeyCallback?) {
  if (callback == null) {
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetKeyCallback(window.pointer, null) }
    keyCallbackStore.remove(window.pointer)
    return
  }
  keyCallbackStore[window.pointer] = callback
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetKeyCallback(
    window.pointer,
    staticCFunction { nativeWindow, key, scancode, action, mods -> dispatchKeyEvent(nativeWindow, key, scancode, action, mods) }
  ) }
}

/** Forwards a key event from GLFW to the Kotlin callback; called directly by tests. */
@OptIn(ExperimentalForeignApi::class)
internal fun dispatchKeyEvent(nativeWindow: CPointer<GLFWwindow>?, key: Int, scancode: Int, action: Int, mods: Int) {
  captureCallbackFailure {
    val window = callbackWindowOf(nativeWindow)
    val keyCallback = keyCallbackStore[window.pointer] ?: return@captureCallbackFailure
    val glfwKey = GlfwKey.fromGlfwValue(key) ?: GlfwKey.Unknown
    val glfwAction = checkNotNull(GlfwKeyAction.fromGlfwValue(action)) { "GLFW reported unknown key action $action" }
    keyCallback(window, glfwKey, scancode, glfwAction, GlfwModifierKey(mods))
  }
}

/**
 * Sets the Unicode character callback of the specified window, which is called when a
 * Unicode character is input.
 *
 * The character callback is intended for Unicode text input. It behaves like a text input
 * callback that returns the character itself rather than a key token.
 *
 * The callback is not called while modifier keys are held down that prevent text input on the platform,
 * for example Command on macOS or Alt on Windows.
 *
 * This function must only be called from the main thread.
 *
 * @param window The window whose callback to set.
 * @param callback The new callback, or `null` to remove the currently set callback.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 2.4
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetCharCallback(window: GlfwWindowHandle, callback: GlfwCharCallback?) {
  if (callback == null) {
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetCharCallback(window.pointer, null) }
    charCallbackStore.remove(window.pointer)
    return
  }
  charCallbackStore[window.pointer] = callback
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetCharCallback(
    window.pointer,
    staticCFunction { nativeWindow, codepoint -> dispatchCharEvent(nativeWindow, codepoint) }
  ) }
}

/** Forwards a Unicode character event from GLFW to the Kotlin callback; called directly by tests. */
@OptIn(ExperimentalForeignApi::class)
internal fun dispatchCharEvent(nativeWindow: CPointer<GLFWwindow>?, codepoint: UInt) {
  captureCallbackFailure {
    val window = callbackWindowOf(nativeWindow)
    charCallbackStore[window.pointer]?.invoke(window, codepoint)
  }
}

/**
 * Sets the mouse button callback of the specified window, which is called when a
 * mouse button is pressed or released.
 *
 * When a window loses input focus, GLFW generates synthetic release events for all pressed mouse buttons,
 * after the callback set by [glfwSetWindowFocusCallback] was called.
 *
 * This function must only be called from the main thread.
 *
 * @param window The window whose callback to set.
 * @param callback The new callback, or `null` to remove the currently set callback.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 1.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetMouseButtonCallback(window: GlfwWindowHandle, callback: GlfwMouseButtonCallback?) {
  if (callback == null) {
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetMouseButtonCallback(window.pointer, null) }
    mouseButtonCallbackStore.remove(window.pointer)
    return
  }
  mouseButtonCallbackStore[window.pointer] = callback
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetMouseButtonCallback(
    window.pointer,
    staticCFunction { nativeWindow, button, action, mods -> dispatchMouseButtonEvent(nativeWindow, button, action, mods) }
  ) }
}

/** Forwards a mouse button event from GLFW to the Kotlin callback; called directly by tests. */
@OptIn(ExperimentalForeignApi::class)
internal fun dispatchMouseButtonEvent(nativeWindow: CPointer<GLFWwindow>?, button: Int, action: Int, mods: Int) {
  captureCallbackFailure {
    val window = callbackWindowOf(nativeWindow)
    val mouseButtonCallback = mouseButtonCallbackStore[window.pointer] ?: return@captureCallbackFailure
    val glfwButton = checkNotNull(GlfwMouseButton.fromGlfwValue(button)) { "GLFW reported unknown mouse button $button" }
    val glfwAction = checkNotNull(GlfwKeyAction.fromGlfwValue(action)) { "GLFW reported unknown mouse button action $action" }
    mouseButtonCallback(window, glfwButton, glfwAction, GlfwModifierKey(mods))
  }
}

/**
 * Sets the cursor position callback of the specified window, which is called
 * when the cursor is moved.
 *
 * The callback is provided with the position, in screen coordinates, relative to
 * the upper-left corner of the content area of the window.
 *
 * This function must only be called from the main thread.
 *
 * @param window The window whose callback to set.
 * @param callback The new callback, or `null` to remove the currently set callback.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetCursorPosCallback(window: GlfwWindowHandle, callback: GlfwCursorPosCallback?) {
  if (callback == null) {
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetCursorPosCallback(window.pointer, null) }
    cursorPosCallbackStore.remove(window.pointer)
    return
  }
  cursorPosCallbackStore[window.pointer] = callback
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetCursorPosCallback(
    window.pointer,
    staticCFunction { nativeWindow, xPos, yPos -> dispatchCursorPosEvent(nativeWindow, xPos, yPos) }
  ) }
}

/** Forwards a cursor position event from GLFW to the Kotlin callback; called directly by tests. */
@OptIn(ExperimentalForeignApi::class)
internal fun dispatchCursorPosEvent(nativeWindow: CPointer<GLFWwindow>?, xPos: Double, yPos: Double) {
  captureCallbackFailure {
    val window = callbackWindowOf(nativeWindow)
    cursorPosCallbackStore[window.pointer]?.invoke(window, xPos, yPos)
  }
}

/**
 * Sets the cursor enter/leave callback of the specified window, which is called
 * when the cursor enters or leaves the content area of the window.
 *
 * This function must only be called from the main thread.
 *
 * @param window The window whose callback to set.
 * @param callback The new callback, or `null` to remove the currently set callback.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetCursorEnterCallback(window: GlfwWindowHandle, callback: GlfwCursorEnterCallback?) {
  if (callback == null) {
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetCursorEnterCallback(window.pointer, null) }
    cursorEnterCallbackStore.remove(window.pointer)
    return
  }
  cursorEnterCallbackStore[window.pointer] = callback
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetCursorEnterCallback(
    window.pointer,
    staticCFunction { nativeWindow, entered -> dispatchCursorEnterEvent(nativeWindow, entered) }
  ) }
}

/** Forwards a cursor enter event from GLFW to the Kotlin callback; called directly by tests. */
@OptIn(ExperimentalForeignApi::class)
internal fun dispatchCursorEnterEvent(nativeWindow: CPointer<GLFWwindow>?, entered: Int) {
  captureCallbackFailure {
    val window = callbackWindowOf(nativeWindow)
    cursorEnterCallbackStore[window.pointer]?.invoke(window, entered == GLFW_TRUE)
  }
}

/**
 * Sets the scroll callback of the specified window, which is called when a
 * scrolling device is used, such as a mouse wheel or scrolling area of a touchpad.
 *
 * This function must only be called from the main thread.
 *
 * @param window The window whose callback to set.
 * @param callback The new callback, or `null` to remove the currently set callback.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetScrollCallback(window: GlfwWindowHandle, callback: GlfwScrollCallback?) {
  if (callback == null) {
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetScrollCallback(window.pointer, null) }
    scrollCallbackStore.remove(window.pointer)
    return
  }
  scrollCallbackStore[window.pointer] = callback
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetScrollCallback(
    window.pointer,
    staticCFunction { nativeWindow, xOffset, yOffset -> dispatchScrollEvent(nativeWindow, xOffset, yOffset) }
  ) }
}

/** Forwards a scroll event from GLFW to the Kotlin callback; called directly by tests. */
@OptIn(ExperimentalForeignApi::class)
internal fun dispatchScrollEvent(nativeWindow: CPointer<GLFWwindow>?, xOffset: Double, yOffset: Double) {
  captureCallbackFailure {
    val window = callbackWindowOf(nativeWindow)
    scrollCallbackStore[window.pointer]?.invoke(window, xOffset, yOffset)
  }
}

/**
 * Sets the file drop callback of the specified window, which is called when one or more
 * dragged paths are dropped on the window.
 *
 * This function must only be called from the main thread.
 *
 * @param window The window whose callback to set.
 * @param callback The new callback, or `null` to remove the currently set callback.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 3.1
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetDropCallback(window: GlfwWindowHandle, callback: GlfwDropCallback?) {
  if (callback == null) {
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetDropCallback(window.pointer, null) }
    dropCallbackStore.remove(window.pointer)
    return
  }
  dropCallbackStore[window.pointer] = callback
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetDropCallback(
    window.pointer,
    staticCFunction { nativeWindow, count, paths -> dispatchDropEvent(nativeWindow, count, paths) }
  ) }
}

/** Forwards a path drop event from GLFW to the Kotlin callback; called directly by tests. */
@OptIn(ExperimentalForeignApi::class)
internal fun dispatchDropEvent(nativeWindow: CPointer<GLFWwindow>?, count: Int, paths: CPointer<CPointerVar<ByteVar>>?) {
  captureCallbackFailure {
    val window = callbackWindowOf(nativeWindow)
    val dropCallback = dropCallbackStore[window.pointer] ?: return@captureCallbackFailure
    // X11 sends an event without a path array if the dropped data contains no paths
    if (count == 0) return@captureCallbackFailure
    val pathArray = checkNotNull(paths) { "GLFW reported $count dropped paths without a path array" }
    val droppedPaths = (0 until count).map { index ->
      checkNotNull(pathArray[index]) { "GLFW reported a null dropped path at index $index" }.toKString()
    }
    dropCallback(window, droppedPaths)
  }
}

/**
 * Returns whether the specified joystick is present.
 *
 * There is no need to call this function before other functions that accept a joystick ID,
 * as they all check for presence before performing any other work.
 *
 * This function must only be called from the main thread.
 *
 * @param joystick The joystick to query.
 * @return `true` if the joystick is present.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the joystick ID is not valid.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwJoystickPresent(joystick: Joystick): Boolean =
  GLFW_TRUE == glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwJoystickPresent(joystick.glfwValue) }

/**
 * Returns the values of all axes of the specified joystick.
 *
 * Each element in the returned list is a value between -1.0 and 1.0.
 *
 * If the specified joystick is not present, this function will return an empty list.
 *
 * This function must only be called from the main thread.
 *
 * @param joystick The joystick to query.
 * @return The list of axis values.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the joystick ID is not valid.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetJoystickAxes(joystick: Joystick): List<Float> = memScoped {
  val count = alloc<IntVar>()
  val axes = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetJoystickAxes(joystick.glfwValue, count.ptr) }
    ?: return emptyList()
  (0 until count.value).map { axes[it] }
}

/**
 * Returns the state of all buttons of the specified joystick.
 *
 * Each element in the returned list is either [JoystickButtonState.Pressed] or
 * [JoystickButtonState.Released].
 *
 * The list also includes all hats, in the order returned by [glfwGetJoystickHats],
 * each represented as four buttons in the order up, right, down and left.
 * To exclude them, disable [GlfwInitHint.JoystickHatButtons] before initialization.
 *
 * If the specified joystick is not present, this function will return an empty list.
 *
 * This function must only be called from the main thread.
 *
 * @param joystick The joystick to query.
 * @return The list of button states.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the joystick ID is not valid.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 2.2
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetJoystickButtons(joystick: Joystick): List<JoystickButtonState> {
  val buttonStates = memScoped {
    val count = alloc<IntVar>()
    val buttons = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetJoystickButtons(joystick.glfwValue, count.ptr) }
      ?: return emptyList()
    buttons.readBytes(count.value)
  }
  return buttonStates.map { state ->
    checkNotNull(JoystickButtonState.entries.find { it.glfwValue == state.toInt() }) { "GLFW reported unknown joystick button state $state" }
  }
}

/**
 * Returns the state of all hats of the specified joystick.
 *
 * Hat values use bitmask constants for directional combinations.
 *
 * If the specified joystick is not present, this function will return an empty list.
 *
 * This function must only be called from the main thread.
 *
 * @param joystick The joystick to query.
 * @return The list of hat states.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the joystick ID is not valid.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.3
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetJoystickHats(joystick: Joystick): List<JoystickHatState> = memScoped {
  val count = alloc<IntVar>()
  val hats = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetJoystickHats(joystick.glfwValue, count.ptr) }
    ?: return emptyList()
  (0 until count.value).map { JoystickHatState(hats[it]) }
}

/**
 * Returns the name, encoded as UTF-8, of the specified joystick.
 *
 * If the specified joystick is not present, this function will return `null`.
 *
 * This function must only be called from the main thread.
 *
 * @param joystick The joystick to query.
 * @return The UTF-8 encoded name of the joystick, or `null` if the joystick is not present.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the joystick ID is not valid.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetJoystickName(joystick: Joystick): String? =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetJoystickName(joystick.glfwValue) }?.toKString()

/**
 * Returns the SDL compatible GUID, as a UTF-8 encoded hexadecimal string, of the specified joystick.
 *
 * The GUID is what connects a joystick to a gamepad mapping.
 *
 * If the specified joystick is not present, this function will return `null`.
 *
 * This function must only be called from the main thread.
 *
 * @param joystick The joystick to query.
 * @return The UTF-8 encoded GUID of the joystick, or `null` if the joystick is not present.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the joystick ID is not valid.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.3
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetJoystickGUID(joystick: Joystick): String? =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetJoystickGUID(joystick.glfwValue) }?.toKString()

/**
 * Sets the user data of the specified joystick, an arbitrary Kotlin object the application associates with it.
 *
 * The current value is retained until the joystick is disconnected. The initial value is `null`.
 * Like GLFW, this function ignores a value for a joystick that is not present,
 * as no disconnection would release it.
 *
 * Unlike the GLFW user pointer, the value is kept on the Kotlin side,
 * so this function must only be called from the main thread.
 *
 * @param joystick The joystick whose user data to set.
 * @param value The new value, or `null` to clear it.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred while checking that the joystick is present.
 * @since GLFW 3.3
 */
fun glfwSetJoystickUserPointer(joystick: Joystick, value: Any?) {
  checkGlfwInitialized("glfwSetJoystickUserPointer")
  if (value == null) {
    joystickUserData.remove(joystick)
    return
  }

  installJoystickCallback()
  if (!glfwJoystickPresent(joystick)) return
  joystickUserData[joystick] = value
}

/**
 * Returns the user data of the specified joystick set by [glfwSetJoystickUserPointer].
 *
 * The initial value is `null`.
 *
 * This function must only be called from the main thread.
 *
 * @param joystick The joystick whose user data to return.
 * @return The user data, or `null` if not set.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 3.3
 */
fun glfwGetJoystickUserPointer(joystick: Joystick): Any? {
  checkGlfwInitialized("glfwGetJoystickUserPointer")
  return joystickUserData[joystick]
}

/**
 * Returns whether the specified joystick is both present and has a gamepad mapping.
 *
 * If the specified joystick is present but does not have a gamepad mapping, this function will return `false`
 * but will not generate an error.
 *
 * This function must only be called from the main thread.
 *
 * @param joystick The joystick to query.
 * @return `true` if the joystick has a gamepad mapping.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the joystick ID is not valid.
 * @since GLFW 3.3
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwJoystickIsGamepad(joystick: Joystick): Boolean =
  GLFW_TRUE == glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwJoystickIsGamepad(joystick.glfwValue) }

/**
 * Sets the joystick configuration callback, which is called when a joystick is connected to
 * or disconnected from the system.
 *
 * For joystick connection and disconnection events to be delivered on all platforms,
 * you need to call one of the event processing functions.
 *
 * The callback is reset by [glfwTerminate].
 *
 * The joystick functions may also detect a disconnection and call the callback.
 * They then return what they return for a joystick that is not present.
 *
 * This function must only be called from the main thread.
 *
 * @param callback The new callback, or `null` to remove the currently set callback.
 * @throws NotInitializedGlfwException If GLFW has not been initialized and the value is not `null`.
 * @since GLFW 3.2
 */
@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun glfwSetJoystickCallback(callback: GlfwJoystickCallback?) {
  if (callback != null) installJoystickCallback()
  joystickCallbackReference.value = callback
}

/** Whether the native joystick callback is registered; only accessed from the main thread. */
private var isJoystickCallbackInstalled = false

/**
 * Registers the native joystick callback, which forwards to the callback set by [glfwSetJoystickCallback]
 * and forgets the user data of disconnected joysticks.
 *
 * Registering it initializes joystick support of GLFW, so it is done only once joysticks are used.
 */
@OptIn(ExperimentalForeignApi::class, kotlin.experimental.ExperimentalNativeApi::class)
private fun installJoystickCallback() {
  if (isJoystickCallbackInstalled) return
  glfwCall {
    io.github.kotlinopenfoundation.glfw.cinterop.glfwSetJoystickCallback(staticCFunction { joystickId, event -> dispatchJoystickEvent(joystickId, event) })
  }
  isJoystickCallbackInstalled = true
}

/** Forwards a joystick configuration event from GLFW to the Kotlin callback; called directly by tests. */
@OptIn(ExperimentalForeignApi::class)
internal fun dispatchJoystickEvent(joystickId: Int, event: Int) {
  captureCallbackFailure {
    val joystick = checkNotNull(Joystick.entries.find { it.glfwValue == joystickId }) { "GLFW reported unknown joystick $joystickId" }
    val connectionEvent = checkNotNull(GlfwConnectionEvent.fromGlfwValue(event)) { "GLFW reported unknown joystick event $event" }
    try {
      joystickCallbackReference.value?.invoke(joystick, connectionEvent)
    } finally {
      if (connectionEvent == GlfwConnectionEvent.Disconnected) joystickUserData.remove(joystick)
    }
  }
}

/** Forgets the joystick callback and user data, as [glfwTerminate] resets them. */
@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
internal fun releaseJoystickState() {
  isJoystickCallbackInstalled = false
  joystickCallbackReference.value = null
  joystickUserData.clear()
}

/**
 * Parses the specified ASCII encoded string and updates the internal list with any gamepad
 * mappings it finds.
 *
 * This string may contain either a single gamepad mapping or many mappings separated by newlines.
 *
 * If there is already a gamepad mapping for a given GUID in the internal list, it will be replaced.
 * The internal list reverts to the built-in mappings when GLFW is terminated and initialized again.
 *
 * This function must only be called from the main thread.
 *
 * @param string The string containing the gamepad mappings.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidValueGlfwException If the string format is invalid.
 * @since GLFW 3.3
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwUpdateGamepadMappings(string: String) {
  // GLFW returns GLFW_FALSE only together with the error glfwCall throws
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwUpdateGamepadMappings(string) }
}

/**
 * Returns the human-readable name of the gamepad from the gamepad mapping assigned to
 * the specified joystick.
 *
 * If the specified joystick is not present or does not have a gamepad mapping, this function
 * will return `null`.
 *
 * This function must only be called from the main thread.
 *
 * @param joystick The joystick to query.
 * @return The UTF-8 encoded name of the gamepad, or `null` if the joystick is not present or has no mapping.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the joystick ID is not valid.
 * @since GLFW 3.3
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetGamepadName(joystick: Joystick): String? =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetGamepadName(joystick.glfwValue) }?.toKString()

/**
 * Retrieves the state of the specified joystick remapped to an Xbox-like gamepad.
 *
 * If the specified joystick is not present or does not have a gamepad mapping, this function will
 * return `null`.
 *
 * Not all devices have all buttons and axes.
 * Unavailable buttons always report [GlfwGamepadButtonState.Released], unavailable axes 0.0.
 * The [GlfwGamepadButton.Guide] button may not be available, as it is often hooked by the system or the Steam client.
 *
 * This function must only be called from the main thread.
 *
 * @param joystick The joystick to query.
 * @return The gamepad state, or `null` if the joystick has no mapping.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidEnumValueGlfwException If the joystick ID is not valid.
 * @since GLFW 3.3
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetGamepadState(joystick: Joystick): GlfwGamepadState? = memScoped {
  val state = alloc<GLFWgamepadstate>()
  val success = glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetGamepadState(joystick.glfwValue, state.ptr) }
  if (GLFW_TRUE != success) return null
  state.toGlfwGamepadState()
}

@OptIn(ExperimentalForeignApi::class)
internal fun GLFWgamepadstate.toGlfwGamepadState(): GlfwGamepadState {
  val buttonStates = GlfwGamepadButton.entries.map { button ->
    val buttonState = buttons[button.glfwValue].toInt()
    checkNotNull(GlfwGamepadButtonState.fromGlfwValue(buttonState)) { "GLFW reported unknown state $buttonState of gamepad button $button" }
  }
  val axisValues = GlfwGamepadAxis.entries.map { axis -> axes[axis.glfwValue] }
  return GlfwGamepadState(buttonStates, axisValues)
}

/**
 * Sets the system clipboard to the specified, UTF-8 encoded string.
 *
 * This function must only be called from the main thread.
 *
 * @param string The UTF-8 encoded string.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetClipboardString(string: String) {
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetClipboardString(null, string) }
}

/**
 * Returns the contents of the system clipboard if it contains or is convertible to a UTF-8 encoded string.
 *
 * This function must only be called from the main thread.
 *
 * @return The contents of the clipboard as a UTF-8 encoded string,
 *   or `null` if the clipboard is empty or its contents cannot be converted to a string.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws PlatformErrorGlfwException If a platform-specific error occurred.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetClipboardString(): String? {
  val contents = try {
    glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetClipboardString(null) }
  } catch (notAString: FormatUnavailableGlfwException) {
    return null
  }
  return contents?.toKString()
}

/**
 * Returns the current GLFW time.
 *
 * Unless the time has been set using [glfwSetTime], measures elapsed time since GLFW was initialized.
 * Uses the highest-resolution monotonic time source on each platform.
 *
 * This function may be called from any thread.
 *
 * @return The time elapsed since initialization,
 *   or the time set by [glfwSetTime] plus the time elapsed since it was set.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 1.0
 *
 * @see glfwSetTime
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetTime(): Duration =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetTime() }.toDuration(DurationUnit.SECONDS)

/**
 * Sets the current GLFW time.
 *
 * The value must be positive and at most 18446744073 seconds (approximately 584.5 years).
 *
 * This function may be called from any thread but is not atomic with respect to [glfwGetTime].
 *
 * @param time The new time.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @throws InvalidValueGlfwException If the time value is invalid.
 * @since GLFW 2.2
 *
 * @see glfwGetTime
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwSetTime(time: Duration) {
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwSetTime(time.toDouble(DurationUnit.SECONDS)) }
}

/**
 * Returns the current value of the raw timer.
 *
 * This function returns the current value of the raw timer, measured in 1 / frequency seconds.
 * To get the frequency, call [glfwGetTimerFrequency].
 *
 * This function may be called from any thread.
 *
 * @return The value of the timer.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 3.2
 *
 * @see glfwGetTimerFrequency
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetTimerValue(): ULong =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetTimerValue() }

/**
 * Returns the frequency, in Hz, of the raw timer.
 *
 * This function may be called from any thread.
 *
 * @return The frequency of the timer, in Hz.
 * @throws NotInitializedGlfwException If GLFW has not been initialized.
 * @since GLFW 3.2
 *
 * @see glfwGetTimerValue
 */
@OptIn(ExperimentalForeignApi::class)
fun glfwGetTimerFrequency(): ULong =
  glfwCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetTimerFrequency() }
