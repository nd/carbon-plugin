package cb.fmt

import cb.psi.CbToken
import cb.psi.parse.NodeKind
import com.intellij.formatting.*
import com.intellij.lang.ASTNode
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType
import com.intellij.psi.util.elementType
import org.jetbrains.annotations.Unmodifiable


class CbFmtBlock(
  private val myElement: PsiElement,
  private val mySpacing: CbSpacing,
  private val myIndent: Indent,
) : ASTBlock {

  override fun getNode(): ASTNode? {
    return myElement.node
  }

  override fun getTextRange(): TextRange {
    return myElement.textRange
  }

  override fun getSubBlocks(): @Unmodifiable List<Block> {
    val node: ASTNode = myElement.node
    val result = ArrayList<Block>()
    var child = node.firstChildNode
    while (child != null) {
      // Skip empty nodes (error elements, `InvalidParse`): the formatter can't place zero-width blocks.
      if (child.elementType !== TokenType.WHITE_SPACE && child.textLength > 0) {
        result.add(createBlock(child.psi, mySpacing))
      }
      child = child.treeNext
    }
    return result
  }

  override fun getWrap(): Wrap? {
    return null
  }

  override fun getIndent(): Indent {
    return myIndent
  }

  override fun getAlignment(): Alignment? {
    return null
  }

  override fun getSpacing(
    child1: Block?,
    child2: Block
  ): Spacing? {
    return mySpacing.getSpacing(this, child1, child2)
  }

  /** The indent of a new line typed between children (Enter): the indent [getIndent] gives the children. */
  override fun getChildAttributes(newChildIndex: Int): ChildAttributes {
    val type = myElement.node.elementType
    val indent = when {
      // After the `{` of an unclosed body at the end of the file (`fn F() {`): the formatter asks the start node,
      // as the body node has no other block.
      afterOpenCurlyBrace(newChildIndex) -> Indent.getNormalIndent()
      type in blockIndents -> Indent.getNormalIndent()
      type in bracketIndents -> Indent.getNormalIndent()
      type in continuationIndents -> Indent.getContinuationIndent()
      else -> Indent.getNoneIndent()
    }
    return ChildAttributes(indent, null)
  }

  private fun afterOpenCurlyBrace(newChildIndex: Int): Boolean {
    val previous = subBlocks.getOrNull(newChildIndex - 1) as? ASTBlock
    return previous?.node?.elementType == CbToken.OpenCurlyBrace
  }

  /**
   * Whether the node is unfinished: it ends with an empty error node where the parser expected a token, such as
   * the `}` of `fn F() {` at the end of the file. Enter after it then asks this block for the new line's indent
   * (see [getChildAttributes]) instead of its parent's.
   */
  override fun isIncomplete(): Boolean {
    return endsWithError(myElement.node)
  }

  override fun isLeaf(): Boolean {
    return false
  }
}

/** Whether the last token of [node] is missing: its last descendant, skipping whitespace, is an empty node. */
private fun endsWithError(node: ASTNode): Boolean {
  var last = node.lastChildNode
  while (last != null && last.elementType == TokenType.WHITE_SPACE) {
    last = last.treePrev
  }
  return when {
    last == null -> false
    last.textLength == 0 -> true
    else -> endsWithError(last)
  }
}

fun createBlock(element: PsiElement, spacing: CbSpacing): CbFmtBlock {
  return CbFmtBlock(element, spacing, getIndent(element))
}

/**
 * Nodes with a `{ ... }` body, mapped to their start node. The start node ends with the `{`; the body and the `}`
 * follow it as children of the same node, and the body is indented.
 */
val blockIndents = mapOf(
  // Declarations.
  NodeKind.FunctionDefinition to NodeKind.FunctionDefinitionStart,
  NodeKind.ClassDefinition to NodeKind.ClassDefinitionStart,
  NodeKind.InterfaceDefinition to NodeKind.InterfaceDefinitionStart,
  NodeKind.NamedConstraintDefinition to NodeKind.NamedConstraintDefinitionStart,
  NodeKind.ImplDefinition to NodeKind.ImplDefinitionStart,
  NodeKind.ChoiceDefinition to NodeKind.ChoiceDefinitionStart,
  NodeKind.MatchFirst to NodeKind.MatchFirstDefinitionStart,
  // Statements: `if`, `while` and `for` bodies are CodeBlocks.
  NodeKind.CodeBlock to NodeKind.CodeBlockStart,
  NodeKind.MatchStatement to NodeKind.MatchStatementStart,
  NodeKind.MatchHandler to NodeKind.MatchHandlerStart,
  // Expressions and patterns.
  NodeKind.Lambda to NodeKind.LambdaDefinitionStart,
  NodeKind.StructLiteral to NodeKind.StructLiteralStart,
  NodeKind.StructTypeLiteral to NodeKind.StructTypeLiteralStart,
  NodeKind.StructPattern to NodeKind.StructPatternStart,
)

