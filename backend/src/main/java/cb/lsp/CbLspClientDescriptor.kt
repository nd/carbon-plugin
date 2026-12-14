package cb.lsp

import cb.CbFileType
import cb.settings.CbSettings
import com.intellij.execution.ExecutionException
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.ProjectWideLspClientDescriptor

class CbLspClientDescriptor(project: Project) : ProjectWideLspClientDescriptor(project, "Carbon") {
  override fun isSupportedFile(file: VirtualFile): Boolean = file.fileType == CbFileType.INSTANCE

  override fun createCommandLine(): GeneralCommandLine {
    val settings = CbSettings.getInstance()
    val carbon = settings.findCarbon() ?: throw ExecutionException(settings.carbonProblem())
    return GeneralCommandLine(carbon.toString(), "language-server")
  }
}
