package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_require.cpp: {@code require T impls I;} in an interface.
 * <p>
 * RequireBeforeImpls has an open marker at the start of the type before {@code impls}, for the
 * RequireTypeImpls node, as ImplBeforeAs has for ImplTypeAs.
 */
final class HandleRequire {

  private HandleRequire() {
  }

  static void handleRequireAfterIntroducer(@NotNull Context context) {
    Context.State state = context.popState();
    context.pushState(state, StateKind.RequireDecl);

    if (context.positionIs(CbToken.Impls)) {
      // impls <expression> ...
      context.addLeafNode(NodeKind.RequireDefaultSelfImpls);
      context.pushStateForExpr();
    }
    else {
      // <expression> impls <expression>...
      context.pushStateWithSubtreeStart(StateKind.RequireBeforeImpls);
      context.pushStateForExpr(PrecedenceGroup.forRequirements());
    }
  }

  static void handleRequireBeforeImpls(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.consumeIf(CbToken.Impls)) {
      context.addNode(state, NodeKind.RequireTypeImpls);
      context.pushStateForExpr();
    }
    else {
      if (!state.hasError()) {
        context.errorAfterPreviousToken("expected `impls` in `require` declaration");
      }
      // IDE-specific: no RequireTypeImpls node is added, so the marker is dropped.
      context.dropSubtreeStart(state);
      context.returnErrorOnState();
    }
  }

  static void handleRequireDecl(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNodeExpectingDeclSemi(state, NodeKind.RequireDecl, CbToken.Require, /*isDefAllowed=*/false);
  }
}
