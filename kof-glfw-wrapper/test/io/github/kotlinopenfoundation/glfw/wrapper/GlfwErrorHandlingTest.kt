package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwErrorCode
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwKey
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidEnumValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.InvalidValueGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.exception.NotInitializedGlfwException
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwError
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import kotlin.test.*
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalForeignApi::class)
class GlfwErrorHandlingTest {

  @AfterTest
  fun removeErrorCallback() {
    glfwSetErrorCallback(null)
  }

  @Test
  fun `calling GLFW before initialization throws NotInitializedGlfwException`() {
    assertFailsWith<NotInitializedGlfwException> { glfwGetMonitors() }
  }

  @Test
  fun `the thrown exception carries the error code of the reported error`() {
    val exception = assertFailsWith<NotInitializedGlfwException> { glfwGetMonitors() }

    assertEquals(GlfwErrorCode.NotInitialized, exception.code)
  }

  @Test
  fun `the error is cleared once the wrapper function has thrown`() {
    assertFailsWith<NotInitializedGlfwException> { glfwGetMonitors() }

    assertNull(glfwGetError())
  }

  /** The system can invoke callbacks without a call, e.g. while the application shows a native dialog. */
  @Test
  fun `a call in a callback does not throw the failure of an earlier callback`() {
    captureCallbackFailure { throw NoSuchElementException("earlier callback") }
    var wasCallSuccessful = false
    captureCallbackFailure {
      glfwGetVersionString()
      wasCallSuccessful = true
    }

    assertFailsWith<NoSuchElementException> { glfwGetVersionString() }
    assertTrue(wasCallSuccessful)
  }

  @Test
  fun `a discarded error is not thrown by the call in progress`() {
    glfwCall {
      io.github.kotlinopenfoundation.glfw.cinterop.glfwPollEvents()
      discardGlfwError(GlfwErrorCode.NotInitialized)
    }
  }

  @Test
  fun `discarding an error keeps one with another code`() {
    assertFailsWith<NotInitializedGlfwException> {
      glfwCall {
        io.github.kotlinopenfoundation.glfw.cinterop.glfwPollEvents()
        discardGlfwError(GlfwErrorCode.FeatureUnavailable)
      }
    }
  }

  @Test
  @OptIn(GlfwNativeInterop::class)
  fun `a native call returns the result of the called GLFW function`() {
    val result = glfwNativeCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwGetVersionString()?.toKString() }

