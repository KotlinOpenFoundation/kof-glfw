package io.github.kotlinopenfoundation.glfw.vulkan.wrapper

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.glfwCreateWindow
import io.github.kotlinopenfoundation.glfw.wrapper.glfwWindowHint
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle

/** The window is destroyed when GLFW is terminated after the test. */
internal fun createHiddenWindow(clientApi: GlfwClientApi = GlfwClientApi.NoApi): GlfwWindowHandle {
  glfwWindowHint(GlfwWindowHint.Visible, false)
  glfwWindowHint(GlfwWindowHint.ClientApi, clientApi)
  return glfwCreateWindow(IntVector2(320, 240), "kof-glfw-vulkan-wrapper test")
}
