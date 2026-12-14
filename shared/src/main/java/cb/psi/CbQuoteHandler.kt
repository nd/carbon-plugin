package cb.psi

import com.intellij.codeInsight.editorActions.MultiCharQuoteHandler
import com.intellij.codeInsight.editorActions.SimpleTokenSetQuoteHandler
import com.intellij.openapi.editor.highlighter.HighlighterIterator
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.TokenSet
import com.intellij.util.text.CharArrayUtil

/**
 * Pairs the quotes of string and character literals. The closing quote repeats the opening one with as many `#` as
 * the literal starts with: `#"` gets `"#`, `'''` gets `'''`.
 */
class CbQuoteHandler : SimpleTokenSetQuoteHandler(TokenSet.orSet(CbToken.STRINGS, CbToken.CHARS)), MultiCharQuoteHandler {

  /** Called after a quote is typed: [offset] follows it. */
  override fun getClosingQuote(iterator: HighlighterIterator, offset: Int): CharSequence? {
    // At the end of a line the caret is already in the next token.
    val retreated = !iterator.atEnd() && iterator.start >= offset && iterator.start > 0
    if (retreated) iterator.retreat()
    try {
      if (iterator.atEnd() || !myLiteralTokenSet.contains(iterator.tokenType)) return null
      val chars = iterator.document.charsSequence
      val start = iterator.start
      val hashes = hashCount(chars, start)
      val quote = quote(iterator.tokenType)
      // Only right after the opening quote, not after a quote typed inside the literal.
      if (offset != start + hashes + quote.length || !CharArrayUtil.regionMatches(chars, start + hashes, quote)) return null
      // Typing `#'''` first pairs `#'` as a raw char: its closing `#` is already after the caret.
      return quote + "#".repeat(maxOf(0, hashes - hashCount(chars, offset)))
    }
    finally {
      if (retreated) iterator.advance()
    }
  }

  /** A literal is closed when it ends with its opening quote followed by as many `#` as it starts with. */
  override fun isNonClosedLiteral(iterator: HighlighterIterator, chars: CharSequence): Boolean {
    val start = iterator.start
    val end = iterator.end
    val closing = quote(iterator.tokenType) + "#".repeat(hashCount(chars, start))
    return end - start < 2 * closing.length || !CharArrayUtil.regionMatches(chars, end - closing.length, closing)
  }

  private fun quote(tokenType: IElementType): String = when {
    BLOCK_STRINGS.contains(tokenType) -> "'''"
    CbToken.CHARS.contains(tokenType) -> "'"
    else -> "\""
  }

  private fun hashCount(chars: CharSequence, start: Int): Int {
    var i = start
    while (i < chars.length && chars[i] == '#') i++
    return i - start
  }

  private companion object {
    val BLOCK_STRINGS = TokenSet.create(CbToken.BlockStringLiteral, CbToken.RawBlockStringLiteral)
  }
}
