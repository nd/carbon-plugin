package cb.psi.elements

import cb.psi.CbToken
import com.intellij.lang.ASTNode
import com.intellij.psi.impl.source.tree.TreeUtil

class CbImport(node: ASTNode) : CbPsiElement(node) {

  fun getExport(): ASTNode? {
    return node.firstChildNode?.takeIf { it.elementType == CbToken.Export }
  }

  fun getPackageIdentifier(): ASTNode? {
    val importToken = node.findChildByType(CbToken.Import)
    val afterImport = TreeUtil.skipWhitespaceAndComments(importToken?.treeNext, true)
    if (afterImport != null && (afterImport.elementType in CbToken.IDENTIFIERS || afterImport.elementType == CbToken.Core)) {
      return afterImport
    }
    return null
  }

}