package cb.fmt

import cb.psi.CbToken
import cb.psi.parse.NodeKind
import com.intellij.formatting.ASTBlock
import com.intellij.formatting.Block
import com.intellij.formatting.Spacing
import com.intellij.formatting.SpacingBuilder
import com.intellij.lang.ASTNode
import com.intellij.psi.TokenType
import com.intellij.psi.codeStyle.CommonCodeStyleSettings
import com.intellij.psi.tree.TokenSet

/**
 * Spacing between blocks: the [builder]'s rules, then a space around keywords.
 *
 * Keywords are usually wrapped in a node (`fn` in `FunctionIntroducer`, `return` in `ReturnStatementStart`), and
 * the block next to them is a composite (`IfCondition`, `CodeBlock`), so [SpacingBuilder] rules on token types
 * rarely see them. The keyword rule therefore looks at the tokens on both sides of the gap: the last token of the
 * left block and the first token of the right one.
 */
class CbSpacing(private val builder: SpacingBuilder, private val settings: CommonCodeStyleSettings) {

  fun getSpacing(parent: Block, child1: Block?, child2: Block): Spacing? {
    return builder.getSpacing(parent, child1, child2) ?: keywordSpacing(child1, child2)
  }

  /** Like Carbon's formatter: a space around keywords, except next to brackets and punctuation. */
  private fun keywordSpacing(child1: Block?, child2: Block): Spacing? {
    val left = (child1 as? ASTBlock)?.node?.let(::lastToken)?.elementType ?: return null
    val rightToken = (child2 as? ASTBlock)?.node?.let(::firstToken) ?: return null
    val right = rightToken.elementType
    if (left !in KEYWORDS && right !in KEYWORDS) {
      return null
    }
    val spaces = when {
      left in PACKED_AFTER -> 0
      // A `.` starting a designator isn't a member access: `where .A = i32 and .B = bool`.
      right in PACKED_BEFORE && rightToken.treeParent?.elementType !in DESIGNATORS -> 0
      left in KEYWORDS_BEFORE_PAREN && right == CbToken.OpenParen -> 0
      else -> 1
    }
    return Spacing.createSpacing(spaces, spaces, 0, settings.KEEP_LINE_BREAKS, settings.KEEP_BLANK_LINES_IN_CODE)
  }
}

private val KEYWORDS = TokenSet.create(*CbToken.KEYWORDS)

/** No space after these: `(self`, `[self`, `.Self`. */
private val PACKED_AFTER = TokenSet.create(CbToken.OpenParen, CbToken.OpenSquareBracket, CbToken.Period)

/** No space before these: `self)`, `return;`, `self: Self`. Carbon's formatter packs the same tokens. */
private val PACKED_BEFORE = TokenSet.create(
  CbToken.CloseParen, CbToken.CloseSquareBracket, CbToken.Comma, CbToken.Semi, CbToken.Colon, CbToken.Period,
)

/** Nodes starting with a `.` which isn't a member access: `.A` in `where .A == .B`. */
private val DESIGNATORS = TokenSet.create(NodeKind.DesignatorExpr, NodeKind.RewriteDesignatorExpr)

/** Keywords followed by `(` without a space: `array(i32, 3)`, `typeof(x)`, as in Carbon's formatter. */
private val KEYWORDS_BEFORE_PAREN = TokenSet.create(CbToken.Array, CbToken.TypeOf)

/** The first token of [node], skipping empty nodes. */
private fun firstToken(node: ASTNode): ASTNode {
  var result = node
  while (true) {
    var child = result.firstChildNode
    while (child != null && (child.textLength == 0 || child.elementType == TokenType.WHITE_SPACE)) {
      child = child.treeNext
    }
    result = child ?: return result
  }
}

/** The last token of [node], skipping empty nodes. */
private fun lastToken(node: ASTNode): ASTNode {
  var result = node
  while (true) {
    var child = result.lastChildNode
    while (child != null && (child.textLength == 0 || child.elementType == TokenType.WHITE_SPACE)) {
      child = child.treePrev
    }
    result = child ?: return result
  }
}
