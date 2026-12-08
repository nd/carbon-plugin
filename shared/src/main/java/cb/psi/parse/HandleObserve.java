package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_observe.cpp: {@code observe A == B impls C;}.
 * <p>
 * IDE-specific: Carbon passes the declaration's state from ObserveOperator to ObserveFinishOperator
 * and back, and finally to ObserveDecl, while each ObserveEqualEqual or ObserveImpls node wraps the
 * previous one. Here two markers are open at once: the declaration's, and the one around the
 * operator chain. So ObserveDecl is pushed first, below the loop, holding the declaration's marker;
 * the loop states hold the chain's marker, which each operator node closes and then
 * {@code precede()}s, as in the expression loop.
 */
final class HandleObserve {

  private HandleObserve() {
  }

  static void handleObserveAfterIntroducer(@NotNull Context context) {
    Context.State state = context.popState();
    context.pushState(state, StateKind.ObserveDecl);
    context.pushStateWithSubtreeStart(StateKind.ObserveOperator, state.token());
    context.pushStateForExpr(PrecedenceGroup.forRequirements());
  }

  static void handleObserveOperator(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.positionIs(CbToken.EqualEqual)) {
      int operator = context.position();
      context.consume();
      context.pushState(state.withToken(operator), StateKind.ObserveFinishOperator);
      context.pushStateForExpr(PrecedenceGroup.forRequirements());
    }
    else if (context.positionIs(CbToken.Impls)) {
      int operator = context.position();
      context.consume();
      context.pushState(state.withToken(operator), StateKind.ObserveFinishOperator);
      context.pushStateForExpr();
    }
    else {
      if (!state.hasError()) {
        context.errorAfterPreviousToken("observe should use `==` or `impls` operator");
      }
      context.dropSubtreeStart(state);
      Context.State declState = context.popState();
      assert declState.kind() == StateKind.ObserveDecl;
      context.recoverFromDeclError(declState.withToken(state.token()).withHasError(true), NodeKind.ObserveDecl,
                                   /*skipPastLikelyEnd=*/true);
    }
  }

  static void handleObserveFinishOperator(@NotNull Context context) {
    Context.State state = context.popState();

    Context.State next = context.wrapPrecedingNodes(state);
    if (context.tokenKind(state.token()) == CbToken.EqualEqual) {
      context.addNode(state, NodeKind.ObserveEqualEqual);
    }
    else {
      context.addNode(state, NodeKind.ObserveImpls);
    }

    if (context.positionIs(CbToken.Semi)) {
      // Carbon: PushState(state, ObserveDecl). It's already on the stack; pass the error on.
      context.dropSubtreeStart(next);
      if (state.hasError()) {
        context.returnErrorOnState();
      }
    }
    else {
      context.pushState(next, StateKind.ObserveOperator);
    }
  }

  static void handleObserveDecl(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNodeExpectingDeclSemi(state, NodeKind.ObserveDecl, CbToken.Observe, /*isDefAllowed=*/false);
  }
}
