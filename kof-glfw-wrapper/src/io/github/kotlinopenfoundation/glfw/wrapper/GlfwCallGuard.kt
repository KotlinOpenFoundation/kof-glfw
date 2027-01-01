package io.github.kotlinopenfoundation.glfw.wrapper

import io.github.kotlinopenfoundation.glfw.cinterop.GLFW_NO_ERROR
import io.github.kotlinopenfoundation.glfw.wrapper.enums.GlfwErrorCode
import io.github.kotlinopenfoundation.glfw.wrapper.exception.*
import io.github.kotlinopenfoundation.glfw.wrapper.types.GlfwError
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.cinterop.*
import kotlin.native.concurrent.ThreadLocal

// Kotlin exceptions must not propagate through C frames (undefined behavior in Kotlin/Native), so GLFW errors and
// failures of callbacks invoked by GLFW are thrown only after the native call that produced them has returned.

private val logger = KotlinLogging.logger("GLFW")

@ThreadLocal
private var pendingCallbackFailure: Throwable? = null

/** The [glfwCall] in progress on this thread; the innermost one while a callback calls GLFW during another call. */
@ThreadLocal
private var innermostCall: GlfwCallInProgress? = null

/**
 * A [glfwCall] in progress, made by a callback during [enclosingCall] unless that is `null`.
 *
 * GLFW keeps only one error per thread, so [reportedError] keeps the latest error of this call
 * once a callback dispatched by it makes another call or reads the error with [glfwGetError].
 */
private class GlfwCallInProgress(val enclosingCall: GlfwCallInProgress?) {
  var reportedError: GlfwError? = null
}

/** What went wrong during a [glfwCall]; [callbackFailure] is known only to the outermost call. */
internal class GlfwCallFailures(val glfwFailure: Throwable?, val callbackFailure: Throwable?) {

  /** Throws the callback failure with the GLFW failure suppressed, otherwise the GLFW failure, if any. */
  fun throwIfAny() {
    if (callbackFailure != null) {
      glfwFailure?.let(callbackFailure::addSuppressed)
      throw callbackFailure
    }
    if (glfwFailure != null) throw glfwFailure
  }
}

/**
 * Calls into GLFW and throws the failure the call produced: the first exception thrown by a callback GLFW invoked
 * during the call (with the GLFW error suppressed), otherwise the [GlfwException] matching the reported GLFW error.
 *
 * A call made by a callback during another GLFW call throws only the GLFW error it caused itself;
 * callback failures are thrown by the outermost call.
 */
internal inline fun <T> glfwCall(nativeCall: () -> T): T {
  val result = runGlfwCall(nativeCall)
  leaveGlfwCall().throwIfAny()
  return result
}

/**
 * Runs [nativeCall], which calls GLFW through the C bindings, with the error handling of the wrapper.
 *
 * Use it for GLFW functions the wrapper does not provide: a GLFW error reported during the call is thrown as the
 * matching [GlfwException].
 *
 * An exception thrown by a callback set with a wrapper function is rethrown by the outermost call.
 * Callbacks passed to the C bindings directly must not throw: their exceptions would propagate through C frames,
 * which is undefined behavior.
 *
 * @return The result of [nativeCall].
 */
@GlfwNativeInterop
fun <T> glfwNativeCall(nativeCall: () -> T): T = glfwCall(nativeCall)

/**
 * Variant of [glfwCall] for calls creating something that GLFW keeps until it is released.
 *
 * GLFW reports some errors, e.g. a failed video mode change, although the creation succeeded.
 * Throwing them would lose the only reference to the created object, so they are only logged.
 * If a callback failed during the call, [release] is called with the created object before the failure is thrown.
 *
 * @return The created object, or `null` if GLFW created nothing without reporting an error.
 */
internal inline fun <T : Any> glfwCreationCall(noinline release: (T) -> Unit, nativeCall: () -> T?): T? {
  val created = runGlfwCall(nativeCall)
  val failures = leaveGlfwCall()
  if (created == null) {
    failures.throwIfAny()
    return null
  }
  handleFailuresOfSuccessfulCreation(failures) { release(created) }
  return created
}

