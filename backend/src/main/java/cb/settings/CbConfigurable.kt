package cb.settings

import cb.lsp.CbLspIntegrationProvider
import com.intellij.execution.configurations.PathEnvironmentVariableUtil
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.options.BoundSearchableConfigurable
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.util.text.StringUtil
import com.intellij.platform.lsp.api.LspClientManager
import com.intellij.platform.lsp.api.stopAndRestartClientsIfNeeded
import com.intellij.ui.DocumentAdapter
import com.intellij.ui.EditorNotifications
import com.intellij.ui.components.JBTextField
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.bindSelected
import com.intellij.ui.dsl.builder.bindText
import com.intellij.ui.dsl.builder.panel
import javax.swing.JEditorPane
import javax.swing.event.DocumentEvent

/** Settings | Languages & Frameworks | Carbon. */
class CbConfigurable : BoundSearchableConfigurable("Carbon", "carbon.settings") {
  private val settings = CbSettings.getInstance()
  /** The path field's comment: the version of `carbon`. */
  private lateinit var versionComment: JEditorPane

  /** Counts [updateVersion] calls, so that only the latest one sets the comment. */
  private var versionRequest = 0

  override fun createPanel() = panel {
    row("Path to carbon:") {
      val onPath = PathEnvironmentVariableUtil.findFirst("carbon")?.toString()
      textFieldWithBrowseButton(FileChooserDescriptorFactory.singleFile().withTitle("Select the carbon Executable"))
        .bindText(settings::carbonPath)
        .align(AlignX.FILL)
        .applyToComponent {
          (textField as? JBTextField)?.emptyText?.text = onPath ?: "carbon on PATH (not found)"
          textField.document.addDocumentListener(object : DocumentAdapter() {
            override fun textChanged(e: DocumentEvent) = updateVersion(text)
          })
        }
        // Not an error for an empty path: carbon may be put on PATH later.
        .validationOnInput { field ->
          CbSettings.carbonProblem(field.text)?.let { if (field.text.isBlank()) warning(it) else error(it) }
        }
        .validationOnApply { field ->
          CbSettings.carbonProblem(field.text)?.let { if (field.text.isBlank()) warning(it) else error(it) }
        }
        .comment("")
        .also { versionComment = it.comment!! }
    }
    row {
      checkBox("Warn in Carbon files when carbon is not found")
        .bindSelected(settings::warnIfCarbonNotFound)
    }
    updateVersion(settings.carbonPath)
  }

  /** Shows the version of the `carbon` at [path] (a value of the path field), found in the background. */
  private fun updateVersion(path: String) {
    if (!::versionComment.isInitialized) return // the path field is filled before its comment is created
    val request = ++versionRequest
    versionComment.text = ""
    ApplicationManager.getApplication().executeOnPooledThread {
      val carbon = CbSettings.findCarbon(path)
      val version = when {
        carbon == null -> null
        else -> CbSettings.carbonVersion(carbon)?.let(StringUtil::escapeXmlEntities) ?: "unknown (<code>${StringUtil.escapeXmlEntities("$carbon")} version</code> failed)"
      }
      ApplicationManager.getApplication().invokeLater({
        if (request == versionRequest) {
          versionComment.text = version.orEmpty()
        }
      }, ModalityState.any())
    }
  }

  override fun apply() {
    val changed = isModified
    super.apply()
    if (changed) {
      for (project in ProjectManager.getInstance().openProjects) {
        LspClientManager.getInstance(project).stopAndRestartClientsIfNeeded<CbLspIntegrationProvider>()
        EditorNotifications.getInstance(project).updateAllNotifications()
      }
    }
  }
}
