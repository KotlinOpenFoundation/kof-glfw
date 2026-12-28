package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwClientApi
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwInitHint
import io.github.kotlinopenfoundation.glfw.wrapper.hints.GlfwWindowHint
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwWindowHandle
import io.github.kotlinopenfoundation.geometry.IntVector2

internal fun withGlfw(test: () -> Unit) = withGlfwReturning(test)

internal fun <T> withGlfwReturning(test: () -> T): T {
  glfwInit()
  try {
    return test()
  } finally {
    glfwTerminate()
  }
}

/** Runs [test] with a hidden window without a client API context; [setHints] may override the window hints. */
internal fun withHiddenWindow(setHints: () -> Unit = {}, test: (GlfwWindowHandle) -> Unit) = withGlfw {
  glfwDefaultWindowHints()
  glfwWindowHint(GlfwWindowHint.Visible, false)
  glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.NoApi)
  setHints()
  val window = glfwCreateWindow(IntVector2(320, 240), "kof-glfw-wrapper test")
  try {
    test(window)
  } finally {
    glfwDestroyWindow(window)
  }
}

/**
 * Runs [test] on the GLFW Null platform, which has a monitor and delivers window events synchronously,
 * independent of the display of the test machine.
 */
internal fun withNullPlatform(test: () -> Unit) = withNullPlatformReturning(test)

internal fun <T> withNullPlatformReturning(test: () -> T): T {
  glfwInitHint(GlfwInitHint.Platform, GlfwPlatform.Null)
  try {
    return withGlfwReturning(test)
  } finally {
    glfwInitHint(GlfwInitHint.Platform, null)
  }
}

internal fun withNullPlatformWindow(test: (GlfwWindowHandle) -> Unit) = withNullPlatform {
  glfwWindowHint(GlfwWindowHint.Visible, false)
  glfwWindowHint(GlfwWindowHint.ClientApi, GlfwClientApi.NoApi)
  val window = glfwCreateWindow(IntVector2(320, 240), "kof-glfw-wrapper Null platform test")
  try {
    test(window)
  } finally {
    glfwDestroyWindow(window)
  }
}
