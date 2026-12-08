package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_impl.cpp: the header of an {@code impl} declaration,
 * {@code impl forall [T: type] T as I}. The rest, {@code ;} or a body, is
 * {@link HandleDeclDefinition#handleDeclOrDefinitionAsImpl}.
 * <p>
 * Markers: ImplBeforeAs has an open marker at the start of the type before {@code as}, for the
 * ImplTypeAs node, which contains the type and the {@code as}.
 */
final class HandleImpl {

  private HandleImpl() {
  }

  private static void expectAsOrTypeExpression(@NotNull Context context) {
    if (context.positionIs(CbToken.As)) {
      // as <expression> ...
      context.addLeafNode(NodeKind.ImplDefaultSelfAs);
      context.pushStateForExpr();
    }
    else {
      // <expression> as <expression>...
      context.pushStateWithSubtreeStart(StateKind.ImplBeforeAs);
      context.pushStateForExpr(PrecedenceGroup.forImplAs());
    }
  }

  static void handleImplAfterIntroducer(@NotNull Context context) {
    Context.State state = context.popState();
    context.pushState(state, StateKind.DeclOrDefinitionAsImpl);

    if (context.positionIs(CbToken.Forall)) {
      // forall [<implicit parameter list>] ...
      context.pushState(StateKind.ImplAfterForall);
      context.addLeafNode(NodeKind.Forall);
      if (context.positionIs(CbToken.OpenSquareBracket)) {
        context.pushStateForPattern(StateKind.PatternListAsImplicit,
                                    Context.PatternFlags.DEFAULT.withBindingContext(Context.BindingContext.DeducedParam),
                                    PrecedenceGroup.forTopLevelExpr(), /*subtreeStart=*/true);
      }
      else {
        context.errorAtOpeningBracketInsertionPoint("expected `[` after `forall` in `impl` declaration");
        context.returnErrorOnState();
        // If we aren't producing a node from the PatternListAsImplicit state,
        // we still need to create a node to be the child of the `ImplForall`
        // token created in the `ImplAfterForall` state.
        context.addInvalidParse();
      }
    }
    else {
      // One of:
      //   as <expression> ...
      //   <expression> as <expression>...
      expectAsOrTypeExpression(context);
    }
  }

  static void handleImplAfterForall(@NotNull Context context) {
    Context.State state = context.popState();
    if (state.hasError()) {
      context.returnErrorOnState();
    }

    // One of:
    //   as <expression> ...
    //   <expression> as <expression>...
    expectAsOrTypeExpression(context);
  }

  static void handleImplBeforeAs(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.consumeIf(CbToken.As)) {
      context.addNode(state, NodeKind.ImplTypeAs);
      context.pushStateForExpr();
    }
    else {
      if (!state.hasError()) {
        context.errorAfterPreviousToken("expected `as` in `impl` declaration");
      }
      // IDE-specific: no ImplTypeAs node is added, so the marker is dropped.
      context.dropSubtreeStart(state);
      context.returnErrorOnState();
    }
  }
}