/**
 * Variant of [glfwNativeCall] for calls creating something that the application has to release.
 *
 * A GLFW error is thrown only if nothing was created. Otherwise it is only logged,
 * as throwing it would lose the only reference to the created object.
 * If a callback set with a wrapper function failed during the call, [release] is called with the created object
 * before the failure is rethrown.
 *
 * @param release Releases the created object.
 * @param nativeCall Calls GLFW and returns the created object, or `null` if the creation failed.
 * @return The created object, or `null` if the creation failed without a GLFW error.
 */
@GlfwNativeInterop
fun <T : Any> glfwNativeCreationCall(release: (T) -> Unit, nativeCall: () -> T?): T? =
  glfwCreationCall(release, nativeCall)

/** Runs [nativeCall]; the caller must end the call with [leaveGlfwCall], unless the Kotlin part of the call throws. */
internal inline fun <T> runGlfwCall(nativeCall: () -> T): T {
  enterGlfwCall()
  return try {
    nativeCall()
  } catch (failure: Throwable) {
    leaveGlfwCallAfter(failure)
    throw failure
  }
}

/**
 * Runs the body of a callback invoked by GLFW, keeping any exception it throws
 * until the GLFW call that dispatched the callback returns (see [glfwCall]).
 */
internal inline fun captureCallbackFailure(callbackBody: () -> Unit) {
  captureCallbackFailure(Unit, callbackBody)
}

/**
 * Variant of [captureCallbackFailure] for callbacks that must return a value to GLFW,
 * which is [resultOnFailure] if they fail.
 */
internal inline fun <T> captureCallbackFailure(resultOnFailure: T, callbackBody: () -> T): T {
  val isOutsideCall = enterCallback()
  return try {
    callbackBody()
  } catch (failure: Throwable) {
    recordCallbackFailure(failure)
    resultOnFailure
  } finally {
    if (isOutsideCall) leaveCallbackOutsideCall()
  }
}

/**
 * Starts a callback and returns whether the system invoked it without a [glfwCall], e.g. during a native dialog.
 *
 * It then counts as a call itself. Otherwise, a call made by the callback would be the outermost one,
 * and throw the failure of an earlier callback that has nothing to do with it.
 */
internal fun enterCallback(): Boolean {
  if (innermostCall != null) return false
  innermostCall = GlfwCallInProgress(enclosingCall = null)
  return true
}

/** Ends a callback for which [enterCallback] returned `true`; its failure stays pending until the next call. */
internal fun leaveCallbackOutsideCall() {
  innermostCall?.reportedError?.let { logger.warn { "GLFW reported an error before or in a callback made without a call: $it" } }
  innermostCall = null
}

internal fun recordCallbackFailure(failure: Throwable) {
  val pending = pendingCallbackFailure
  if (pending == null) {
    pendingCallbackFailure = failure
    return
  }
  pending.addSuppressed(failure)
}

internal fun enterGlfwCall() {
  val enclosingCall = innermostCall
  if (enclosingCall == null) discardEarlierError() else keepReportedError(enclosingCall)
  innermostCall = GlfwCallInProgress(enclosingCall)
}

/** Clears an error left by a GLFW call made without the wrapper, which the starting call must not throw as its own. */
private fun discardEarlierError() {
  takeGlfwError()?.let { logger.warn { "Discarded GLFW error of an earlier call made without the wrapper: $it" } }
}

private fun keepReportedError(call: GlfwCallInProgress) {
  takeGlfwError()?.let { call.reportedError = it }
}

/** Ends the innermost call and returns its failures; callback failures stay pending until the outermost call ends. */
internal fun leaveGlfwCall(): GlfwCallFailures {
  val call = checkNotNull(innermostCall) { "No GLFW call is in progress on this thread" }
  innermostCall = call.enclosingCall
  val glfwFailure: Throwable? = try {
    (takeGlfwError() ?: call.reportedError)?.toException()
  } catch (unknownError: IllegalStateException) {
    unknownError
  }
  if (call.enclosingCall != null) return GlfwCallFailures(glfwFailure, callbackFailure = null)

  val callbackFailure = pendingCallbackFailure
  pendingCallbackFailure = null
  return GlfwCallFailures(glfwFailure, callbackFailure)
}

