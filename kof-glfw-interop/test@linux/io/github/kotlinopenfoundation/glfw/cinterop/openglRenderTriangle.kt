@file:OptIn(ExperimentalForeignApi::class)

package io.github.kotlinopenfoundation.glfw.cinterop

import kotlinx.cinterop.CFunction
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointed
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.invoke
import kotlinx.cinterop.reinterpret

// Kotlin/Native has no platform OpenGL bindings for Linux, and Kotlin Toolchain does not support
// test-only cinterop definitions, so the OpenGL 1.x functions are loaded at runtime through GLFW
// (like the modern functions in the common GL object). Values are taken from GL/gl.h.
actual val GL_TRUE: UInt = 1u
actual val GL_FALSE: UInt = 0u
actual val GL_INFO_LOG_LENGTH: UInt = 0x8B84u
actual val GL_COMPILE_STATUS: UInt = 0x8B81u
actual val GL_LINK_STATUS: UInt = 0x8B82u
actual val GL_VERTEX_SHADER: UInt = 0x8B31u
actual val GL_FRAGMENT_SHADER: UInt = 0x8B30u
actual val GL_FLOAT: UInt = 0x1406u
actual val GL_RGB: UInt = 0x1907u
actual val GL_UNSIGNED_BYTE: UInt = 0x1401u
actual val GL_COLOR_BUFFER_BIT: UInt = 0x00004000u
actual val GL_TRIANGLES: UInt = 0x0004u

private val _glViewport: CPointer<CFunction<(Int, Int, Int, Int) -> Unit>> by lazy { loadGl("glViewport") }
private val _glClearColor: CPointer<CFunction<(Float, Float, Float, Float) -> Unit>> by lazy { loadGl("glClearColor") }
private val _glClear: CPointer<CFunction<(UInt) -> Unit>> by lazy { loadGl("glClear") }
private val _glDrawArrays: CPointer<CFunction<(UInt, Int, Int) -> Unit>> by lazy { loadGl("glDrawArrays") }
private val _glReadPixels: CPointer<CFunction<(Int, Int, Int, Int, UInt, UInt, COpaquePointer?) -> Unit>> by lazy {
  loadGl("glReadPixels")
}

private fun <T : CPointed> loadGl(name: String): CPointer<T> =
  (glfwGetProcAddress(name) ?: error("Failed to load OpenGL function: $name")).reinterpret()

actual fun glViewport(x: Int, y: Int, width: Int, height: Int) =
  _glViewport(x, y, width, height)

actual fun glClearColor(r: Float, g: Float, b: Float, a: Float) =
  _glClearColor(r, g, b, a)

actual fun glClear(mask: UInt) =
  _glClear(mask)

actual fun glDrawArrays(mode: UInt, first: Int, count: Int) =
  _glDrawArrays(mode, first, count)

actual fun glReadPixels(x: Int, y: Int, width: Int, height: Int, format: UInt, type: UInt, pixels: COpaquePointer?) =
  _glReadPixels(x, y, width, height, format, type, pixels)
