package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_paren_condition.cpp: the parenthesized condition of
 * {@code if} and {@code while}.
 * <p>
 * The ParenConditionAs* state's token is the {@code if} or {@code while}, and its subtree start is
 * after it, for the IfCondition or WhileCondition node.
 * <p>
 * Not ported yet: the Match variant, used by {@code match}.
 */
final class HandleParenCondition {

  private HandleParenCondition() {
  }

  // Handles ParenConditionAs(If|While|Match).
  private static void handleParenCondition(@NotNull Context context, @NotNull NodeKind startKind,
                                           @NotNull StateKind finishStateKind) {
    Context.State state = context.popState();

    int openParen = context.consumeAndAddOpenParen(state.token(), startKind);
    if (openParen >= 0) {
      state = state.withToken(openParen);
    }
    context.pushState(state, finishStateKind);

    if (openParen < 0 && context.positionIs(CbToken.OpenCurlyBrace)) {
      // For an open curly, assume the condition was completely omitted.
      // Expression parsing would treat the { as a struct, but instead assume it's
      // a code block and just emit an invalid parse.
      context.addInvalidParse();
    }
    else {
      context.pushStateForExpr();
    }
  }

  static void handleParenConditionAsIf(@NotNull Context context) {
    handleParenCondition(context, NodeKind.IfConditionStart, StateKind.ParenConditionFinishAsIf);
  }

  static void handleParenConditionAsWhile(@NotNull Context context) {
    handleParenCondition(context, NodeKind.WhileConditionStart, StateKind.ParenConditionFinishAsWhile);
  }

  static void handleParenConditionFinishAsIf(@NotNull Context context) {
    Context.State state = context.popState();
    context.consumeAndAddCloseSymbol(state, NodeKind.IfCondition);
  }

  static void handleParenConditionFinishAsWhile(@NotNull Context context) {
    Context.State state = context.popState();
    context.consumeAndAddCloseSymbol(state, NodeKind.WhileCondition);
  }
}
