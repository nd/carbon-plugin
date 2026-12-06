package cb.psi.elements

import cb.psi.parse.NodeKind
import com.intellij.lang.ASTNode
import com.intellij.psi.tree.TokenSet

/** Common base for `package`, `library` and `import` declarations. */
abstract class CbPackagingDecl(node: ASTNode) : CbPsiElement(node) {

  /** The package name node: IdentifierPackageName, CorePackageName or CppPackageName. */
  fun getPackageName(): ASTNode? = node.findChildByType(PACKAGE_NAMES)

  /** The library specifier, `library "name"`, or for a `library` declaration just the name. */
  fun getLibrary(): ASTNode? = node.findChildByType(LIBRARIES)

  companion object {
    private val PACKAGE_NAMES = TokenSet.create(NodeKind.IdentifierPackageName, NodeKind.CorePackageName, NodeKind.CppPackageName)
    private val LIBRARIES = TokenSet.create(NodeKind.LibrarySpecifier, NodeKind.LibraryName, NodeKind.DefaultLibrary)
  }
}

/** `[impl] package Name [library "lib"];` */
class CbPackageDecl(node: ASTNode) : CbPackagingDecl(node) {
  fun isImpl(): Boolean = node.findChildByType(NodeKind.ImplModifier) != null
}

/** `[impl] library "lib";` */
class CbLibraryDecl(node: ASTNode) : CbPackagingDecl(node) {
  fun isImpl(): Boolean = node.findChildByType(NodeKind.ImplModifier) != null
}

/** `[export] import Name [library "lib"];` or `import library "lib";` */
class CbImportDecl(node: ASTNode) : CbPackagingDecl(node) {
  fun getExport(): ASTNode? = node.findChildByType(NodeKind.ExportModifier)
}
