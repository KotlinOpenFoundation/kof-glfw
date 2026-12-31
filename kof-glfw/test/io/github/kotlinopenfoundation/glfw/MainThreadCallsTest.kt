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
