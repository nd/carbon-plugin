package cb.settings

import com.intellij.execution.ExecutionException
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.configurations.PathEnvironmentVariableUtil
import com.intellij.execution.util.ExecUtil
import com.intellij.openapi.components.BaseState
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.SimplePersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import java.nio.file.Files
import java.nio.file.InvalidPathException
import java.nio.file.Path

/** Carbon settings. Backend only: the backend runs the toolchain, so the path is a backend path. */
@Service(Service.Level.APP)
@State(name = "CarbonSettings", storages = [Storage("carbon.xml")])
class CbSettings : SimplePersistentStateComponent<CbSettings.State>(State()) {
  class State : BaseState() {
    var carbonPath by string()
    var warnIfCarbonNotFound by property(true)
  }

  /** The path to the toolchain's `carbon` executable; empty to look it up on `PATH`. */
  var carbonPath: String
    get() = state.carbonPath.orEmpty()
    set(value) {
      state.carbonPath = value.trim().ifEmpty { null }
    }

  /** Whether Carbon files show a banner when the `carbon` executable isn't found. */
  var warnIfCarbonNotFound: Boolean
    get() = state.warnIfCarbonNotFound
    set(value) {
      state.warnIfCarbonNotFound = value
    }

  /** The `carbon` executable to run, or `null` if it isn't found (see [carbonProblem]). */
  fun findCarbon(): Path? = findCarbon(carbonPath)

  /** Why the `carbon` executable isn't found, or `null` if it is. */
  fun carbonProblem(): String? = carbonProblem(carbonPath)

  companion object {
    fun getInstance(): CbSettings = service()

    /** The `carbon` executable for the [path] setting: the path itself, or `carbon` from `PATH` if it's empty. */
    fun findCarbon(path: String): Path? {
      if (path.isBlank()) return PathEnvironmentVariableUtil.findFirst("carbon")
      val file = try {
        Path.of(path.trim())
      }
      catch (_: InvalidPathException) {
        return null
      }
      return file.takeIf { Files.isRegularFile(it) && Files.isExecutable(it) }
    }

    /**
     * The toolchain version that `carbon version` prints, or `null` if it fails. Runs a process: call it off the EDT.
     */
    fun carbonVersion(carbon: Path): String? {
      val output = try {
        ExecUtil.execAndGetOutput(GeneralCommandLine(carbon.toString(), "version"), 5000)
      }
      catch (_: ExecutionException) {
        return null
      }
      if (output.isTimeout || output.exitCode != 0) return null
      return output.stdout.trim().removePrefix("Carbon Language toolchain version:").trim().ifEmpty { null }
    }

    /** Why [findCarbon] finds nothing for the [path] setting, or `null` if it finds the executable. */
    fun carbonProblem(path: String): String? {
      if (findCarbon(path) != null) return null
      if (path.isBlank()) return "carbon is not found on PATH"
      val file = try {
        Path.of(path.trim())
      }
      catch (_: InvalidPathException) {
        return "Invalid path to carbon: $path"
      }
      return when {
        !Files.exists(file) -> "carbon is not found: $path does not exist"
        !Files.isRegularFile(file) -> "carbon is not found: $path is not a file"
        else -> "carbon is not executable: $path"
      }
    }
  }
}
