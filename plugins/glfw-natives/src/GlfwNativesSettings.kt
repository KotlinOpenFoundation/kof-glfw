package io.github.kotlinopenfoundation.glfw.natives

import org.jetbrains.amper.plugins.Configurable

@Configurable
interface GlfwNativesSettings {

  /**
   * GLFW release version to download (and build on Linux).
   */
  val version: String get() = "3.4"

  /**
   * Kotlin package of the generated GLFW bindings.
   */
  val packageName: String get() = "io.github.kotlinopenfoundation.glfw.cinterop"
}
