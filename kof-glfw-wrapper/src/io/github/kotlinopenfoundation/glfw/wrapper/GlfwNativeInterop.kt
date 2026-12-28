package io.github.kotlinopenfoundation.glfw.wrapper

/**
 * Marks wrapper APIs whose signatures expose Kotlin/Native C interop types (`CPointer`, `CFunction`, ...).
 *
 * They exist for interoperating with native code (OpenGL function loading, custom allocators, native handles)
 * and additionally require opting in to `kotlinx.cinterop.ExperimentalForeignApi`.
 * The rest of the wrapper API is usable without any C interop types.
 */
@RequiresOptIn(
  message = "This API exposes Kotlin/Native C interop types. Opt in with @OptIn(GlfwNativeInterop::class).",
  level = RequiresOptIn.Level.ERROR
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY, AnnotationTarget.TYPEALIAS)
annotation class GlfwNativeInterop
