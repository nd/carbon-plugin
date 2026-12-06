package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Plugin-only handlers for syntax whose Carbon handlers aren't ported yet. They skip the syntax
 * without an error, so that valid code isn't reported while the port is incomplete. Each one is
 * removed when the corresponding Carbon handler is ported.
 */
final class Unported {

  private Unported() {
  }

  /** Skips a declaration, after its modifiers and introducer, to its likely end. */
  static void handleUnportedDecl(@NotNull Context context) {
    Context.State state = context.popState();
    context.skipPastLikelyEnd(state.token());
    context.addNode(state, NodeKind.UnportedDecl);
  }

  /**
   * Skips an expression. Stands for Carbon's HandleExpr and the expression states after it.
   * <p>
   * The expression ends before a {@code ;}, a {@code ,}, an unmatched closing bracket, a token which
   * can only start a declaration, or a line which doesn't continue the expression's first line (see
   * {@link Context#positionContinues}). Bracket groups are skipped as a whole.
   * <p>
   * If there is no expression at all, this reports "expected expression" and adds an InvalidParse
   * node, as Carbon's HandleExprInPostfix does for a token which can't start an expression.
   */
  static void handleUnportedExpr(@NotNull Context context) {
    Context.State state = context.popState();

    if (endsExpr(context.positionKind())) {
      // Carbon: the `default` case of HandleExprInPostfix. Carbon puts the error at the token instead
      // when the expression starts a statement; there are no statements yet.
      context.errorAfterPreviousToken("expected expression");
      // Add a node to keep the parse tree balanced.
      context.addInvalidParse();
      context.returnErrorOnState();
      return;
    }

    PsiBuilder.Marker expr = context.builder().mark();
    do {
      if (!context.skipMatchingGroup()) {
        context.consume();
      }
    }
    while (!endsExpr(context.positionKind()) && context.positionContinues(state.token()));
    expr.done(NodeKind.UnportedExpr);
  }

  private static boolean endsExpr(@Nullable IElementType kind) {
    return kind == null ||
           kind == CbToken.Semi ||
           kind == CbToken.Comma ||
           kind == CbToken.CloseParen ||
           kind == CbToken.CloseSquareBracket ||
           kind == CbToken.CloseCurlyBrace ||
           HandleDeclScopeLoop.startsDeclaration(kind);
  }

  /**
   * Skips a parameter list, {@code [...]} or {@code (...)}, as one group. Stands for Carbon's
   * HandlePatternListAsImplicit and HandlePatternListAsExplicit.
   */
  static void handleUnportedPatternList(@NotNull Context context) {
    context.popAndDiscardState();
    PsiBuilder.Marker list = context.builder().mark();
    boolean skipped = context.skipMatchingGroup();
    assert skipped : "a pattern list starts at an opening bracket";
    list.done(NodeKind.UnportedParamList);
  }
}
