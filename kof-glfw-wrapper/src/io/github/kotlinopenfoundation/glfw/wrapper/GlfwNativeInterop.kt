package io.github.kotlinopenfoundation.glfw.wrapper

/**
 * Marks wrapper APIs whose signatures expose Kotlin/Native C interop types (`CPointer`, `CFunction`, ...)
 * or objects and IDs of the window system, or which exist only for calling the C bindings directly.
 *
 * They are meant for interoperating with native code (OpenGL function loading, custom allocators, native handles).
 * APIs exposing C interop types additionally require opting in to `kotlinx.cinterop.ExperimentalForeignApi`.
 * The rest of the wrapper API is usable without any C interop types.
 */
@RequiresOptIn(
  message = "This API is meant for interoperating with native code. Opt in with @OptIn(GlfwNativeInterop::class).",
  level = RequiresOptIn.Level.ERROR
)
@Retention(AnnotationRetention.BINARY)
@Target(
  AnnotationTarget.CLASS,
  AnnotationTarget.CONSTRUCTOR,
  AnnotationTarget.FUNCTION,
  AnnotationTarget.PROPERTY,
  AnnotationTarget.TYPEALIAS
)
annotation class GlfwNativeInterop
