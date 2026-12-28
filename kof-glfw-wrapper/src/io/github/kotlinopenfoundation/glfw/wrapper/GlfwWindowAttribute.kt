package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.cinterop.*
import io.github.kotlinopenfoundation.glfw.wrapper.enums.*
import io.github.kotlinopenfoundation.glfw.wrapper.hints.enumFromGlfwInt
import io.github.kotlinopenfoundation.glfw.wrapper.hints.enumFromGlfwIntOrNull
import io.github.kotlinopenfoundation.glfw.wrapper.hints.isGlfwTrue
import kotlinx.cinterop.ExperimentalForeignApi

/** Context creation API GLFW reports for a window without a context; GLFW has no constant for it. */
private const val NO_CONTEXT_CREATION_API = 0

/**
 * Window and context attributes that can be queried with [glfwGetWindowAttrib].
 *
 * The attributes that can also be changed after window creation are [GlfwSettableWindowAttribute]s.
 *
 * See the [GLFW window attributes guide](https://www.glfw.org/docs/3.4/window_guide.html#window_attribs) for details.
 *
 * @param T The Kotlin type the attribute value is mapped to.
 * @since GLFW 3.0
 */
@OptIn(ExperimentalForeignApi::class)
sealed class GlfwWindowAttribute<T>(
  internal val glfwConstant: Int,
  internal val fromGlfwInt: (Int) -> T
) {

  /** Whether the window has input focus. */
  data object Focused : GlfwWindowAttribute<Boolean>(GLFW_FOCUSED, ::isGlfwTrue)

  /**
   * Whether the window is iconified (minimized).
   * Always `false` on Wayland, which provides no way to check it.
   */
  data object Iconified : GlfwWindowAttribute<Boolean>(GLFW_ICONIFIED, ::isGlfwTrue)

  /**
   * Whether the window is maximized.
   *
   * @since GLFW 3.2
   */
  data object Maximized : GlfwWindowAttribute<Boolean>(GLFW_MAXIMIZED, ::isGlfwTrue)

  /**
   * Whether the cursor is directly over the content area of the window, with no other windows between.
   *
   * @since GLFW 3.3
   */
  data object Hovered : GlfwWindowAttribute<Boolean>(GLFW_HOVERED, ::isGlfwTrue)

  /** Whether the window is visible. */
  data object Visible : GlfwWindowAttribute<Boolean>(GLFW_VISIBLE, ::isGlfwTrue)

  /** Whether the windowed mode window is resizable by the user. */
  data object Resizable : GlfwSettableWindowAttribute(GLFW_RESIZABLE)

  /** Whether the windowed mode window has decorations such as a border and a title bar. */
  data object Decorated : GlfwSettableWindowAttribute(GLFW_DECORATED)

  /**
   * Whether the full screen window is iconified on focus loss or a close widget.
   *
   * @since GLFW 3.1
   */
  data object AutoIconify : GlfwSettableWindowAttribute(GLFW_AUTO_ICONIFY)

  /**
   * Whether the windowed mode window is floating (always on top).
   *
   * @since GLFW 3.1
   */
  data object Floating : GlfwSettableWindowAttribute(GLFW_FLOATING)

  /**
   * Whether the window has a transparent framebuffer.
   *
   * @since GLFW 3.3
   */
  data object TransparentFramebuffer : GlfwWindowAttribute<Boolean>(GLFW_TRANSPARENT_FRAMEBUFFER, ::isGlfwTrue)

  /**
   * Whether the window is given input focus when [glfwShowWindow] is called.
   *
   * @since GLFW 3.3
   */
  data object FocusOnShow : GlfwSettableWindowAttribute(GLFW_FOCUS_ON_SHOW)

  /**
   * Whether mouse events pass through the window to whatever is beneath it; only supported for undecorated windows.
   *
   * @since GLFW 3.4
   */
  data object MousePassthrough : GlfwSettableWindowAttribute(GLFW_MOUSE_PASSTHROUGH)

  /**
   * Whether the framebuffer is double buffered.
   *
   * @since GLFW 3.1
   */
  data object DoubleBuffer : GlfwWindowAttribute<Boolean>(GLFW_DOUBLEBUFFER, ::isGlfwTrue)

  /** The client API provided by the context of the window. */
  data object ClientApi : GlfwWindowAttribute<GlfwClientApi>(GLFW_CLIENT_API, { enumFromGlfwInt<GlfwClientApi>(it) })

  /**
   * The context creation API used to create the context of the window, or `null` if the window has no context.
   *
   * @since GLFW 3.2
   */
  data object ContextCreationApi : GlfwWindowAttribute<GlfwContextCreationApi?>(
    GLFW_CONTEXT_CREATION_API,
    { enumFromGlfwIntOrNull<GlfwContextCreationApi>(it, NO_CONTEXT_CREATION_API) }
  )

  /** The major version of the context of the window. */
  data object ContextVersionMajor : GlfwWindowAttribute<Int>(GLFW_CONTEXT_VERSION_MAJOR, { it })

  /** The minor version of the context of the window. */
  data object ContextVersionMinor : GlfwWindowAttribute<Int>(GLFW_CONTEXT_VERSION_MINOR, { it })

  /** The revision number of the context of the window. */
  data object ContextRevision : GlfwWindowAttribute<Int>(GLFW_CONTEXT_REVISION, { it })

  /** Whether the OpenGL context is forward-compatible. */
  data object OpenGLForwardCompat : GlfwWindowAttribute<Boolean>(GLFW_OPENGL_FORWARD_COMPAT, ::isGlfwTrue)

  /** Whether the context is in debug mode. */
  data object ContextDebug : GlfwWindowAttribute<Boolean>(GLFW_CONTEXT_DEBUG, ::isGlfwTrue)

  /** The OpenGL profile of the context, or `null` if unknown or the context is an OpenGL ES context. */
  data object OpenGLProfile : GlfwWindowAttribute<GlfwOpenGLProfile?>(
    GLFW_OPENGL_PROFILE,
    { enumFromGlfwIntOrNull<GlfwOpenGLProfile>(it, GLFW_OPENGL_ANY_PROFILE) }
  )

  /**
   * The release behavior of the context, or `null` for the default behavior of the platform.
   *
   * @since GLFW 3.1
   */
  data object ContextReleaseBehavior : GlfwWindowAttribute<GlfwContextReleaseBehavior?>(
    GLFW_CONTEXT_RELEASE_BEHAVIOR,
    { enumFromGlfwIntOrNull<GlfwContextReleaseBehavior>(it, GLFW_ANY_RELEASE_BEHAVIOR) }
  )

  /**
   * Whether the context generates no errors; what would have caused an error is undefined behavior instead.
   *
   * @since GLFW 3.2
   */
  data object ContextNoError : GlfwWindowAttribute<Boolean>(GLFW_CONTEXT_NO_ERROR, ::isGlfwTrue)

  /** The robustness strategy of the context, or `null` if it does not use robustness. */
  data object ContextRobustness : GlfwWindowAttribute<GlfwContextRobustness?>(
    GLFW_CONTEXT_ROBUSTNESS,
    { enumFromGlfwIntOrNull<GlfwContextRobustness>(it, GLFW_NO_ROBUSTNESS) }
  )
}

/**
 * Window attributes that can also be changed after window creation with [glfwSetWindowAttrib].
 *
 * @since GLFW 3.3
 */
sealed class GlfwSettableWindowAttribute(glfwConstant: Int) : GlfwWindowAttribute<Boolean>(glfwConstant, ::isGlfwTrue)
