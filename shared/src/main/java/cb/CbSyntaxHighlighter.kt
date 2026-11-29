package cb

import cb.psi.CbLexer
import cb.psi.CbToken
import com.intellij.lexer.Lexer
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors
import com.intellij.openapi.editor.HighlighterColors
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType


class CbSyntaxHighlighter : SyntaxHighlighterBase() {

  override fun getHighlightingLexer(): Lexer {
    return CbLexer()
  }

  override fun getTokenHighlights(tokenType: IElementType): Array<out TextAttributesKey> {
    return CbSyntaxAttributes.ATTRIBUTES[tokenType] ?: TextAttributesKey.EMPTY_ARRAY
  }
}


class CbSyntaxAttributes {
  companion object {

    val ATTRIBUTES = HashMap<IElementType, Array<TextAttributesKey>>().apply {
      put(CbToken.OpenParen, arrayOf(DefaultLanguageHighlighterColors.PARENTHESES))
      put(CbToken.CloseParen, arrayOf(DefaultLanguageHighlighterColors.PARENTHESES))
      put(CbToken.OpenCurlyBrace, arrayOf(DefaultLanguageHighlighterColors.BRACES))
      put(CbToken.CloseCurlyBrace, arrayOf(DefaultLanguageHighlighterColors.BRACES))
      put(CbToken.OpenSquareBracket, arrayOf(DefaultLanguageHighlighterColors.BRACKETS))
      put(CbToken.CloseSquareBracket, arrayOf(DefaultLanguageHighlighterColors.BRACKETS))
      put(CbToken.Comma, arrayOf(DefaultLanguageHighlighterColors.COMMA))
      put(CbToken.Semi, arrayOf(DefaultLanguageHighlighterColors.SEMICOLON))
      put(CbToken.Period, arrayOf(DefaultLanguageHighlighterColors.DOT))
      put(CbToken.Comment, arrayOf(DefaultLanguageHighlighterColors.LINE_COMMENT))
      put(CbToken.Identifier, arrayOf(DefaultLanguageHighlighterColors.IDENTIFIER))
      put(CbToken.Number, arrayOf(DefaultLanguageHighlighterColors.NUMBER))
      put(CbToken.StringLiteral, arrayOf(DefaultLanguageHighlighterColors.STRING))
      put(CbToken.RawStringLiteral, arrayOf(DefaultLanguageHighlighterColors.STRING))
      put(CbToken.BlockStringLiteral, arrayOf(DefaultLanguageHighlighterColors.STRING))
      put(CbToken.RawBlockStringLiteral, arrayOf(DefaultLanguageHighlighterColors.STRING))
      put(CbToken.CharLiteral, arrayOf(DefaultLanguageHighlighterColors.STRING))
      put(CbToken.RawCharLiteral, arrayOf(DefaultLanguageHighlighterColors.STRING))
      put(CbToken.DollarIntLiteral, arrayOf(DefaultLanguageHighlighterColors.PARAMETER))

      CbToken.OPERATORS.forEach {
        put(it, arrayOf(DefaultLanguageHighlighterColors.OPERATION_SIGN))
      }

      CbToken.KEYWORDS.forEach {
        put(it, arrayOf(DefaultLanguageHighlighterColors.KEYWORD))
      }

      put(TokenType.BAD_CHARACTER, arrayOf(HighlighterColors.BAD_CHARACTER))
    }
  }
}
