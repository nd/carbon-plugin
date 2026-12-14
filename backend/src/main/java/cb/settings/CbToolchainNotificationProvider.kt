package cb.settings

import cb.CbFileType
import com.intellij.openapi.fileEditor.FileEditor
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.EditorNotificationPanel
import com.intellij.ui.EditorNotificationProvider
import com.intellij.ui.EditorNotifications
import java.util.function.Function
import javax.swing.JComponent

class CbToolchainNotificationProvider : EditorNotificationProvider, DumbAware {
  /** Set by the banner's close button. */
  @Volatile
  private var hiddenUntilRestart = false

  override fun collectNotificationData(project: Project, file: VirtualFile): Function<in FileEditor, out JComponent?>? {
    if (file.fileType != CbFileType.INSTANCE || hiddenUntilRestart) return null
    val settings = CbSettings.getInstance()
    if (!settings.warnIfCarbonNotFound) return null
    val problem = settings.carbonProblem() ?: return null
    return Function { editor ->
      EditorNotificationPanel(editor, EditorNotificationPanel.Status.Warning).apply {
        text = "$problem. The Carbon language server is not running."
        createActionLabel("Configure…") {
          ShowSettingsUtil.getInstance().showSettingsDialog(project, CbConfigurable::class.java)
        }
        createActionLabel("Don't Show Again") {
          settings.warnIfCarbonNotFound = false
          updateAllBanners()
        }
        setCloseAction {
          hiddenUntilRestart = true
          updateAllBanners()
        }
      }
    }
  }

  private fun updateAllBanners() {
    for (project in ProjectManager.getInstance().openProjects) {
      EditorNotifications.getInstance(project).updateNotifications(this)
    }
  }
}