/**
 * Ends a call whose Kotlin part threw [failure], keeping the other failures of the call
 * as suppressed exceptions of [failure], so they are not thrown by a later call.
 */
internal fun leaveGlfwCallAfter(failure: Throwable) {
  try {
    leaveGlfwCall().throwIfAny()
  } catch (pending: Throwable) {
    if (pending !== failure) failure.addSuppressed(pending)
  }
}

/** Throws a callback failure after releasing the created object; GLFW errors alone are only logged. */
internal fun handleFailuresOfSuccessfulCreation(failures: GlfwCallFailures, releaseCreated: () -> Unit) {
  if (failures.callbackFailure == null) {
    failures.glfwFailure?.let { logger.warn { "GLFW reported an error although the creation succeeded: $it" } }
    return
  }

  runCatching(releaseCreated).exceptionOrNull()?.let(failures.callbackFailure::addSuppressed)
  failures.throwIfAny()
}

/**
 * Returns and clears the last GLFW error of the calling thread for the application;
 * during a [glfwCall] the error is kept, so that call still throws it.
 */
internal fun takeGlfwErrorForApplication(): GlfwError? {
  val error = takeGlfwError()
  if (error != null) innermostCall?.reportedError = error
  return error
}

/** Forgets the last GLFW error if it has [code]; the call in progress still throws another one. */
internal fun discardGlfwError(code: GlfwErrorCode) {
  val error = takeGlfwError() ?: return
  if (error.code == code) {
    logger.debug { "Discarded GLFW error: $error" }
    return
  }
  innermostCall?.reportedError = error
}

/** Returns and clears the last GLFW error of the calling thread. */
@OptIn(ExperimentalForeignApi::class)
internal fun takeGlfwError(): GlfwError? = memScoped {
  val description = allocPointerTo<ByteVar>()
  val code = io.github.kotlinopenfoundation.glfw.cinterop.glfwGetError(description.ptr)
  if (GLFW_NO_ERROR == code) return null
  glfwErrorOf(code, description.value?.toKString())
}

internal fun glfwErrorOf(code: Int, description: String?): GlfwError {
  val errorCode = checkNotNull(GlfwErrorCode.fromGlfwValue(code)) { "GLFW reported unknown error code $code: $description" }
  return GlfwError(errorCode, description.orEmpty())
}

internal fun GlfwError.toException(): GlfwException {
  logger.debug { "GLFW error $code: $description" }
  return when (code) {
    GlfwErrorCode.NotInitialized -> NotInitializedGlfwException(description)
    GlfwErrorCode.NoCurrentContext -> NoCurrentContextGlfwException(description)
    GlfwErrorCode.InvalidEnum -> InvalidEnumValueGlfwException(description)
    GlfwErrorCode.InvalidValue -> InvalidValueGlfwException(description)
    GlfwErrorCode.OutOfMemory -> OutOfMemoryGlfwException(description)
    GlfwErrorCode.ApiUnavailable -> ApiUnavailableGlfwException(description)
    GlfwErrorCode.VersionUnavailable -> VersionUnavailableGlfwException(description)
    GlfwErrorCode.PlatformError -> PlatformErrorGlfwException(description)
    GlfwErrorCode.FormatUnavailable -> FormatUnavailableGlfwException(description)
    GlfwErrorCode.NoWindowContext -> NoWindowContextGlfwException(description)
    GlfwErrorCode.CursorUnavailable -> CursorUnavailableGlfwException(description)
    GlfwErrorCode.FeatureUnavailable -> FeatureUnavailableGlfwException(description)
    GlfwErrorCode.FeatureUnimplemented -> FeatureNotImplementedGlfwException(description)
    GlfwErrorCode.PlatformUnavailable -> PlatformUnavailableGlfwException(description)
  }
}
