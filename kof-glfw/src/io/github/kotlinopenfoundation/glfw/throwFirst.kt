package io.github.kotlinopenfoundation.glfw

/** Throws the first of these failures with the other ones suppressed, unless there are none. */
internal fun List<Throwable>.throwFirst() {
  val first = firstOrNull() ?: return
  drop(1).forEach(first::addSuppressed)
  throw first
}
