package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/** Port of carbon-lang/toolchain/parse/handle_index_expr.cpp. */
final class HandleIndexExpr {

  private HandleIndexExpr() {
  }

  /**
   * The state's subtree start is the marker at the start of the indexed expression, which the
   * IndexExprStart node closes after the {@code [}. A marker preceding it is opened for the IndexExpr
   * node.
   */
  static void handleIndexExpr(@NotNull Context context) {
    Context.State state = context.popState();

    Context.State indexExpr = context.wrapPrecedingNodes(state);
    context.pushState(indexExpr, StateKind.IndexExprFinish);
    assert context.positionIs(CbToken.OpenSquareBracket);
    context.consume();
    context.addNode(state, NodeKind.IndexExprStart);
    context.pushStateForExpr();
  }

  static void handleIndexExprFinish(@NotNull Context context) {
    Context.State state = context.popState();

    context.consumeAndAddCloseSymbol(state, NodeKind.IndexExpr);
  }
}
