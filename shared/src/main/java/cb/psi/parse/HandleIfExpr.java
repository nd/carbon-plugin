package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_if_expr.cpp: {@code if c then a else b} expressions.
 * <p>
 * {@link HandleExpr#handleExpr} starts an {@code if} expression, pushing IfExprFinish and
 * IfExprFinishCondition, each with an open marker before the {@code if}. IfExprFinishCondition's
 * marker becomes IfExprIf, around {@code if} and the condition; IfExprFinish's becomes IfExprElse,
 * around the whole expression. IfExprFinishThen gets a marker before the {@code then}, for IfExprThen.
 */
final class HandleIfExpr {

  private HandleIfExpr() {
  }

  static void handleIfExprFinishCondition(@NotNull Context context) {
    Context.State state = context.popState();

    context.addNode(state, NodeKind.IfExprIf);

    if (context.positionIs(CbToken.Then)) {
      context.pushStateWithSubtreeStart(StateKind.IfExprFinishThen);
      context.consume();
      context.pushStateForExpr(PrecedenceGroup.forLeading(CbToken.If));
    }
    else {
      // TODO (Carbon): Include the location of the `if` token.
      if (!state.hasError()) {
        context.errorAfterPreviousToken("expected `then` after `if` condition");
      }
      // Add invalid nodes to substitute for `IfExprThen` and the final `Expr`.
      context.addInvalidParse();
      context.addInvalidParse();
      context.returnErrorOnState();
    }
  }

  static void handleIfExprFinishThen(@NotNull Context context) {
    Context.State state = context.popState();

    context.addNode(state, NodeKind.IfExprThen);

    if (context.positionIs(CbToken.Else)) {
      context.pushState(StateKind.IfExprFinishElse);
      context.consume();
      context.pushStateForExpr(PrecedenceGroup.forLeading(CbToken.If));
    }
    else {
      // TODO (Carbon): Include the location of the `if` token.
      if (!state.hasError()) {
        context.errorAfterPreviousToken("expected `else` after `if ... then ...`");
      }
      // Add an invalid node to substitute for the final `Expr`.
      context.addInvalidParse();
      context.returnErrorOnState();
    }
  }

  static void handleIfExprFinishElse(@NotNull Context context) {
    Context.State elseState = context.popState();

    // Propagate the location of `else`.
    Context.State ifState = context.popState();
    ifState = ifState.withToken(elseState.token()).withHasError(ifState.hasError() || elseState.hasError());
    context.pushState(ifState);
  }

  static void handleIfExprFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNode(state, NodeKind.IfExprElse);
  }
}
