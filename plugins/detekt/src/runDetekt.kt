package io.github.kotlinopenfoundation.detekt

import org.jetbrains.amper.plugins.Classpath
import org.jetbrains.amper.plugins.Input
import org.jetbrains.amper.plugins.Output
import org.jetbrains.amper.plugins.TaskAction
import java.io.File
import java.nio.file.Path
import kotlin.io.path.createParentDirectories
import kotlin.io.path.div
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.pathString

private const val DETEKT_MAIN_CLASS = "dev.detekt.cli.Main"
private const val DETEKT_FINDINGS_EXIT_CODE = 2

/**
 * Analyzes the Kotlin sources in [moduleDir] and fails if detekt reports a finding.
 *
 * The analysis has no type information, as detekt cannot resolve types from Kotlin/Native libraries.
 *
 * @param projectDir the file paths in [sarifReport] are relative to it, as GitHub code scanning requires
 */
@TaskAction
fun runDetekt(
  @Input detektClasspath: Classpath,
  projectDir: String,
  @Input moduleDir: Path,
  @Input configFile: Path,
  @Output sarifReport: Path,
) {
  val sourceDirs = moduleDir.listDirectoryEntries().filter { it.isDirectory() && it.isSourceDir() }
  check(sourceDirs.isNotEmpty()) { "No source directory found in $moduleDir" }

  sarifReport.createParentDirectories()
  // a separate process, as the detekt CLI exits the JVM
  val exitCode = ProcessBuilder(
    (Path.of(System.getProperty("java.home")) / "bin" / "java").pathString,
    // the Kotlin compiler in detekt uses it, which Java 24 and later warn about
    "--sun-misc-unsafe-memory-access=allow",
    "-cp", detektClasspath.resolvedFiles.joinToString(File.pathSeparator),
    DETEKT_MAIN_CLASS,
    "--input", sourceDirs.joinToString(File.pathSeparator),
    "--config", configFile.pathString,
    "--build-upon-default-config",
    "--base-path", projectDir,
    "--report", "sarif:$sarifReport",
  ).runPrintingOutput()

  check(exitCode != DETEKT_FINDINGS_EXIT_CODE) { "detekt found issues in $moduleDir, see above" }
  check(exitCode == 0) { "detekt failed with exit code $exitCode for $moduleDir" }
}

/** Matches `src`, `test` and the platform-specific variants such as `test@linux`. */
private fun Path.isSourceDir() = name.substringBefore('@') in setOf("src", "test")

private fun ProcessBuilder.runPrintingOutput(): Int {
  val process = redirectErrorStream(true).start()
  process.inputStream.bufferedReader().forEachLine(::println)
  return process.waitFor()
}
