package cb.psi.elements;

import cb.psi.CbFile;
import cb.psi.parse.NodeKind;
import com.intellij.lang.ASTNode;
import com.intellij.psi.FileViewProvider;
import com.intellij.psi.PsiElement;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

public class CbElementFactory {

  public static @NotNull CbFile createFile(@NotNull FileViewProvider viewProvider) {
    return new CbFile(viewProvider);
  }

  public static PsiElement createElement(@NotNull ASTNode node) {
    IElementType type = node.getElementType();
    if (type == NodeKind.PackageDecl) return new CbPackageDecl(node);
    if (type == NodeKind.LibraryDecl) return new CbLibraryDecl(node);
    if (type == NodeKind.ImportDecl) return new CbImportDecl(node);
    return new CbPsiElement(node);
  }
}
