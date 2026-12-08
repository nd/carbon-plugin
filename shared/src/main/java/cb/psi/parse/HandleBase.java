package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/** Port of carbon-lang/toolchain/parse/handle_base.cpp: {@code base: B;} and {@code extend base: B;}. */
final class HandleBase {

  private HandleBase() {
  }

  // Handles a `base` declaration after the introducer.
  static void handleBaseAfterIntroducer(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.positionIs(CbToken.Colon)) {
      context.addLeafNode(NodeKind.BaseColon);
    }
    else {
      context.errorAfterPreviousToken("`class` or `:` expected after `base`");
      int baseToken = context.previousToken();
      if (context.tokenKind(context.tokenBefore(baseToken)) != CbToken.Extend) {
        context.recoverFromDeclError(state, NodeKind.BaseDecl, /*skipPastLikelyEnd=*/true);
        return;
      }
      // Preserve the `extend base` tree shape using an errored placeholder.
      context.addEmptyNode(NodeKind.BaseColon);
      state = state.withError();
    }

    context.pushState(state, StateKind.BaseDecl);
    context.pushStateForExpr();
  }

  // Handles processing of a complete `base: B` declaration.
  static void handleBaseDecl(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNodeExpectingDeclSemi(state, NodeKind.BaseDecl, CbToken.Base, /*isDefAllowed=*/false);
  }
}
