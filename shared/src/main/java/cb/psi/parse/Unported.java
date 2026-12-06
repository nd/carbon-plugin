package cb.psi.parse;

import com.intellij.lang.PsiBuilder;
import org.jetbrains.annotations.NotNull;

/**
 * Plugin-only handlers for syntax whose Carbon handlers aren't ported yet. They skip the syntax
 * without an error, so that valid code isn't reported while the port is incomplete. Each one is
 * removed when the corresponding Carbon handler is ported.
 */
final class Unported {

  private Unported() {
  }

  /** Skips a declaration, after its modifiers and introducer, to its likely end. */
  static void handleUnportedDecl(@NotNull Context context) {
    Context.State state = context.popState();
    context.skipPastLikelyEnd(state.token());
    context.addNode(state, NodeKind.UnportedDecl);
  }

  /**
   * Skips a parameter list, {@code [...]} or {@code (...)}, as one group. Stands for Carbon's
   * HandlePatternListAsImplicit and HandlePatternListAsExplicit.
   */
  static void handleUnportedPatternList(@NotNull Context context) {
    context.popAndDiscardState();
    PsiBuilder.Marker list = context.builder().mark();
    boolean skipped = context.skipMatchingGroup();
    assert skipped : "a pattern list starts at an opening bracket";
    list.done(NodeKind.UnportedParamList);
  }
}
