package cb.lsp

import cb.CbFileType
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.LspIntegrationProvider

class CbLspIntegrationProvider : LspIntegrationProvider {
  override fun fileOpened(
    project: Project,
    file: VirtualFile,
    clientStarter: LspIntegrationProvider.LspClientStarter,
  ) {
    if (file.fileType == CbFileType.INSTANCE) {
      clientStarter.ensureClientStarted(CbLspClientDescriptor(project))
    }
  }
}
