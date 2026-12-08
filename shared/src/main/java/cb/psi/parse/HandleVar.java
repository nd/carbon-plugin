package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_var.cpp: {@code var} declarations, and {@code var}
 * inside a pattern.
 * <p>
 */
final class HandleVar {

  private HandleVar() {
  }

  /**
   * Handles VarAsRegular.
   * <p>
   * The VariablePattern node contains only the pattern, so VarAfterPattern gets its own marker at the
   * start of the pattern; the declaration's marker stays with VarFinish.
   */
  static void handleVarAsRegular(@NotNull Context context) {
    handleVar(context, context.popState());
  }

  /**
   * Handles VarAsReturned. The state's subtree start is at the {@code returned}, for the VariableDecl
   * node.
   * <p>
   * IDE-specific: Carbon adds the ReturnedModifier node after the VariableIntroducer one, as it does
   * for all modifiers; here it's in text order, before it.
   */
  static void handleVarAsReturned(@NotNull Context context) {
    Context.State state = context.popState();
    int returnedToken = context.position();

    if (context.positionKind(1) != CbToken.Var) {
      context.consume();
      context.errorAfterPreviousToken("expected `var` after `returned`");
      context.skipPastLikelyEnd(returnedToken);
      context.addNode(state, NodeKind.EmptyDecl);
      return;
    }

    context.addLeafNode(NodeKind.ReturnedModifier);
    context.addLeafNode(NodeKind.VariableIntroducer);
    handleVar(context, state);
  }

  // Handles VarAs(Regular|Returned).
  private static void handleVar(@NotNull Context context, @NotNull Context.State state) {
    // The finished variable declaration will start at the `var` or `returned`.
    context.pushState(state, StateKind.VarFinish);

    // TODO (Carbon): is there a cleaner way to give VarAfterPattern access to the `var`
    // token?
    context.pushState(state.withToken(context.previousToken()).withSubtreeStart(context.builder().mark()),
                      StateKind.VarAfterPattern);

    context.pushStateForPattern(StateKind.Pattern, Context.PatternFlags.DEFAULT.withInVarPattern(true),
                                PrecedenceGroup.forTopLevelPattern(), /*subtreeStart=*/false);
  }

  static void handleVarAfterPattern(@NotNull Context context) {
    Context.State state = context.popState();

    if (state.hasError()) {
      context.skipToNextOf(TokenSet.create(CbToken.Equal, CbToken.Semi), state.token());
    }

    context.addNode(state, NodeKind.VariablePattern);

    if (context.positionIs(CbToken.Equal)) {
      context.addLeafNode(NodeKind.VariableInitializer);
      context.pushStateForExpr();
    }
  }

  static void handleVarFinish(@NotNull Context context) {
    Context.State state = context.popState();

    if (!context.consumeIf(CbToken.Semi)) {
      // TODO (Carbon): Disambiguate between statement and member declaration.
      context.diagnoseExpectedDeclSemi(CbToken.Var);
      state = state.withError();
      context.skipPastLikelyEnd(state.token());
    }
    context.addNode(state, NodeKind.VariableDecl);
  }

  /** The state's subtree start is at the {@code var}, for the VariablePattern node. */
  static void handleVariablePattern(@NotNull Context context) {
    Context.State state = context.popState();

    if (state.inVarPattern()) {
      context.errorAtPosition("`var` nested within another `var`");
      state = state.withError();
    }

    context.pushState(state, StateKind.FinishVariablePattern);
    assert context.positionIs(CbToken.Var);
    context.consume();

    // A `var` binding is always runtime, regardless of the enclosing context.
    context.pushStateForPattern(StateKind.Pattern,
                                state.pattern().withInVarPattern(true).withBindingContext(Context.BindingContext.ExplicitParam),
                                state.ambientPrecedence(), /*subtreeStart=*/false);
  }

  static void handleFinishVariablePattern(@NotNull Context context) {
    Context.State state = context.popState();

    context.addNode(state, NodeKind.VariablePattern);

    // Propagate errors to the parent state so that they can take different
    // actions on invalid patterns.
    if (state.hasError()) {
      context.returnErrorOnState();
    }
  }
}
