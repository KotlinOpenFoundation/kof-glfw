package io.github.kotlinopenfoundation.glfw

import kotlin.test.*

class MainThreadCallsTest {

  private val calls = MainThreadCalls()
  private val steps = mutableListOf<String>()

  @Test
  fun `a release outside of a call runs immediately`() {
    calls.release("close") { steps += "release" }

    assertEquals(listOf("release"), steps)
  }

  @Test
  fun `a release during a call runs after the outermost call`() {
    calls.run("outer") {
      calls.run("nested") {
        calls.release("close") { steps += "release" }
        steps += "nested"
      }
      steps += "outer"
    }

    assertEquals(listOf("nested", "outer", "release"), steps)
  }

  @Test
  fun `an action after the call can release objects`() {
    calls.run("outer") {
      calls.runCallback {
        calls.runAfterCall {
          calls.release("close") { steps += "release" }
          steps += "action"
        }
      }
      steps += "outer"
    }

    assertEquals(listOf("outer", "action", "release"), steps)
  }

  @Test
  fun `a release requested by another release runs too`() {
    calls.run("outer") {
      calls.release("close") {
        calls.release("close") { steps += "second" }
        steps += "first"
      }
    }

    assertEquals(listOf("first", "second"), steps)
  }

  @Test
  fun `a release in a callback without a call runs before the next call`() {
    calls.runCallback {
      calls.release("close") { steps += "release" }
      calls.run("nested") { steps += "nested" }
    }
    steps += "callback returned"

    calls.run("next") { steps += "next" }

    assertEquals(listOf("nested", "callback returned", "release", "next"), steps)
  }

  @Test
  fun `a failed release of an earlier callback is thrown after the next call`() {
    val releaseFailure = IllegalArgumentException("release")
    calls.runCallback { calls.release("close") { throw releaseFailure } }

    val thrown = assertFailsWith<IllegalArgumentException> { calls.run("next") { steps += "next" } }

    assertSame(releaseFailure, thrown)
    assertEquals(listOf("next"), steps)
  }

  @Test
  fun `a call is still in progress after a callback invoked during it`() {
    calls.run("outer") {
      calls.runCallback { steps += "callback" }
      calls.release("close") { steps += "release" }
      steps += "outer"
    }

    assertEquals(listOf("callback", "outer", "release"), steps)
  }

  @Test
  fun `code after a failed callback is not considered to run in one`() {
    assertFails { calls.runCallback { error("callback") } }

    assertFalse(calls.isCallInProgress)
  }

  @Test
  fun `a failed call still runs the releases and throws its failure first`() {
    val callFailure = IllegalArgumentException("call")
    val releaseFailure = IllegalArgumentException("release")

    val thrown = assertFailsWith<IllegalArgumentException> {
      calls.run("outer") {
        calls.release("close") { throw releaseFailure }
        calls.release("close") { steps += "second" }
        throw callFailure
      }
    }

    assertSame(callFailure, thrown)
    assertEquals(listOf<Throwable>(releaseFailure), thrown.suppressedExceptions)
    assertEquals(listOf("second"), steps)
  }

  @Test
  fun `a call after a failed one is not considered nested`() {
    assertFails { calls.run("failing") { error("call") } }

    assertFalse(calls.isCallInProgress)
  }

  @Test
  fun `a call on another thread is refused with its name`() {
    val failure = onOtherThread { calls.run("Glfw.pollEvents") { steps += "call" } }.exceptionOrNull()

    assertIs<IllegalStateException>(failure)
    assertContains(failure.message.orEmpty(), "Glfw.pollEvents")
    assertEquals(emptyList(), steps)
  }
}
