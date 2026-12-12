package cb

import cb.psi.CbToken
import com.intellij.lang.BracePair
import com.intellij.lang.PairedBraceMatcher
import com.intellij.psi.PsiFile
import com.intellij.psi.tree.IElementType

private val PAIRS = arrayOf(
  BracePair(CbToken.OpenCurlyBrace, CbToken.CloseCurlyBrace, true),
  BracePair(CbToken.OpenParen, CbToken.CloseParen, false),
  BracePair(CbToken.OpenSquareBracket, CbToken.CloseSquareBracket, false),
)

class CbBraceMatcher : PairedBraceMatcher {

  override fun getPairs(): Array<out BracePair> {
    return PAIRS
  }

  override fun isPairedBracesAllowedBeforeType(
    lbraceType: IElementType,
    contextType: IElementType?
  ): Boolean {
    return true
  }

  override fun getCodeConstructStart(file: PsiFile?, openingBraceOffset: Int): Int {
    return openingBraceOffset
  }
}
