package cb.frontend.split

import cb.CbFileType
import com.intellij.openapi.actionSystem.DataContext
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.editor.Caret
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileTypes.FileType
import com.jetbrains.rd.ide.model.ActionCallStrategyKind
import com.jetbrains.rdclient.editorActions.cwm.ActionCallStrategyInfoSet
import com.jetbrains.rdclient.editorActions.cwm.BaseFrontendEditorActionHandlerStrategyCustomizer

/**
 * Runs Enter in Carbon files on the frontend first in split mode. By default the backend handles it, and the new
 * line's indent ([cb.fmt.CbLineIndentProvider], or the formatter) arrives from the backend after the line break.
 *
 * Before Enter it also replaces a placeholder PSI file ([reparseIfPlaceholderPsi]), so that the next Enter can
 * compute the indent on the frontend.
 */
internal class CbFrontendEditorActionCustomizer : BaseFrontendEditorActionHandlerStrategyCustomizer() {
  override fun getCallStrategyInfo(
    actionId: String,
    editor: Editor,
    caret: Caret?,
    dataContext: DataContext,
    fileType: FileType?,
  ): ActionCallStrategyInfoSet {
    if (actionId == IdeActions.ACTION_EDITOR_ENTER) {
      val project = editor.project
      val file = editor.virtualFile
      if (project != null && file != null) {
        reparseIfPlaceholderPsi(project, file)
      }
    }
    return ActionCallStrategyInfoSet(
      CbFileType.INSTANCE,
      ActionCallStrategyKind.FrontendFirst,
      IdeActions.ACTION_EDITOR_ENTER,
    )
  }
}
