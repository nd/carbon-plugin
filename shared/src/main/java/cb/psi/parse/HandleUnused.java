package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/** Port of carbon-lang/toolchain/parse/handle_unused.cpp: {@code unused} patterns. */
final class HandleUnused {

  private HandleUnused() {
  }

  /** The state's subtree start is at the {@code unused}, for the UnusedPattern node. */
  static void handleUnusedPattern(@NotNull Context context) {
    Context.State state = context.popState();

    if (state.inUnusedPattern()) {
      context.errorAtPosition("`unused` nested within another `unused`");
    }

    // Carbon pushes a new state, so the error isn't passed on.
    context.pushState(state.withHasError(false), StateKind.FinishUnusedPattern);
    assert context.positionIs(CbToken.Unused);
    context.consume();
    context.pushStateForPattern(StateKind.Pattern, state.pattern().withInUnusedPattern(true),
                                state.ambientPrecedence(), /*subtreeStart=*/false);
  }

  static void handleFinishUnusedPattern(@NotNull Context context) {
    Context.State state = context.popState();

    context.addNode(state, NodeKind.UnusedPattern);

    // Propagate errors to the parent state so that they can take different
    // actions on invalid patterns.
    if (state.hasError()) {
      context.returnErrorOnState();
    }
  }
}