    assertEquals(glfwGetVersionString(), result)
  }

  @Test
  @OptIn(GlfwNativeInterop::class)
  fun `a native call throws the exception of the error GLFW reported during it`() {
    assertFailsWith<NotInitializedGlfwException> {
      glfwNativeCall { io.github.kotlinopenfoundation.glfw.cinterop.glfwPollEvents() }
    }
  }

  @Test
  fun `the error callback receives the reported error`() {
    val reportedErrors = mutableListOf<GlfwError>()
    glfwSetErrorCallback { reportedErrors += it }

    assertFailsWith<NotInitializedGlfwException> { glfwGetMonitors() }

    assertEquals(listOf(GlfwErrorCode.NotInitialized), reportedErrors.map { it.code })
  }

  @Test
  fun `an exception thrown by the error callback is rethrown by the failing call`() {
    glfwSetErrorCallback { error("callback failure") }

    val exception = assertFailsWith<IllegalStateException> { glfwGetMonitors() }

    assertEquals("callback failure", exception.message)
  }

  @Test
  fun `the GLFW error is suppressed by the rethrown callback exception`() {
    glfwSetErrorCallback { error("callback failure") }

    val exception = assertFailsWith<IllegalStateException> { glfwGetMonitors() }

    assertIs<NotInitializedGlfwException>(exception.suppressedExceptions.single())
  }

  @Test
  fun `the error callback can read the reported error with glfwGetError`() {
    val readErrors = mutableListOf<GlfwError?>()
    glfwSetErrorCallback { readErrors += glfwGetError() }

    assertFailsWith<NotInitializedGlfwException> { glfwGetMonitors() }

    assertEquals(listOf(GlfwErrorCode.NotInitialized), readErrors.map { it?.code })
  }

  @Test
  fun `a call whose error the error callback read with glfwGetError still throws it`() {
    glfwSetErrorCallback { glfwGetError() }

    assertFailsWith<NotInitializedGlfwException> { glfwGetMonitors() }
  }

  @Test
  fun `every error code maps to an exception with that code`() {
    val exceptionCodes = GlfwErrorCode.entries.map { GlfwError(it, "description").toException().code }

    assertEquals(GlfwErrorCode.entries, exceptionCodes)
  }

  @Test
  fun `a GLFW call made during another call does not throw the pending callback failure`() = withGlfw {
    var nestedCallReturned = false

    assertFailsWith<IllegalStateException> {
      glfwCall {
        recordCallbackFailure(IllegalStateException("callback failure"))
        glfwGetTime()
        nestedCallReturned = true
      }
    }

    assertTrue(nestedCallReturned)
  }

  @Test
  fun `the outermost GLFW call throws the pending callback failure`() = withGlfw {
    val callbackFailure = IllegalStateException("callback failure")

    val thrown = assertFailsWith<IllegalStateException> {
      glfwCall {
        recordCallbackFailure(callbackFailure)
        glfwGetTime()
      }
    }

    assertSame(callbackFailure, thrown)
  }

  @Test
  fun `a GLFW call made during another call throws the GLFW error it caused`() {
    assertFailsWith<NotInitializedGlfwException> {
      glfwCall { glfwGetMonitors() }
    }
  }

  @Test
  fun `an error the enclosing call reports between callbacks is not thrown by a nested call`() = withGlfw {
    var secondNestedCallReturned = false

    assertFailsWith<InvalidEnumValueGlfwException> {
      glfwCall {
        io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)
        glfwGetTime()
        io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)
        glfwGetTime()
        secondNestedCallReturned = true
      }
    }

    assertTrue(secondNestedCallReturned)
  }

  @Test
  fun `a callback failure pending when a call fails in Kotlin is not thrown by the next call`() = withGlfw {
    assertFailsWith<IllegalArgumentException> {
      glfwCall {
        recordCallbackFailure(IllegalStateException("callback failure"))
        throw IllegalArgumentException("Kotlin failure")
      }
    }

    glfwGetTime()
  }

  @Test
  fun `a callback failure pending when a call fails in Kotlin is suppressed by that failure`() = withGlfw {
    val exception = assertFailsWith<IllegalArgumentException> {
      glfwCall {
        recordCallbackFailure(IllegalStateException("callback failure"))
        throw IllegalArgumentException("Kotlin failure")
      }
    }

    assertEquals("callback failure", exception.suppressedExceptions.single().message)
  }

  @Test
  fun `an error of an earlier direct GLFW call is not thrown by a wrapper function`() = withGlfw {
    io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)

    glfwGetTime()

    assertNull(glfwGetError())
  }

  @Test
  fun `an error of a direct GLFW call is returned by glfwGetError`() = withGlfw {
    io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)

    assertEquals(GlfwErrorCode.InvalidEnum, glfwGetError()?.code)
  }

  @Test
  fun `an error of an earlier direct GLFW call does not replace the error of a failing wrapper function`() = withGlfw {
    io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)

    assertFailsWith<InvalidValueGlfwException> { glfwSetTime((-1).seconds) }
  }

  @Test
  fun `a creation call returns the created object although GLFW reported an error`() = withGlfw {
    val created = glfwCreationCall(release = { fail("released $it") }) {
      io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)
      "created"
    }

    assertEquals("created", created)
  }

  @Test
  fun `an error reported by a successful creation is not thrown by the next call`() = withGlfw {
    glfwCreationCall(release = { fail("released $it") }) {
      io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)
      "created"
    }

    glfwGetTime()
  }

  @Test
  fun `an error of a successful creation read by the error callback is not thrown by the next call`() = withGlfw {
    glfwSetErrorCallback { glfwGetError() }
    glfwCreationCall(release = { fail("released $it") }) {
      io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)
      "created"
    }

    glfwGetTime()
  }

  @Test
  fun `a creation call that creates nothing throws the reported error`() = withGlfw {
    assertFailsWith<InvalidEnumValueGlfwException> {
      glfwCreationCall<String>(release = { fail("released $it") }) {
        io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)
        null
      }
    }
  }

  @Test
  fun `a creation call that creates nothing without reporting an error returns null`() = withGlfw {
    assertNull(glfwCreationCall<String>(release = { fail("released $it") }) { null })
  }

  @Test
  fun `a creation call during which a callback failed releases the created object`() = withGlfw {
    val released = mutableListOf<String>()

    assertFailsWith<IllegalStateException> {
      glfwCreationCall(release = { released += it }) {
        recordCallbackFailure(IllegalStateException("callback failure"))
        "created"
      }
    }

    assertEquals(listOf("created"), released)
  }

  @Test
  @OptIn(GlfwNativeInterop::class)
  fun `a native creation call returns the created object although GLFW reported an error`() = withGlfw {
    val created = glfwNativeCreationCall(release = { fail("released $it") }) {
      io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)
      "created"
    }

    assertEquals("created", created)
  }

  @Test
  @OptIn(GlfwNativeInterop::class)
  fun `a native creation call that creates nothing throws the reported error`() = withGlfw {
    assertFailsWith<InvalidEnumValueGlfwException> {
      glfwNativeCreationCall<String>(release = { fail("released $it") }) {
        io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)
        null
      }
    }
  }

  @Test
  fun `a failure to release the created object is suppressed by the callback failure`() = withGlfw {
    val exception = assertFailsWith<IllegalStateException> {
      glfwCreationCall(release = { throw IllegalArgumentException("release failure") }) {
        recordCallbackFailure(IllegalStateException("callback failure"))
        "created"
      }
    }

    assertEquals("release failure", exception.suppressedExceptions.single().message)
  }

  @Test
  fun `a creation call made during another call leaves the callback failure to that call`() = withGlfw {
    var created: String? = null

    assertFailsWith<IllegalStateException> {
      glfwCall {
        recordCallbackFailure(IllegalStateException("callback failure"))
        created = glfwCreationCall(release = { fail("released $it") }) {
          io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)
          "created"
        }
      }
    }

    assertEquals("created", created)
  }

  @Test
  fun `a call made during another call throws its error although the error callback read it`() = withGlfw {
    glfwSetErrorCallback { glfwGetError() }
    var nestedFailure: Throwable? = null

    glfwCall { nestedFailure = runCatching { glfwGetKeyScancode(GlfwKey.Unknown) }.exceptionOrNull() }

    assertIs<InvalidEnumValueGlfwException>(nestedFailure)
  }

  @Test
  fun `a call made during another call throws its error although the error callback called GLFW`() = withGlfw {
    glfwSetErrorCallback { glfwGetTime() }
    var nestedFailure: Throwable? = null

    glfwCall { nestedFailure = runCatching { glfwGetKeyScancode(GlfwKey.Unknown) }.exceptionOrNull() }

    assertIs<InvalidEnumValueGlfwException>(nestedFailure)
  }

  @Test
  fun `an error of a successful creation during another call is not thrown by that call`() = withGlfw {
    glfwSetErrorCallback { glfwGetTime() }

    glfwCall {
      glfwCreationCall(release = { fail("released $it") }) {
        io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)
        "created"
      }
    }
  }

  @Test
  fun `a failed call made during another call does not hide the error of that call`() = withGlfw {
    glfwSetErrorCallback { glfwGetTime() }

    assertFailsWith<InvalidEnumValueGlfwException> {
      glfwCall {
        io.github.kotlinopenfoundation.glfw.cinterop.glfwWindowHint(0, 0)
        assertFailsWith<InvalidValueGlfwException> { glfwSetTime((-1).seconds) }
      }
    }
  }
}
