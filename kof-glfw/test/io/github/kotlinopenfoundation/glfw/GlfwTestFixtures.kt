package io.github.kotlinopenfoundation.glfw

import io.github.kotlinopenfoundation.geometry.IntVector2
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwPlatform
import kotlin.native.concurrent.ObsoleteWorkersApi
import kotlin.native.concurrent.TransferMode
import kotlin.native.concurrent.Worker

/** Runs [test] on the GLFW Null platform, which delivers window events synchronously and needs no display. */
internal fun withNullPlatformSession(test: (Glfw) -> Unit) =
  Glfw.initialize { platform = GlfwPlatform.Null }.use(test)

internal fun withNullPlatformWindow(test: (Glfw, GlfwWindow) -> Unit) = withNullPlatformSession { glfw ->
  test(glfw, glfw.createTestWindow())
}

internal fun Glfw.createTestWindow(
  title: String = "kof-glfw test",
  configure: GlfwWindowConfiguration.() -> Unit = {}
): GlfwContextlessWindow = createWindowWithoutContext(IntVector2(320, 240), title, configure)

/** Runs [block] on another thread and returns its result or failure. */
@OptIn(ObsoleteWorkersApi::class)
internal fun <T> onOtherThread(block: () -> T): Result<T> {
  val worker = Worker.start()
  try {
    return worker.execute(TransferMode.SAFE, { block }) { runCatching(it) }.result
  } finally {
    worker.requestTermination().result
  }
}
