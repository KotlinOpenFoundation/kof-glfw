package io.github.kotlinopenfoundation.glfw.samples

private val samplesByName = mapOf(
  "input" to ::runInputSample,
  "opengl" to ::runOpenGLSample
)

/** Runs the sample named by the only element of [arguments]. */
fun runSample(arguments: Array<String>) {
  val sample = arguments.singleOrNull()?.let(samplesByName::get)
  if (sample == null) {
    println("Pass the name of a sample: ${samplesByName.keys.joinToString()}")
    return
  }

  sample()
}
