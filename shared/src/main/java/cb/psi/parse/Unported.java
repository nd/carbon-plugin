package cb.psi.parse;

import org.jetbrains.annotations.NotNull;

/**
 * Plugin-only handlers for syntax whose Carbon handlers aren't ported yet. They skip the syntax
 * without an error, so that valid code isn't reported while the port is incomplete. Each one is
 * removed when the corresponding Carbon handler is ported.
 */
final class Unported {

  private Unported() {
  }

  /**
   * Skips a {@code match} statement: the {@code match}, its parenthesized condition and its braced
   * body, each bracket group as a whole. Stands for Carbon's HandleMatchIntroducer. The state's
   * subtree start is at the {@code match}.
   */
  static void handleUnportedMatch(@NotNull Context context) {
    Context.State state = context.popState();
    context.consume();
    context.skipMatchingGroup();
    context.skipMatchingGroup();
    context.addNode(state, NodeKind.UnportedStatement);
  }

  /**
   * Skips a struct pattern, {@code {...}}, as one group. Stands for Carbon's HandlePatternListAsStruct.
   * The state's subtree start is at the {@code {}.
   */
  static void handleUnportedStructPattern(@NotNull Context context) {
    Context.State state = context.popState();
    boolean skipped = context.skipMatchingGroup();
    assert skipped : "a struct pattern starts at an opening bracket";
    context.addNode(state, NodeKind.UnportedPattern);
  }
}
