package cb.psi;

import com.intellij.lang.ASTNode;
import com.intellij.lang.PsiBuilder;
import com.intellij.lang.PsiParser;
import com.intellij.lang.WhitespaceSkippedCallback;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class CbParser implements PsiParser, WhitespaceSkippedCallback {

  private static final TokenSet PACKAGE_NAMES = TokenSet.orSet(CbToken.IDENTIFIERS, TokenSet.create(CbToken.Core));

  private int myLine = 0;

  @Override
  public @NotNull ASTNode parse(@NotNull IElementType root, @NotNull PsiBuilder b) {
    b.setWhitespaceSkippedCallback(this);

    PsiBuilder.Marker m = b.mark();
    IElementType token;
    while ((token = b.getTokenType()) != null) {
      if (token instanceof CbToken cbToken) {
        switch (cbToken.getId()) {
          case CbTokenId.LIBRARY, CbTokenId.PACKAGE -> parsePackage(b);
          case CbTokenId.IMPL -> parseImpl(b);
          case CbTokenId.IMPORT -> parseImport(b, false);
          case CbTokenId.EXPORT -> parseExport(b);
          default -> b.advanceLexer();
        }
      }
    }
    m.done(root);
    return b.getTreeBuilt();
  }


  private void parsePackage(@NotNull PsiBuilder b) {
    int line = myLine;
    PsiBuilder.Marker m = b.mark();
    if (b.getTokenType() == CbToken.Impl) {
      b.advanceLexer();
    }

    boolean valid = true;
    if (b.getTokenType() == CbToken.Package) {
      b.advanceLexer();
      if (!consume(b, PACKAGE_NAMES, "Package name expected")) {
        recoverUntilSemiOrNewline(b, line);
        valid = false;
      }
    }

    if (valid) {
      if (consume(b, CbToken.Library)) {
        if (!consume(b, CbToken.STRINGS, "Library name expected")) {
          recoverUntilSemiOrNewline(b, line);
        }
        else {
          consume(b, CbToken.Semi, "Missing semicolon");
        }
      } else {
        consume(b, CbToken.Semi, "Missing semicolon");
      }
    }
    m.done(CbAstNodeType.PACKAGE_DECLARATION);
  }


  private void parseImpl(@NotNull PsiBuilder b) {
    IElementType next = b.lookAhead(1);
    int id = next instanceof CbToken cbToken ? cbToken.getId() : 0;
    switch (id) {
      case CbTokenId.LIBRARY, CbTokenId.PACKAGE -> parsePackage(b);
      default -> b.advanceLexer();
    }
  }


  private void parseImport(@NotNull PsiBuilder b, boolean isExport) {
    int line = myLine;
    PsiBuilder.Marker m = b.mark();
    if (isExport) {
      b.advanceLexer(); // export
    }
    b.advanceLexer(); // import
    boolean hasPackage = false;
    boolean recover = false;
    IElementType afterImport = b.getTokenType();
    if (PACKAGE_NAMES.contains(afterImport)) {
      b.advanceLexer();
      hasPackage = true;
    }

    if (b.getTokenType() == CbToken.Library) {
      b.advanceLexer();
      if (CbToken.STRINGS.contains(b.getTokenType())) {
        b.advanceLexer();
      } else if (b.getTokenType() == CbToken.Default) {
        b.advanceLexer();
      } else {
        b.error("Library name expected");
        recover = true;
      }
    } else if (!hasPackage) {
      b.error("Package or library expected");
      recover = true;
    }

    if (recover) {
      recoverUntilSemiOrNewline(b, line);
    } else {
      consume(b, CbToken.Semi, "Missing semicolon");
    }

    m.done(CbAstNodeType.IMPORT);
  }


  private void parseExport(@NotNull PsiBuilder b) {
    assert(b.getTokenType() == CbToken.Export);
    IElementType next = b.lookAhead(1);
    if (next == CbToken.Import) {
      parseImport(b, true);
    } else {
      b.advanceLexer();
    }
  }


  private static boolean consume(@NotNull PsiBuilder b, @NotNull IElementType token) {
    return consume(b, token, null);
  }


  private static boolean consume(@NotNull PsiBuilder b, @NotNull IElementType token, @Nullable String error) {
    if (b.getTokenType() == token) {
      b.advanceLexer();
      return true;
    }
    if (error != null) {
      b.error(error);
    }
    return false;
  }


  private static boolean consume(@NotNull PsiBuilder b, @NotNull TokenSet tokens, @Nullable String error) {
    if (tokens.contains(b.getTokenType())) {
      b.advanceLexer();
      return true;
    }
    if (error != null) {
      b.error(error);
    }
    return false;
  }


  private void recoverUntilSemiOrNewline(@NotNull PsiBuilder b, int startLine) {
    IElementType t;
    while ((t = b.getTokenType()) != null) {
      if (t == CbToken.Semi) {
        b.advanceLexer();
        break;
      }
      if (myLine > startLine) {
        break;
      }
      b.advanceLexer();
    }
  }

  @Override
  public void onSkip(IElementType type, int start, int end) {
    if (type == CbToken.Newline) {
      myLine++;
    }
  }
}
