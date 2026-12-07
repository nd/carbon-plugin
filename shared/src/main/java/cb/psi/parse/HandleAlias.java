package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_alias.cpp.
 */
final class HandleAlias {

  private HandleAlias() {
  }

  static void handleAlias(@NotNull Context context) {
    Context.State state = context.popState();

    context.pushState(state, StateKind.AliasAfterName);
    // Carbon passes BindingContext::CompileTimeEntityParam, which only matters for parameter lists.
    context.pushState(StateKind.DeclNameAndParams, state.token(), Context.BindingContext.CompileTimeEntityParam);
  }

  static void handleAliasAfterName(@NotNull Context context) {
    Context.State state = context.popState();

    if (state.hasError()) {
      context.recoverFromDeclError(state, NodeKind.Alias, /*skipPastLikelyEnd=*/true);
      return;
    }

    if (context.positionIs(CbToken.Equal)) {
      context.addLeafNode(NodeKind.AliasInitializer);
      context.pushState(state, StateKind.AliasFinish);
      context.pushStateForExpr();
    }
    else {
      context.errorAfterPreviousToken("`alias` requires a `=` for the source");
      context.recoverFromDeclError(state, NodeKind.Alias, /*skipPastLikelyEnd=*/true);
    }
  }

  static void handleAliasFinish(@NotNull Context context) {
    Context.State state = context.popState();

    context.addNodeExpectingDeclSemi(state, NodeKind.Alias, CbToken.Alias, /*isDefAllowed=*/false);
  }
}