/**
 * Nodes in `(...)` or `[...]`, mapped to their start node, which ends with the opening bracket. The contents are
 * indented; the start node and the closing bracket aren't.
 */
val bracketIndents = mapOf(
  NodeKind.ExplicitParamList to NodeKind.ExplicitParamListStart,
  NodeKind.ImplicitParamList to NodeKind.ImplicitParamListStart,
  NodeKind.CallExpr to NodeKind.CallExprStart,
  NodeKind.TupleLiteral to NodeKind.TupleLiteralStart,
  NodeKind.ParenExpr to NodeKind.ParenExprStart,
  NodeKind.IndexExpr to NodeKind.IndexExprStart,
)

/**
 * Nodes whose children after the first get a continuation indent when they start a line.
 */
val continuationIndents: Set<IElementType> = setOf(
  NodeKind.FunctionDecl,
  NodeKind.FunctionDefinitionStart,
  NodeKind.FunctionTerseDefinitionStart,
  NodeKind.FunctionTerseDefinition,
  NodeKind.BuiltinFunctionDefinition,
  NodeKind.BuiltinFunctionDefinitionStart,
  NodeKind.ClassDecl,
  NodeKind.ClassDefinitionStart,
  NodeKind.InterfaceDecl,
  NodeKind.InterfaceDefinitionStart,
  NodeKind.NamedConstraintDecl,
  NodeKind.NamedConstraintDefinitionStart,
  NodeKind.ChoiceDefinitionStart,
  NodeKind.Alias,
  NodeKind.AssociatedConstantDecl,
  NodeKind.VariableDecl,
  NodeKind.LetDecl,
  NodeKind.RequireDecl,
  NodeKind.AdaptDecl,
  NodeKind.BaseDecl,
  NodeKind.ExportDecl,
  NodeKind.ImportDecl,
  NodeKind.LibraryDecl,
  NodeKind.PackageDecl,
  NodeKind.ReturnStatement,
  NodeKind.LambdaDefinitionStart,
  NodeKind.LambdaTerseDefinitionStart,
  NodeKind.LambdaTerseDefinition,
  NodeKind.MemberAccessExpr,
  NodeKind.PointerMemberAccessExpr,
  NodeKind.ShortCircuitOperatorAnd,
  NodeKind.ShortCircuitOperandAnd,
  NodeKind.ShortCircuitOperatorOr,
  NodeKind.ShortCircuitOperandOr,
  *NodeKind.INFIX_OPERATOR_KINDS.types,
)

/** indent of the [element] relative to its parent */
fun getIndent(element: PsiElement): Indent {
  val parent = element.parent
  val parentElementType = parent?.elementType
  val elementType = element.node.elementType

  if (parentElementType == null || parentElementType == NodeKind.FileNodeType) {
    return Indent.getNoneIndent()
  }

  val startBlock = blockIndents[parentElementType]
  if (startBlock != null) {
    if (elementType == startBlock || elementType == CbToken.CloseCurlyBrace) {
      return Indent.getNoneIndent()
    }
    return Indent.getNormalIndent()
  }

  val bracketStart = bracketIndents[parentElementType]
  if (bracketStart != null) {
    if (elementType == bracketStart || elementType == CbToken.CloseParen || elementType == CbToken.CloseSquareBracket) {
      return Indent.getNoneIndent()
    }
    return Indent.getNormalIndent()
  }

  if (parentElementType == NodeKind.ImplDefinitionStart || parentElementType == NodeKind.ImplDecl) {
    if (elementType == NodeKind.WhereExpr) {
      return Indent.getIndent(Indent.Type.CONTINUATION, false, true)
    }
    return Indent.getContinuationWithoutFirstIndent()
  }

  if (parentElementType == NodeKind.WhereExpr) {
    if (elementType == CbToken.Where) {
      return Indent.getNoneIndent()
    }
    return Indent.getContinuationWithoutFirstIndent()
  }

  if (continuationIndents.contains(parentElementType)) {
    return Indent.getContinuationWithoutFirstIndent()
  }

  return Indent.getNoneIndent()
}

