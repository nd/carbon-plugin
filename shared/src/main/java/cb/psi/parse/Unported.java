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
   * Skips a {@code match} statement: the {@code match}, its parenthesized condition and its braced
   * body, each bracket group as a whole. Stands for Carbon's HandleMatchIntroducer. The state's
   * subtree start is at the {@code match}.
   */
  static void handleUnportedMatch(@NotNull Context context) {
    Context.State state = context.popState();
    context.consume();
    context.skipMatchingGroup();
    context.skipMatchingGroup();
    context.addNode(state, NodeKind.UnportedStatement);
  }

  /**
   * Tokens which start an expression whose Carbon handling isn't ported: the primary expressions
   * which need their own states ({@code array}, {@code form}, {@code typeof}).
   * HandleExprInPostfix skips such an expression as UnportedExpr.
   */
  static final TokenSet UNPORTED_EXPR_STARTS = TokenSet.create(
    CbToken.Array, CbToken.Form, CbToken.TypeOf);

  /**
   * Skips the rest of an expression whose syntax isn't ported, starting at the current token, which
   * is always skipped. The caller adds the UnportedExpr node around it.
   * <p>
   * The expression ends before a {@code ;}, a {@code ,}, a {@code =} (it isn't an expression
   * operator, and starts the initializer of a {@code let} or {@code var}), an unmatched closing
   * bracket, a token which
   * can only start a declaration, or a line which doesn't continue the line of the expression's
   * {@code root} token (see {@link Context#positionContinues}). Bracket groups are skipped as a whole.
   */
  static void skipRestOfExpr(@NotNull Context context, int root) {
    do {
      if (!context.skipMatchingGroup()) {
        context.consume();
      }
    }
    while (!endsExpr(context.positionKind()) && context.positionContinues(root));
  }

  private static boolean endsExpr(@Nullable IElementType kind) {
    return kind == null ||
           kind == CbToken.Semi ||
           kind == CbToken.Comma ||
           kind == CbToken.Equal ||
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
