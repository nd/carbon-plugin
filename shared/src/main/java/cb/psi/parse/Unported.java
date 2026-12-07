package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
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
   * Skips the statements of a function body, after its {@code {}, up to the {@code }} which closes
   * the body, or to the end of file. Stands for Carbon's HandleStatementScopeLoop. Bracket groups are
   * skipped as a whole, so the {@code }} of a nested block doesn't end the body. The skipped tokens
   * become one UnportedStatements node, unless there are none.
   */
  static void handleUnportedStatementScope(@NotNull Context context) {
    context.popState();
    if (context.atEnd() || context.positionIs(CbToken.CloseCurlyBrace)) {
      return;
    }
    PsiBuilder.Marker statements = context.builder().mark();
    do {
      if (!context.skipMatchingGroup()) {
        context.consume();
      }
    }
    while (!context.atEnd() && !context.positionIs(CbToken.CloseCurlyBrace));
    statements.done(NodeKind.UnportedStatements);
  }

  /**
   * Tokens which start an expression whose Carbon handling isn't ported: {@code if}, and the primary
   * expressions which need their own states ({@code array}, {@code form}, {@code typeof}).
   * HandleExprInPostfix skips such an expression as UnportedExpr.
   */
  static final TokenSet UNPORTED_EXPR_STARTS = TokenSet.create(
    CbToken.If, CbToken.Array, CbToken.Form, CbToken.TypeOf);

  /**
   * Skips the rest of an expression whose syntax isn't ported, starting at the current token, which
   * is always skipped. The caller adds the UnportedExpr node around it.
   * <p>
   * The expression ends before a {@code ;}, a {@code ,}, a {@code =} unless {@code equalContinues}
   * (it isn't an expression operator, and starts the initializer of a {@code let} or {@code var}; but
   * it is part of a {@code where} requirement), an unmatched closing bracket, a token which
   * can only start a declaration, or a line which doesn't continue the line of the expression's
   * {@code root} token (see {@link Context#positionContinues}). Bracket groups are skipped as a whole.
   */
  static void skipRestOfExpr(@NotNull Context context, int root, boolean equalContinues) {
    do {
      if (!context.skipMatchingGroup()) {
        context.consume();
      }
    }
    while (!endsExpr(context.positionKind(), equalContinues) && context.positionContinues(root));
  }

  private static boolean endsExpr(@Nullable IElementType kind, boolean equalContinues) {
    return kind == null ||
           kind == CbToken.Semi ||
           kind == CbToken.Comma ||
           (kind == CbToken.Equal && !equalContinues) ||
           kind == CbToken.CloseParen ||
           kind == CbToken.CloseSquareBracket ||
           kind == CbToken.CloseCurlyBrace ||
           HandleDeclScopeLoop.startsDeclaration(kind);
  }

  /**
   * Skips a struct pattern, {@code {...}}, as one group. Stands for Carbon's HandlePatternListAsStruct.
   * The state's subtree start is at the {@code {}.
   */
  static void handleUnportedStructPattern(@NotNull Context context) {
    Context.State state = context.popState();
    boolean skipped = context.skipMatchingGroup();
    assert skipped : "a struct pattern starts at an opening bracket";
    context.addNode(state, NodeKind.UnportedPattern);
  }
}
