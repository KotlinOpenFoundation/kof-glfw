package io.github.kotlinopenfoundation.glfw.samples

import io.github.kotlinopenfoundation.geometry.IntVector2
import kotlinx.cinterop.*

private const val VERTEX_COUNT = 3
private const val BACKGROUND_BRIGHTNESS = 0.1f

private const val VERTEX_SHADER = """
  #version 330 core
  const vec2 positions[3] = vec2[](vec2(-0.6, -0.5), vec2(0.6, -0.5), vec2(0.0, 0.6));
  const vec3 colors[3] = vec3[](vec3(1.0, 0.3, 0.3), vec3(0.3, 1.0, 0.3), vec3(0.3, 0.3, 1.0));
  out vec3 color;

  void main() {
    gl_Position = vec4(positions[gl_VertexID], 0.0, 1.0);
    color = colors[gl_VertexID];
  }
"""

private const val FRAGMENT_SHADER = """
  #version 330 core
  in vec3 color;
  out vec4 fragmentColor;

  void main() {
    fragmentColor = vec4(color, 1.0);
  }
"""

/**
 * Draws a triangle with the current OpenGL context, which must have version 3.3.
 *
 * Its OpenGL objects are deleted with the context.
 *
 * @param getProcAddress Returns the address of an OpenGL function.
 */
@OptIn(ExperimentalForeignApi::class)
internal class TriangleRenderer(getProcAddress: (String) -> CPointer<*>?) {

  private val gl = OpenGL(getProcAddress)

  init {
    val program = gl.createProgram()
    gl.attachShader(program, compileShader(OpenGL.VERTEX_SHADER, VERTEX_SHADER))
    gl.attachShader(program, compileShader(OpenGL.FRAGMENT_SHADER, FRAGMENT_SHADER))
    gl.linkProgram(program)
    check(status { gl.getProgram(program, OpenGL.LINK_STATUS, it) }) { "OpenGL failed to link the shader program" }
    gl.useProgram(program)

    // the vertices are part of the shader, but the core profile draws nothing without a vertex array
    memScoped {
      val vertexArray = alloc<UIntVar>()
      gl.genVertexArrays(1, vertexArray.ptr)
      gl.bindVertexArray(vertexArray.value)
    }
  }

  fun render(framebufferSize: IntVector2) {
    gl.viewport(0, 0, framebufferSize.x, framebufferSize.y)
    gl.clearColor(BACKGROUND_BRIGHTNESS, BACKGROUND_BRIGHTNESS, BACKGROUND_BRIGHTNESS, 1f)
    gl.clear(OpenGL.COLOR_BUFFER_BIT)
    gl.drawArrays(OpenGL.TRIANGLES, 0, VERTEX_COUNT)
  }

  private fun compileShader(type: UInt, source: String): UInt {
    val shader = gl.createShader(type)
    memScoped {
      val sources = alloc<CPointerVar<ByteVar>>()
      // the version must be in the first line
      sources.value = source.trimIndent().cstr.ptr
      gl.shaderSource(shader, 1, sources.ptr, null)
    }
    gl.compileShader(shader)
    check(status { gl.getShader(shader, OpenGL.COMPILE_STATUS, it) }) { "OpenGL failed to compile the shader:$source" }
    return shader
  }

  private fun status(query: (CPointer<IntVar>) -> Unit): Boolean = memScoped {
    val status = alloc<IntVar>()
    query(status.ptr)
    status.value != 0
  }
}
