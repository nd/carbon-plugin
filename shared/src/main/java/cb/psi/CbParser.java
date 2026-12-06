package cb.psi;

import cb.psi.parse.Parse;
import com.intellij.lang.ASTNode;
import com.intellij.lang.PsiBuilder;
import com.intellij.lang.PsiParser;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

/**
 * Entry point used by the platform. The parser itself is a port of Carbon's parser, see
 * {@link cb.psi.parse.Parse}.
 */
public class CbParser implements PsiParser {

  @Override
  public @NotNull ASTNode parse(@NotNull IElementType root, @NotNull PsiBuilder b) {
    PsiBuilder.Marker m = b.mark();
    Parse.parse(b);
    m.done(root);
    return b.getTreeBuilt();
  }
}
