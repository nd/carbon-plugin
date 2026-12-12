package cb.fmt

import cb.CbLanguage
import cb.psi.CbToken
import com.intellij.lang.Language
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.impl.source.codeStyle.lineIndent.IndentCalculator
import com.intellij.psi.impl.source.codeStyle.lineIndent.JavaLikeLangLineIndentProvider
import com.intellij.psi.impl.source.codeStyle.lineIndent.JavaLikeLangLineIndentProvider.JavaLikeElement.*
import com.intellij.psi.impl.source.codeStyle.SemanticEditorPosition.SyntaxElement
import com.intellij.psi.tree.IElementType

/**
 * The indent of a new line on Enter, computed from the editor's tokens without reparsing. Without it, the line
 * gets no indent first, and the formatter's indent ([CbFmtBlock.getChildAttributes]) is added after the document
 * is committed.
 *
 * The base class is written for Java-like syntax, so it only answers next to braces and semicolons, where Carbon
 * and Java agree: after `{`, `}` or `;`, and before `}`. Elsewhere (after `(`, inside a wrapped expression) it
 * returns null, and the formatter computes the indent.
 */
class CbLineIndentProvider : JavaLikeLangLineIndentProvider() {

  override fun mapType(tokenType: IElementType): SyntaxElement? {
    return when (tokenType) {
      CbToken.Whitespace, CbToken.Newline -> Whitespace
      CbToken.Comment -> LineComment
      CbToken.Semi -> Semicolon
      CbToken.Comma -> Comma
      CbToken.OpenCurlyBrace -> BlockOpeningBrace
      CbToken.CloseCurlyBrace -> BlockClosingBrace
      CbToken.OpenParen -> LeftParenthesis
      CbToken.CloseParen -> RightParenthesis
      else -> null
    }
  }

  override fun getIndent(project: Project, editor: Editor, language: Language?, offset: Int): IndentCalculator? {
    val position = getPosition(editor, offset)
    if (!position.isAt(Whitespace)) {
      return null
    }
    val before = position.copy().apply { moveBefore(); moveBeforeOptionalMix(LineComment, Whitespace) }
    val after = position.copy().apply { moveAfterOptionalMix(Whitespace) }
    if (!before.isAtAnyOf(BlockOpeningBrace, BlockClosingBrace, Semicolon) && !after.isAt(BlockClosingBrace)) {
      return null
    }
    return super.getIndent(project, editor, language, offset)
  }

  override fun isSuitableForLanguage(language: Language): Boolean {
    return language.isKindOf(CbLanguage)
  }
}
