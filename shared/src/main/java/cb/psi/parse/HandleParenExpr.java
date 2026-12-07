package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_paren_expr.cpp: parenthesized expressions, tuple
 * literals, and call arguments, which are parsed like tuple elements.
 * <p>
 * IDE-specific: Carbon's lexer guarantees that every {@code (} has a matching {@code )}, so the
 * finish states consume the {@code )} unconditionally. Here the {@code )} may be missing, and
 * {@link Context#consumeListClose} reports it.
 */
final class HandleParenExpr {

  private HandleParenExpr() {
  }

  static void handleOnlyParenExpr(@NotNull Context context) {
    Context.State state = context.popState();

    // Advance past the open paren.
    // The ParenExpr node contains the ParenExprStart, so its marker is opened first.
    PsiBuilder.Marker parenExpr = context.builder().mark();
    int openParen = context.position();
    assert context.positionIs(CbToken.OpenParen);
    context.addLeafNode(NodeKind.ParenExprStart);
    state = state.withToken(openParen).withSubtreeStart(parenExpr);
    context.pushState(state, StateKind.OnlyParenExprFinish);
    context.pushStateForExpr();
  }

  /** Carbon: FinishParenExpr. */
  private static void finishParenExpr(@NotNull Context context, @NotNull Context.State state) {
    context.consumeListClose(state, CbToken.CloseParen);
    context.addNode(state, NodeKind.ParenExpr);
  }

  static void handleOnlyParenExprFinish(@NotNull Context context) {
    Context.State state = context.popState();
    if (!context.positionIs(CbToken.CloseParen)) {
      if (!state.hasError()) {
        context.errorAfterPreviousToken("expected `)`");
        state = state.withError();
      }
      // Recover from the invalid token.
      // IDE-specific: there may be no matching `)`; then it is missing.
      context.skipToNextOf(TokenSet.create(CbToken.CloseParen), state.token());
    }
    finishParenExpr(context, state);
  }

  static void handleParenExpr(@NotNull Context context) {
    Context.State state = context.popState();

    // Advance past the open paren. The placeholder will be replaced at the end
    // based on whether we determine this is a tuple or parenthesized expression.
    assert context.positionIs(CbToken.OpenParen);
    state = state.withSubtreeStart(context.addPlaceholderNode());

    if (context.positionIs(CbToken.CloseParen)) {
      context.pushState(state, StateKind.TupleLiteralFinish);
    }
    else {
      context.pushState(state, StateKind.ParenExprFinish);
      context.pushState(StateKind.ExprAfterOpenParenFinish);
      context.pushStateForExpr();
    }
  }

  static void handleExprAfterOpenParenFinish(@NotNull Context context) {
    Context.State state = context.popState();

    Context.ListTokenKind listTokenKind = context.consumeListToken(
      NodeKind.TupleLiteralComma, CbToken.CloseParen, state.hasError(), context.topState().token());
    if (listTokenKind == Context.ListTokenKind.Close) {
      return;
    }

    // We found a comma, so switch parent state to tuple handling.
    Context.State finishState = context.popState();
    assert finishState.kind() == StateKind.ParenExprFinish : "Unexpected parent state, found: " + finishState.kind();
    context.pushState(finishState, StateKind.TupleLiteralFinish);

    // If the comma is not immediately followed by a close paren, push handlers
    // for the next tuple element.
    if (listTokenKind != Context.ListTokenKind.CommaClose) {
      context.pushState(StateKind.TupleLiteralElementFinish);
      context.pushStateForExpr();
    }
  }

  static void handleTupleLiteralElementFinish(@NotNull Context context) {
    Context.State state = context.popState();

    if (state.hasError()) {
      context.returnErrorOnState();
    }

    if (context.consumeListToken(NodeKind.TupleLiteralComma, CbToken.CloseParen, state.hasError(),
                                 context.topState().token()) == Context.ListTokenKind.Comma) {
      context.pushState(StateKind.TupleLiteralElementFinish);
      context.pushStateForExpr();
    }
  }

  static void handleParenExprFinish(@NotNull Context context) {
    Context.State state = context.popState();

    PsiBuilder.Marker placeholder = state.subtreeStart();
    assert placeholder != null;
    state = state.withSubtreeStart(context.replacePlaceholderNode(placeholder, NodeKind.ParenExprStart));
    finishParenExpr(context, state);
  }

  static void handleTupleLiteralFinish(@NotNull Context context) {
    Context.State state = context.popState();

    PsiBuilder.Marker placeholder = state.subtreeStart();
    assert placeholder != null;
    state = state.withSubtreeStart(context.replacePlaceholderNode(placeholder, NodeKind.TupleLiteralStart));
    context.consumeListClose(state, CbToken.CloseParen);
    context.addNode(state, NodeKind.TupleLiteral);
  }

  /**
   * The state's subtree start is the marker at the start of the callee, which the CallExprStart node
   * closes after the {@code (}. A marker preceding it is opened for the CallExpr node.
   */
  static void handleCallExpr(@NotNull Context context) {
    Context.State state = context.popState();

    Context.State callExpr = context.wrapPrecedingNodes(state);
    context.pushState(callExpr, StateKind.CallExprFinish);
    context.consume();
    context.addNode(state, NodeKind.CallExprStart);
    if (!context.positionIs(CbToken.CloseParen)) {
      context.pushState(StateKind.TupleLiteralElementFinish);
      context.pushStateForExpr();
    }
  }

  static void handleCallExprFinish(@NotNull Context context) {
    Context.State state = context.popState();

    context.consumeListClose(state, CbToken.CloseParen);
    context.addNode(state, NodeKind.CallExpr);
  }
}
