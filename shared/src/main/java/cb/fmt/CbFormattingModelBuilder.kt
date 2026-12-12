package cb.fmt

import cb.CbLanguage
import cb.psi.CbToken
import cb.psi.parse.NodeKind
import com.intellij.psi.tree.TokenSet
import com.intellij.formatting.*
import com.intellij.psi.codeStyle.CodeStyleSettings

class CbFormattingModelBuilder : FormattingModelBuilder {
  override fun createModel(formattingContext: FormattingContext): FormattingModel {
    val settings = formattingContext.codeStyleSettings
    val spacing = CbSpacing(createSpacingBuilder(settings), settings.getCommonSettings(CbLanguage))
    val root = CbFmtBlock(formattingContext.psiElement.containingFile, spacing, Indent.getNoneIndent())
    return FormattingModelProvider.createFormattingModelForPsiFile(formattingContext.containingFile, root, settings)
  }

  private fun createSpacingBuilder(settings: CodeStyleSettings) =
    SpacingBuilder(settings, CbLanguage)
      .aroundInside(NodeKind.INFIX_OPERATOR_TOKENS, NodeKind.INFIX_OPERATOR_KINDS).spaces(1)
      .aroundInside(NodeKind.SHORT_CIRCUIT_OPERATOR_TOKENS, NodeKind.SHORT_CIRCUIT_OPERATOR_KINDS).spaces(1)
      .afterInside(PREFIX_KEYWORD_OPERATORS, NodeKind.PREFIX_OPERATOR_KINDS).spaces(1)
      .afterInside(NodeKind.PREFIX_OPERATOR_TOKENS, NodeKind.PREFIX_OPERATOR_KINDS).spaces(0)
      .beforeInside(CbToken.Star, NodeKind.POSTFIX_OPERATOR_KINDS).spaces(0)

      .before(COMMAS).spaces(0)
      .between(COMMAS, CLOSE_BRACKETS).spaces(0)
      .after(COMMAS).spaces(1)

      .before(CbToken.OpenSquareBracket).spaces(0)
      .after(CbToken.OpenSquareBracket).spaces(0)
      .before(CbToken.CloseSquareBracket).spaces(0)
      .after(CbToken.CloseSquareBracket).spaces(0)
      .after(NodeKind.IndexExprStart).spaces(0)

      .before(CbToken.Period).spaces(0)
      .after(CbToken.Period).spaces(0)

      .before(CbToken.OpenParen).spaces(0)
      .after(CbToken.OpenParen).spaces(0)
      .before(CbToken.CloseParen).spaces(0)
      .after(CbToken.CloseParen).spaces(0)
      .after(NodeKind.CallExprStart).spaces(0)

      .before(NodeKind.VariableInitializer).spaces(1)
      .after(NodeKind.VariableInitializer).spaces(1)

      .before(CbToken.Semi).spaces(0)
      .before(CbToken.OpenCurlyBrace).spaces(1)

      .before(NodeKind.BindingPatternTypeStart).spaces(0)
      .after(NodeKind.BindingPatternTypeStart).spaces(1)
}

/** Prefix operators which are words (`not`, `const`, `ref`, ...): unlike `-a`, they need a space. */
private val PREFIX_KEYWORD_OPERATORS = TokenSet.andSet(NodeKind.PREFIX_OPERATOR_TOKENS, TokenSet.create(*CbToken.KEYWORDS))

private val CLOSE_BRACKETS = TokenSet.create(CbToken.CloseParen, CbToken.CloseSquareBracket)

/** Carbon's tree wraps each `,` in a node of the list it separates, so spacing rules match these nodes. */
private val COMMAS = TokenSet.create(
  NodeKind.TupleLiteralComma,
  NodeKind.StructLiteralComma,
  NodeKind.StructTypeLiteralComma,
  NodeKind.PatternListComma,
  NodeKind.ChoiceAlternativeListComma,
  NodeKind.ArrayExprComma,
)