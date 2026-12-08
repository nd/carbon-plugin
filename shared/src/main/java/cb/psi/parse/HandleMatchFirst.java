package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_match_first.cpp: {@code match_first { ... }}, a group
 * of {@code impl} declarations.
 * <p>
 * As for a class definition, the declaration's marker becomes MatchFirstDefinitionStart, after the
 * {@code {}, and {@code precede()} opens the marker for MatchFirst.
 */
final class HandleMatchFirst {

  private HandleMatchFirst() {
  }

  static void handleMatchFirst(@NotNull Context context) {
    Context.State state = context.popState();
    PsiBuilder.Marker start = state.subtreeStart();
    assert start != null;

    // MatchFirstIntroducer node is automatically added for the MatchFirst state.
    // Carbon: ConsumeAndAddOpenCurlyBrace.
    if (context.positionIs(CbToken.OpenCurlyBrace)) {
      int openCurly = context.position();
      context.consume();
      context.addNode(state, NodeKind.MatchFirstDefinitionStart);
      state = state.withToken(openCurly);
    }
    else {
      context.errorAtOpeningBracketInsertionPoint(
        "expected `{` after `" + Context.spelling(context.tokenKind(state.token())) + "`");
      context.addNode(state, NodeKind.MatchFirstDefinitionStart);
      // Don't try consume a closing brace.
      start.precede().done(NodeKind.MatchFirst);
      return;
    }

    context.pushState(state.withSubtreeStart(start.precede()), StateKind.MatchFirstFinish);
    context.pushState(StateKind.DeclScopeLoopAsRegular);
  }

  static void handleMatchFirstFinish(@NotNull Context context) {
    Context.State state = context.popState();

    // Carbon recovers from a missing `}` by just moving on.
    //
    // IDE-specific: the declaration scope ends at a `}` or at the end of file. Carbon's lexer
    // guarantees a `}`; here it may be missing at the end of file, which is reported as for other
    // definitions.
    if (!context.consumeIf(CbToken.CloseCurlyBrace)) {
      context.errorAfterPreviousToken("expected `}`");
    }
    context.addNode(state, NodeKind.MatchFirst);
  }
}
