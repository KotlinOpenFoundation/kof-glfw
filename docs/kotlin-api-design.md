# Design of the Kotlin API (`kof-glfw`)

Status: implemented up to step 4 of the [order of implementation](#order-of-implementation).

`kof-glfw` is the third tier of the project: a Kotlin-first API on top of `kof-glfw-wrapper`.
The wrapper keeps the functions and rules of GLFW, and leaves it to the application to follow the rules.
This module replaces functions on handles by objects, and turns the rules into checks with clear messages.

## Decisions

1. A `Glfw` session owns all windows, cursors and monitors.
2. Objects are `AutoCloseable`, and using a closed one throws an `IllegalStateException`.
3. Events are delivered to plain listeners, synchronously; `Flow` is an optional add-on.
4. Closing a window or cursor in a listener is allowed, and deferred until it is safe.
5. Windows are configured in a block that starts from the GLFW defaults.
6. Calls on the wrong thread fail immediately, and the context is separate from its window.
7. Whether a window has a context is part of its type.
8. A group of functions missing on a platform is one nullable object, so a single check covers all of them.
9. Functions using Vulkan types are in a separate module.

The wrapper needs no new functions for this design.

## Modules

| Module | Package | Content | Depends on |
|---|---|---|---|
| `kof-glfw` | `io.github.kotlinopenfoundation.glfw` | session, windows, input, monitors | `kof-glfw-wrapper` |
| `kof-glfw-vulkan` | `...glfw.vulkan` | surface creation | `kof-glfw`, `kof-glfw-vulkan-wrapper` |
| `kof-glfw-coroutines` | `...glfw.coroutines` | `Flow` and dispatcher | `kof-glfw`, `kotlinx-coroutines-core` |

New types are prefixed with `Glfw`, as in the wrapper.
The enums, value types and exceptions in the wrapper are reused (`GlfwKey`, `GlfwImage`, `GlfwException`, ...),
as copies would only add conversions.
So `kof-glfw` exports the wrapper, as the wrapper does with its own dependencies.

## Samples

The samples show the intended use, and are the acceptance criteria of the design.
The input and OpenGL samples exist as programs in `samples/`, which are more detailed than the code below.
The Vulkan sample has not been compiled, as its API does not exist yet.

### Input

```kotlin
@OptIn(ExperimentalUnicodeApi::class) // for appendCodePoint
fun main() {
  Glfw.initialize().use { glfw ->
    val window = glfw.createWindow(IntVector2(800, 600), "Input")
    val text = StringBuilder()

    window.keyEvents.listen { event ->
      if (event.key == GlfwKey.Escape && event.action == GlfwKeyAction.Press) window.shouldClose = true
    }
    window.textInput.listen { codePoint -> text.appendCodePoint(codePoint.toInt().toCodePoint()) }
    window.fileDrops.listen { paths -> println("Dropped $paths") }
    window.closeRequests.listen {
      if (text.isNotEmpty()) window.shouldClose = false // keeps the window open
    }

    // Wayland shows a window only after its first frame, and resizes it only with a new one
    window.context.makeCurrent()
    window.refreshRequests.listen { window.context.swapBuffers() }
    window.context.swapBuffers()

    while (!window.shouldClose) glfw.waitEvents()
  }
}
```

### OpenGL

```kotlin
@OptIn(ExperimentalForeignApi::class, GlfwNativeInterop::class) // for getProcAddress
fun main() {
  Glfw.initialize().use { glfw ->
    val window = glfw.createWindow(
      IntVector2(800, 600),
      "OpenGL",
      GlfwContextConfiguration.OpenGL(
        version = GlfwContextVersion(3, 3),
        profile = GlfwOpenGLProfile.Core,
        isForwardCompatible = true
      )
    )
    val context = window.context
    context.makeCurrent()
    context.setSwapInterval(1)
    val renderer = TriangleRenderer(context::getProcAddress) // class of the application

    fun renderFrame() {
      renderer.render(window.framebufferSize)
      context.swapBuffers()
    }

    // Windows and macOS block pollEvents() while the user resizes the window
    window.refreshRequests.listen { renderFrame() }

    while (!window.shouldClose) {
      renderFrame()
      glfw.pollEvents()
    }
  }
}
```

### Vulkan

```kotlin
fun main() {
  Glfw.initialize().use { glfw ->
    val vulkan = checkNotNull(glfw.vulkan) { "Vulkan is not available" }
    val window = glfw.createWindowWithoutContext(IntVector2(800, 600), "Vulkan")
    // VulkanRenderer is a class of the application, which creates and destroys the instance
    VulkanRenderer(vulkan.requiredInstanceExtensions).use { renderer ->
      val surface = vulkan.createSurface(renderer.instance, window) // extension of kof-glfw-vulkan
      renderer.attach(surface) // the application destroys the surface before the instance
      while (!window.shouldClose) {
        glfw.pollEvents()
        renderer.render(window.framebufferSize)
      }
    }
  }
}
```

## Session and lifetime

```kotlin
class Glfw : AutoCloseable {
  val platform: GlfwPlatform
  val vulkan: GlfwVulkanSupport?
  val isRawMouseMotionSupported: Boolean

  val monitors: List<GlfwMonitor>
  val primaryMonitor: GlfwMonitor?
  val monitorEvents: GlfwEventSource<GlfwMonitorEvent>
  val connectedJoysticks: List<GlfwJoystick>
  val joystickEvents: GlfwEventSource<GlfwJoystickEvent>

  fun createWindow(
    size: IntVector2,
    title: String,
    context: GlfwContextConfiguration = GlfwContextConfiguration.OpenGL(),
    configure: GlfwWindowConfiguration.() -> Unit = {}
  ): GlfwContextWindow
  fun createWindowWithoutContext(
    size: IntVector2,
    title: String,
    configure: GlfwWindowConfiguration.() -> Unit = {}
  ): GlfwContextlessWindow
  fun createCursor(image: GlfwImage, hotSpot: IntVector2): GlfwCursor
  fun createStandardCursorOrNull(shape: GlfwStandardCursorShape): GlfwCursor?
  fun joystick(id: Joystick): GlfwJoystick
  fun updateGamepadMappings(mappings: String)

  fun pollEvents()
  fun waitEvents()
  fun waitEvents(timeout: Duration)
  fun postEmptyEvent()

  companion object {
    fun initialize(configure: GlfwConfiguration.() -> Unit = {}): Glfw
  }
}
```

- There is one session at a time.
  `initialize` throws if GLFW is already initialized, also by the wrapper,
  as closing the session would terminate GLFW for the other user too.
- GLFW never resets init hints, so `initialize` sets all of them.
  Otherwise the configuration of an earlier session would leak into the next one.
- `Glfw.close()` closes all remaining windows and cursors and terminates GLFW.
  Closing anything twice has no effect.
- A monitor becomes invalid when it is disconnected, before the listeners of `monitorEvents` run,
  as only its name is left then.
  The `name` is read once, so it is available also for a disconnected monitor.
- GLFW may reuse the address of a disconnected monitor for another one,
  so the session keeps one `GlfwMonitor` per connected monitor and forgets it on disconnection.
  It sets the monitor callback from the beginning, as it must notice this also without listeners.
- GLFW takes the windows of a disconnected monitor out of full screen before it reports the disconnection.
  A window listener can enter full screen again then, so the session checks the windows once more,
  also the closed ones that are not destroyed yet, as they would use the monitor after GLFW freed it.
- The listeners of `monitorEvents` are the only ones that run after the GLFW call instead of during it.
  GLFW goes through its monitors during the call, and changing a video mode can make Windows send another change.
  GLFW would then report and free monitors twice.
- There are two exceptions to decision 2.
  `GlfwWindow.shouldClose` is `true` for a closed window,
  so a render loop ends normally if a listener closed the window.
  `GlfwContext.detach()` has no effect after the window was closed, so it can be called in a `finally` block.

### Closing in a listener

GLFW forbids destroying windows and cursors in a callback, and terminating itself there.
Callbacks run not only while polling: some window systems call them during other calls, such as resizing a window.
So the rule cannot depend on `pollEvents` alone:

- Outside of listeners, `close()` destroys the window immediately.
- In a listener, the window counts as closed immediately and gets no more events.
  It is destroyed as soon as the GLFW call that invoked the listener returns, also if a listener failed.
- `Glfw.close()` and processing events in a listener throw an `IllegalStateException`.
  Set `shouldClose` and leave the event loop instead of closing the session.

The session recognizes a listener also if none of its own GLFW calls is in progress:
the system sends events while the application shows a native dialog, or calls the wrapper directly.
Then the next call allowed only on the main thread destroys the window, before doing anything else.

A callback set with the wrapper is recognized only by a call of the session being in progress.
So it must not use this module while the application calls the wrapper directly.

## Optional features

Some features are missing on a platform or a system as a whole.
They are nullable objects, so a program does not compile without checking them:

| Object | Content | `null` |
|---|---|---|
| `window.placement: GlfwWindowPlacement?` | `var position`, `val moves` | on Wayland |
| `monitor.gamma: GlfwMonitorGamma?` | `val ramp`, `setRamp(ramp)`, `setExponent(exponent)` | on Wayland |
| `glfw.vulkan: GlfwVulkanSupport?` | `val requiredInstanceExtensions`, surface creation | without Vulkan |

```kotlin
window.placement?.position = IntVector2(100, 100)
```

A feature gets such an object only if all of this applies:

- Its availability cannot change while the object it belongs to exists.
- Several members are missing together.
- It can be checked without trying the call.

So these are different:

- Single actions a platform does not support, such as setting the icon or the opacity,
  throw a `FeatureUnavailableGlfwException`, as ignoring them would hide that nothing happened.
  GLFW reports some of them with another error, which the KDoc of the property tells.
- Setting the cursor position on Wayland works only while the cursor is disabled, so it throws otherwise.
- Raw mouse motion is a single setting, for which `glfw.isRawMouseMotionSupported` is enough.
  Disabling it is always allowed, although GLFW refuses even that without support.
- `glfw.createStandardCursorOrNull(shape)` returns `null` if the system has no cursor of this shape.
  As `window.cursor = null` selects the default cursor, its result can be assigned without a check.

A gamma ramp must have the size of the current one.
`setRamp` checks it, as a wrong size ends the process on old X11 servers.
On X11, a monitor can be gone before GLFW reports it.
`workArea` and entering full screen check its video modes first, as GLFW crashes without them.

GLFW has no query for placement and gamma, so their availability is derived from `glfw.platform`.
This has to be checked again with each update of GLFW.

`glfw.vulkan` is also `null` if Vulkan is available but GLFW cannot create surfaces with it, e.g. on headless systems.
A Vulkan loader that was found but is broken throws an `ApiUnavailableGlfwException`,
as this is a defect of the system, not a missing feature.

## Windows

```kotlin
val window = glfw.createWindow(
  IntVector2(1280, 720),
  "Game",
  GlfwContextConfiguration.OpenGLES(
    version = GlfwContextVersion(3, 0),
    framebuffer = GlfwFramebufferConfiguration(samples = 4),
    sharedWith = loaderWindow.context
  )
) {
  isResizable = false
  isVisible = false
}
```

```kotlin
sealed class GlfwWindow : AutoCloseable // everything that does not need a context

class GlfwContextWindow : GlfwWindow() {
  val context: GlfwContext
}

class GlfwContextlessWindow : GlfwWindow()
```

- The author of a program knows whether a window has a context, so checking it at runtime would be noise.
  The function creating the window determines its type instead:
  only a `GlfwContextWindow` has a context, and only a `GlfwContextlessWindow` can get a Vulkan surface.
- Window hints are global in GLFW and stay set for later windows.
  Both functions therefore reset them to the defaults first, then set the configured ones.
- `GlfwContextConfiguration` is a sealed type of `OpenGL` and `OpenGLES`.
  A profile or forward compatibility can be set only for OpenGL, where GLFW does not ignore them.
  It also contains the format of the framebuffer and the context to share objects with,
  as they have no meaning without a context.
- The context to share objects with must be open and not current on another thread.
  GLFW requires the latter only on Windows, but a program should not work on one platform by accident.
  Both contexts need the same creation API, which GLFW checks itself.
- The deprecated hints of the legacy accumulation and auxiliary buffers are available only in the wrapper.

Window state is available as properties, which always ask GLFW:
X11 applies changes with a delay, so remembered values could be wrong.

| GLFW | Kotlin |
|---|---|
| title, size, opacity | `var title`, `var size`, `var opacity` |
| framebuffer size, content scale, frame size | `val framebufferSize`, `val contentScale`, `val frameSize` |
| settable attributes | `var isResizable`, `var isDecorated`, `var isFloating`, ... |
| other attributes | `val isFocused`, `val isMaximized`, `val isHovered`, ... |
| position | `val placement: GlfwWindowPlacement?`, see [Optional features](#optional-features) |
| monitor | `val fullScreenMonitor`, `enterFullScreen(...)`, `leaveFullScreen(size, position)`, see below |
| limits | `setSizeLimits(minimum, maximum)`, `setAspectRatio(numerator, denominator)`, `clearAspectRatio()` |
| actions | `show()`, `hide()`, `focus()`, `iconify()`, `maximize()`, `restore()`, `requestAttention()`, `setIcon()` |

- `enterFullScreen(monitor)` keeps the video mode of the monitor, which is what most programs want.
  `enterFullScreen(monitor, size, refreshRate)` changes it to the closest supported one.
- Creating a window in full screen does the same: `fullScreenMonitor` alone keeps the video mode,
  and `fullScreenVideoMode` requests another one.
  GLFW would switch to the mode closest to the size of the window instead.
- `leaveFullScreen(size, position)` needs the new size of the window.
  Remembering the one before would be wrong if the window was created in full screen.
  The position is optional, as Wayland has none:
  without it, the window is centered on the monitor, so that its title bar is visible.
  The corner would need the size of the title bar, which X11 tells only later.
- macOS and Wayland do not show a hidden window that enters full screen, and GLFW ignores showing it then.
  So the window is shown before.

## Events

```kotlin
interface GlfwEventSource<out T> {
  /** Calls [listener] for each event until the returned registration is closed. */
  fun listen(listener: (T) -> Unit): AutoCloseable
}
```

| Source of `GlfwWindow` | Event |
|---|---|
| `keyEvents` | `GlfwKeyEvent(key, scancode, action, modifiers)` |
| `textInput` | code point (`UInt`) |
| `mouseButtonEvents` | `GlfwMouseButtonEvent(button, action, modifiers)` |
| `cursorMoves`, `scrolls` | `DoubleVector2` |
| `cursorHoverChanges`, `focusChanges`, `iconifyChanges`, `maximizeChanges` | `Boolean` |
| `fileDrops` | `List<String>` |
| `sizeChanges`, `framebufferSizeChanges`, `placement?.moves` | `IntVector2` |
| `contentScaleChanges` | `FloatVector2` |
| `closeRequests`, `refreshRequests` | `Unit` |

- One interface for all sources keeps the add-ons small: `asFlow()` is one function, not one per event.
- Listeners run on the main thread in the order of their registration, before the GLFW call returns.
  Only so can they reject a close request, or redraw while the user resizes the window.
- If a listener closes the window, the ones after it do not get the event, as they could not use the window anymore.
- If a listener throws, the others still run.
  The outermost GLFW call then throws the first exception, with the later ones suppressed, as in the wrapper.
- A listener that causes another event interrupts the current one.
  The listeners after it get the new event first and the outdated one last, so they should read the current state.
  Delaying the new event instead would break the promise that listeners run before the GLFW call returns.
- A listener added or removed during an event takes effect from the next event.
- The GLFW callback is set with the first listener, except the one for monitors.
  This matters for joysticks, as setting their callback initializes the joystick support of GLFW.
- GLFW has one callback per window and event.
  Setting it with the wrapper on a window of this module replaces all listeners of that event,
  including ones added later; the KDoc says so.
- Setting `shouldClose` in code sends no close request, as in GLFW.

## Input

- Polling: `window.isPressed(key)`, `window.isPressed(button)`, `var cursorPosition`.
- Modes: `var cursorMode`, `var hasStickyKeys`, `var hasStickyMouseButtons`, `var reportsLockKeys`,
  `var usesRawMouseMotion`.
- Key names: `glfw.keyName(key)` returns what a key produces in the current keyboard layout,
  e.g. for showing a keyboard shortcut, or `null` if it is unknown, not printable or missing on the keyboard.
  There is no variant for scancodes: GLFW has no names for unknown keys either,
  and returns control characters or errors for the scancodes of keys that are not printable.
  On Wayland, GLFW 3.4 crashes before it received the keyboard layout,
  so there the names are `null` until `keyName` is called while a window has the input focus.
- `var cursor: GlfwCursor?` returns `null` after the cursor was closed,
  as GLFW then switches back to the default cursor.
- Closing a cursor on Wayland while no mouse is connected can leave GLFW 3.4 with a pointer to freed memory,
  which it uses when a mouse is connected again.
  Never destroying cursors there would avoid this, but leak memory in every program, so it is not prevented.
- The hot spot of `createCursor` must be in the image, as another one ends the process on X11.
- `GlfwJoystick` stands for one of the 16 slots, not for a device, so it never becomes invalid.
  Its state is `null` if no device is connected.
  `joystickEvents` contains only changes, so `connectedJoysticks` returns the devices that were there before.
- `glfw.clipboardText` and `glfw.setClipboardText(text)`, which refuses text that GLFW would cut off at `\u0000`.
  `updateGamepadMappings` refuses it too.

Not included, but available in the wrapper:
the GLFW timer (Kotlin has `TimeSource.Monotonic`), user pointers (listeners can capture objects),
the error callback (it runs on any thread, and errors are thrown anyway) and custom allocators.

## Threads

- The session remembers the thread that called `initialize`.
  Everything GLFW restricts to the main thread checks it and throws an `IllegalStateException` naming the call.
- On macOS, `initialize` also checks that it runs on the main thread of the process,
  as window handling does not work on another one.
- These work on every thread: `postEmptyEvent()`, `shouldClose` and `GlfwContext`.
- Using a window on one thread while another one closes it is not synchronized.
  The application has to stop its render thread first, which must detach its context before it ends.
  Otherwise the window and the session cannot be closed anymore:
  GLFW forbids it while the context is current on another thread, and cannot tell that the thread has ended.

```kotlin
class GlfwContext {
  fun makeCurrent()
  fun detach()
  fun swapBuffers()
  fun setSwapInterval(interval: Int)
  fun isExtensionSupported(extension: String): Boolean
  @GlfwNativeInterop fun getProcAddress(name: String): GLFWglproc?
}
```

- The context remembers the thread it is current on.
  `makeCurrent()` on another thread and `close()` of the window or session throw while it is current elsewhere,
  which GLFW forbids without checking it.
- If making a context current fails, the previous one stays current or none is, depending on the platform.
  So the context then asks GLFW which one is current, instead of assuming it.
  The same applies to creating a window, as GLFW makes its context current for a moment.
- `detach()` has no effect if the context is not current on the calling thread, as it must not detach another one.
- A negative swap interval throws if the context has no extension for it, as it may end the process on X11.
- `swapBuffers()` requires the context to be current, as GLFW does with EGL, e.g. on Wayland.
- The swap interval, the extensions and the function addresses belong to the current context.
  Calling them on a context that is not current throws, instead of affecting another window.
- This is unreliable for contexts made current with the wrapper, so applications should not mix both.

## Access to the lower tiers

`GlfwWindow.handle`, `GlfwMonitor.handle` and `GlfwCursor.handle` return the handles of the wrapper.
They need the opt-in `GlfwNativeInterop`, as they bypass the checks above.
They are what the Vulkan module and the native access functions use.

## Add-ons

- `kof-glfw-vulkan`: `GlfwVulkanSupport.createSurface(instance, window)` and the variant with an allocator.
  It is an extension function, as `kof-glfw` does not depend on the Vulkan bindings.
  The surface belongs to the application, which has the Vulkan functions to destroy it.
- `kof-glfw-coroutines`: `GlfwEventSource<T>.asFlow()` and a dispatcher running coroutines in the event loop.
  A flow delivers events later, so it can neither reject a close request nor redraw during a resize.
  It must buffer without limit by default, as losing a key release would leave the key pressed.

## Tests

- The Null platform of GLFW delivers window events synchronously on every OS,
  so lifetime, deferred closing and listeners are testable without a display.
- Input events cannot be created with GLFW, and the `dispatch*Event` functions of the wrapper are internal.
  Setting a callback with the C bindings returns the previous one, though.
  A test can take the callback of the wrapper this way, set it again and call it.
- The Null platform has window positions and gamma ramps, and CI runs Linux tests only on X11.
  So the behavior on Wayland is tested only by the function deriving the availability from the platform,
  and by `GlfwWaylandTest`, which is skipped unless CI gets a headless Wayland compositor.
- The Null platform creates contexts only with OSMesa, so the tests of contexts use the platform of the test machine.
- The Null platform has all keys and supports raw mouse motion,
  so the tests of missing ones use the platform of the test machine.
- The Null platform has a monitor but no joysticks, and sends no connection events.
  Tests call the native callback for them, while the state of a connected joystick is not tested.
- Neither the Null platform nor CI has a monitor with several video modes or one that is switched off,
  so selecting a mode and the checks for missing ones are not tested.
- Each sample is a program that CI compiles.
  Its code is in the module `kof-glfw-samples`,
  as Kotlin Toolchain needs a separate application module for each operating system.

## Order of implementation

Each step is one pull request with its tests:

1. Module, session, main-thread check, and both window types with deferred closing.
2. Event sources, placement and input.
3. Context, with the input and OpenGL samples.
4. Monitors with gamma, full screen, cursors and joysticks.
5. `glfw.vulkan` and `kof-glfw-vulkan` with the Vulkan sample.
6. `kof-glfw-coroutines`.

New library modules must be added to `project.yaml`, `check-abi.sh`, `measure-coverage.sh`, the `setup-windows` action
and the Linux arm64 jobs of `build.yaml`.

## Open question

Should `kof-glfw-coroutines` be part of the first release?
It can follow later without changing `kof-glfw`.
