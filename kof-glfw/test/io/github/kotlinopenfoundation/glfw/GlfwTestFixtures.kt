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

internal fun Glfw.createHiddenWindow(
  context: GlfwContextConfiguration = GlfwContextConfiguration.OpenGL()
): GlfwContextWindow = createWindow(IntVector2(320, 240), "kof-glfw context test", context) { isVisible = false }

/** Runs [block] on another thread and returns its result or failure. */
internal fun <T> onOtherThread(block: () -> T): Result<T> = withOtherThread { it.run(block) }

/** Runs [test] with another thread, which exists until [test] returns. */
@OptIn(ObsoleteWorkersApi::class)
internal fun <T> withOtherThread(test: (OtherThread) -> T): T {
  val worker = Worker.start()
  try {
    return test(OtherThread(worker))
  } finally {
    worker.requestTermination().result
  }
}

/** Runs [test] while [context] is current on another thread. */
internal fun withContextCurrentElsewhere(context: GlfwContext, test: () -> Unit) = withOtherThread { otherThread ->
  otherThread.run(context::makeCurrent).getOrThrow()
  try {
    test()
  } finally {
    // otherwise the session could not be closed, which would fail the following tests too
    otherThread.run(context::detach).getOrThrow()
  }
}

@OptIn(ObsoleteWorkersApi::class)
internal class OtherThread(private val worker: Worker) {

  /** Runs [block] on this thread and returns its result or failure. */
  fun <T> run(block: () -> T): Result<T> = worker.execute(TransferMode.SAFE, { block }) { runCatching(it) }.result
}
