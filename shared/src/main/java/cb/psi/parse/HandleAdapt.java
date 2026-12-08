package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/** Port of carbon-lang/toolchain/parse/handle_adapt.cpp: {@code adapt T;} in a class. */
final class HandleAdapt {

  private HandleAdapt() {
  }

  // Handles processing of a complete `adapt T` declaration.
  static void handleAdaptAfterIntroducer(@NotNull Context context) {
    Context.State state = context.popState();
    context.pushState(state, StateKind.AdaptDecl);
    context.pushStateForExpr();
  }

  // Handles processing of a complete `adapt T` declaration.
  static void handleAdaptDecl(@NotNull Context context) {
    // TODO (Carbon): This is identical to HandleBaseDecl other than the `NodeKind`,
    // and very similar to `HandleNamespaceFinish` and `HandleAliasFinish`.
    // We should factor out this common work.
    Context.State state = context.popState();
    context.addNodeExpectingDeclSemi(state, NodeKind.AdaptDecl, CbToken.Adapt, /*isDefAllowed=*/false);
  }
}
