package cb.frontend.split

import cb.CbFileType
import cb.psi.CbFile
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Key
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiManager
import com.intellij.util.FileContentUtilCore

/**
 * Replaces the frontend's placeholder PSI of a Carbon file with a [CbFile].
 *
 * In split mode the frontend learns a file's type from the backend. A file opened before its type arrives (an
 * editor restored at startup) gets the frontend's placeholder PSI file, and keeps it when the type arrives, as the
 * frontend stores the type without a file type change event. Neither typing nor reopening the file replaces it,
 * and Enter then can't compute the indent on the frontend ([cb.fmt.CbLineIndentProvider]). Reparsing the file
 * makes the frontend create the PSI again, now for the Carbon file type.
 */
internal fun reparseIfPlaceholderPsi(project: Project, file: VirtualFile) {
  if (project.isDisposed || file.fileType != CbFileType.INSTANCE || file.getUserData(REPARSE_SCHEDULED) == true) {
    return
  }
  val psi = ReadAction.compute<Any?, RuntimeException> {
    if (file.isValid) PsiManager.getInstance(project).findFile(file) else null
  }
  if (psi == null || psi is CbFile) {
    return
  }
  file.putUserData(REPARSE_SCHEDULED, true)
  // Reparsing needs a write action, which an action's update or execution can't start.
  ApplicationManager.getApplication().invokeLater({
    file.putUserData(REPARSE_SCHEDULED, null)
    FileContentUtilCore.reparseFiles(listOf(file))
  }, project.disposed)
}

private val REPARSE_SCHEDULED = Key.create<Boolean>("cb.reparseScheduled")

/** Checks Carbon files as they are opened; the file type may not be known yet, so Enter checks again. */
internal class CbPlaceholderPsiFileListener(private val project: Project) : FileEditorManagerListener {
  override fun fileOpened(source: FileEditorManager, file: VirtualFile) {
    reparseIfPlaceholderPsi(project, file)
  }
}
