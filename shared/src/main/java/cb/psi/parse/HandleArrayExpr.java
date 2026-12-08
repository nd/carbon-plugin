package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_array_expr.cpp: {@code array(T, N)}.
 * <p>
 * The ArrayExpr state is pushed with an open marker before the {@code array}, for the ArrayExpr node.
 */
final class HandleArrayExpr {

  private HandleArrayExpr() {
  }

  static void handleArrayExpr(@NotNull Context context) {
    Context.State state = context.popState();

    int arrayToken = context.position();
    context.addLeafNode(NodeKind.ArrayExprKeyword);
    int openParen = context.consumeAndAddOpenParen(arrayToken, NodeKind.ArrayExprOpenParen);
    if (openParen >= 0) {
      state = state.withToken(openParen);
    }
    else {
      state = state.withError();
    }
    context.pushState(state, StateKind.ArrayExprComma);
    context.pushStateForExpr();
  }

  static void handleArrayExprComma(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.positionIs(CbToken.Comma)) {
      context.addLeafNode(NodeKind.ArrayExprComma);
    }
    else {
      context.addEmptyNode(NodeKind.ArrayExprComma);
      context.errorAfterPreviousToken("expected `,` in `array(Type, Count)`");
      state = state.withError();
    }
    context.pushState(state, StateKind.ArrayExprFinish);
    context.pushStateForExpr();
  }

  static void handleArrayExprFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.consumeAndAddCloseSymbol(state, NodeKind.ArrayExpr);
  }
}
