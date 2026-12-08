package cb.psi.parse;

import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_typeof_expr.cpp: {@code typeof(x)}.
 * <p>
 * The TypeOfExpr state is pushed with an open marker before the {@code typeof}, for the TypeOfExpr
 * node.
 */
final class HandleTypeofExpr {

  private HandleTypeofExpr() {
  }

  static void handleTypeOfExpr(@NotNull Context context) {
    Context.State state = context.popState();

    int keyword = context.position();
    context.addLeafNode(NodeKind.TypeOfExprKeyword);
    int openParen = context.consumeAndAddOpenParen(keyword, NodeKind.TypeOfExprOpenParen);
    if (openParen >= 0) {
      // Stash the open paren token for use by ConsumeAndAddCloseSymbol.
      state = state.withToken(openParen);
    }
    else {
      state = state.withError();
    }
    context.pushState(state, StateKind.TypeOfExprFinish);
    context.pushStateForExpr();
  }

  static void handleTypeOfExprFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.consumeAndAddCloseSymbol(state, NodeKind.TypeOfExpr);
  }
}
