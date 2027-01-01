package io.github.kotlinopenfoundation.glfw.samples

import kotlinx.cinterop.*

/**
 * The OpenGL functions of the sample.
 * An application would use a binding of OpenGL instead, which Kotlin/Native does not contain for all platforms.
 *
 * @param getProcAddress Returns the address of an OpenGL function.
 */
@OptIn(ExperimentalForeignApi::class)
internal class OpenGL(private val getProcAddress: (String) -> CPointer<*>?) {

  val viewport = load<(Int, Int, Int, Int) -> Unit>("glViewport")
  val clearColor = load<(Float, Float, Float, Float) -> Unit>("glClearColor")
  val clear = load<(UInt) -> Unit>("glClear")
  val drawArrays = load<(UInt, Int, Int) -> Unit>("glDrawArrays")

  val createShader = load<(UInt) -> UInt>("glCreateShader")
  val shaderSource = load<(UInt, Int, CPointer<CPointerVar<ByteVar>>, CPointer<IntVar>?) -> Unit>("glShaderSource")
  val compileShader = load<(UInt) -> Unit>("glCompileShader")
  val getShader = load<(UInt, UInt, CPointer<IntVar>) -> Unit>("glGetShaderiv")

  val createProgram = load<() -> UInt>("glCreateProgram")
  val attachShader = load<(UInt, UInt) -> Unit>("glAttachShader")
  val linkProgram = load<(UInt) -> Unit>("glLinkProgram")
  val getProgram = load<(UInt, UInt, CPointer<IntVar>) -> Unit>("glGetProgramiv")
  val useProgram = load<(UInt) -> Unit>("glUseProgram")

  val genVertexArrays = load<(Int, CPointer<UIntVar>) -> Unit>("glGenVertexArrays")
  val bindVertexArray = load<(UInt) -> Unit>("glBindVertexArray")

  private fun <F : Function<*>> load(name: String): CPointer<CFunction<F>> =
    checkNotNull(getProcAddress(name)) { "OpenGL has no function $name" }.reinterpret()

  companion object {
    const val COLOR_BUFFER_BIT = 0x4000u
    const val TRIANGLES = 0x0004u
    const val FRAGMENT_SHADER = 0x8B30u
    const val VERTEX_SHADER = 0x8B31u
    const val COMPILE_STATUS = 0x8B81u
    const val LINK_STATUS = 0x8B82u
  }
}
