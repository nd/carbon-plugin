package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_match.cpp: {@code match (x) { case p if (c) => { ... } default => { ... } }}.
 * <p>
 * Markers: the MatchIntroducer state has an open marker at the {@code match}, which becomes the
 * MatchStatementStart node after the {@code {}; {@code precede()} opens the marker for MatchStatement.
 * MatchCaseIntroducer and MatchDefaultIntroducer have an open marker at the {@code case} or
 * {@code default}, which becomes the MatchCase or MatchDefault node after the {@code =>};
 * {@code precede()} then opens MatchHandlerStart, closed after the {@code {}, and again MatchHandler,
 * closed after the {@code }}. MatchCaseGuardFinish has an open marker at the guard's {@code if}.
 */
final class HandleMatch {

  private HandleMatch() {
  }

  /**
   * Closes the state's marker as the case or default label, and adds the MatchHandlerStart and
   * MatchHandler nodes around it, for a handler without a block. Carbon adds the three nodes with
   * errors.
   */
  private static void addHandlerWithoutBlock(@NotNull Context context, @NotNull Context.State state,
                                             @NotNull NodeKind labelKind) {
    PsiBuilder.Marker label = state.subtreeStart();
    assert label != null;
    context.addNode(state, labelKind);
    PsiBuilder.Marker handlerStart = label.precede();
    handlerStart.done(NodeKind.MatchHandlerStart);
    handlerStart.precede().done(NodeKind.MatchHandler);
  }

  private static void handleMatchHandlerStart(@NotNull Context context, @NotNull NodeKind labelKind) {
    Context.State state = context.popState();

    if (!context.positionIs(CbToken.EqualGreater)) {
      if (!state.hasError()) {
        context.errorAfterPreviousToken("expected `=>` introducing statement block");
      }
      addHandlerWithoutBlock(context, state, labelKind);
      context.skipPastLikelyEnd(context.position());
      return;
    }

    PsiBuilder.Marker label = state.subtreeStart();
    assert label != null;
    context.consume();
    context.addNode(state, labelKind);
    PsiBuilder.Marker handlerStart = label.precede();
    if (!context.positionIs(CbToken.OpenCurlyBrace)) {
      if (!state.hasError()) {
        context.errorAtOpeningBracketInsertionPoint("expected `{` after `=>`");
      }
      handlerStart.done(NodeKind.MatchHandlerStart);
      handlerStart.precede().done(NodeKind.MatchHandler);
      context.skipPastLikelyEnd(context.position());
      return;
    }

    context.consume();
    handlerStart.done(NodeKind.MatchHandlerStart);
    context.pushState(state.withSubtreeStart(handlerStart.precede()), StateKind.MatchHandlerFinish);
    context.pushState(StateKind.StatementScopeLoop);
  }

  private static void emitUnexpectedTokenAndRecover(@NotNull Context context) {
    context.errorAtPosition("unexpected `" + Context.spelling(context.positionKind()) +
                            "`; expected `case`, `default` or `}`");
    context.returnErrorOnState();
    context.skipPastLikelyEnd(context.position());
  }

  // The state's subtree start is at the `match`.
  static void handleMatchIntroducer(@NotNull Context context) {
    Context.State state = context.popState();

    // IDE-specific: Carbon adds a Placeholder node here, and replaces it with MatchIntroducer in
    // MatchConditionFinish. A PSI leaf can be added at its token right away.
    int matchToken = context.position();
    context.addLeafNode(NodeKind.MatchIntroducer);
    context.pushState(state.withToken(matchToken), StateKind.MatchConditionFinish);
    context.pushStateWithSubtreeStart(StateKind.ParenConditionAsMatch, matchToken);
  }

  static void handleMatchConditionFinish(@NotNull Context context) {
    Context.State state = context.popState();
    PsiBuilder.Marker start = state.subtreeStart();
    assert start != null;

    if (!context.positionIs(CbToken.OpenCurlyBrace)) {
      if (!state.hasError()) {
        context.errorAtOpeningBracketInsertionPoint("expected `{` starting block with cases");
      }
      context.addNode(state, NodeKind.MatchStatementStart);
      start.precede().done(NodeKind.MatchStatement);
      context.skipPastLikelyEnd(context.position());
      return;
    }

    context.consume();
    context.addNode(state, NodeKind.MatchStatementStart);
    state = state.withHasError(false).withSubtreeStart(start.precede());

    if (context.positionIs(CbToken.CloseCurlyBrace)) {
      context.errorAfterPreviousToken("expected cases");
      state = state.withError();
    }

    context.pushState(state, StateKind.MatchStatementFinish);
    context.pushState(StateKind.MatchCaseLoop);
  }

  static void handleMatchCaseLoop(@NotNull Context context) {
    context.popAndDiscardState();

    if (context.positionIs(CbToken.Case)) {
      context.pushState(StateKind.MatchCaseLoop);
      context.pushStateWithSubtreeStart(StateKind.MatchCaseIntroducer);
    }
    else if (context.positionIs(CbToken.Default)) {
      context.pushState(StateKind.MatchCaseLoopAfterDefault);
      context.pushStateWithSubtreeStart(StateKind.MatchDefaultIntroducer);
    }
    // IDE-specific: the cases also end at the end of file, as the `}` may be missing.
    else if (!context.positionIs(CbToken.CloseCurlyBrace) && !context.atEnd()) {
      emitUnexpectedTokenAndRecover(context);
      context.pushState(StateKind.MatchCaseLoop);
    }
  }

  static void handleMatchCaseLoopAfterDefault(@NotNull Context context) {
    context.popAndDiscardState();

    if (context.positionIs(CbToken.Case) || context.positionIs(CbToken.Default)) {
      context.errorAtPosition("unreachable case; `" + Context.spelling(context.positionKind()) +
                              "` occurs after the `default`");
      context.returnErrorOnState();
      context.pushState(StateKind.MatchCaseLoopAfterDefault);
      context.skipPastLikelyEnd(context.position());
    }
    // IDE-specific: the cases also end at the end of file, as the `}` may be missing.
    else if (!context.positionIs(CbToken.CloseCurlyBrace) && !context.atEnd()) {
      emitUnexpectedTokenAndRecover(context);
      context.pushState(StateKind.MatchCaseLoopAfterDefault);
    }
  }

  // The state's subtree start is at the `case`.
  static void handleMatchCaseIntroducer(@NotNull Context context) {
    Context.State state = context.popState();

    context.addLeafNode(NodeKind.MatchCaseIntroducer);
    context.pushState(state, StateKind.MatchCaseAfterPattern);
    context.pushStateForPattern(StateKind.Pattern,
                                Context.PatternFlags.DEFAULT.withBindingContext(Context.BindingContext.ExplicitParam),
                                PrecedenceGroup.forTopLevelPattern(), /*subtreeStart=*/false);
  }

  static void handleMatchCaseAfterPattern(@NotNull Context context) {
    Context.State state = context.popState();

    if (state.hasError()) {
      addHandlerWithoutBlock(context, state, NodeKind.MatchCase);
      context.skipPastLikelyEnd(context.position());
      return;
    }

    context.pushState(state, StateKind.MatchCaseStart);
    if (context.positionIs(CbToken.If)) {
      context.pushStateWithSubtreeStart(StateKind.MatchCaseGuardFinish);
      context.addLeafNode(NodeKind.MatchCaseGuardIntroducer);
      if (context.positionIs(CbToken.OpenParen)) {
        context.addLeafNode(NodeKind.MatchCaseGuardStart);
        context.pushStateForExpr();
      }
      else {
        if (!state.hasError()) {
          context.errorAtOpeningBracketInsertionPoint("expected `(` after `if`");
        }
        context.addEmptyNode(NodeKind.MatchCaseGuardStart);
        context.addInvalidParse();
        Context.State guardState = context.popState();
        context.addNode(guardState, NodeKind.MatchCaseGuard);
        Context.State caseState = context.popState();
        addHandlerWithoutBlock(context, caseState, NodeKind.MatchCase);
        context.skipPastLikelyEnd(context.position());
      }
    }
  }

  static void handleMatchCaseGuardFinish(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.consumeIf(CbToken.CloseParen)) {
      context.addNode(state, NodeKind.MatchCaseGuard);
    }
    else {
      if (!state.hasError()) {
        context.errorAfterPreviousToken("expected `)`");
      }
      context.addNode(state, NodeKind.MatchCaseGuard);
      context.returnErrorOnState();
      context.skipPastLikelyEnd(context.position());
    }
  }

  static void handleMatchCaseStart(@NotNull Context context) {
    handleMatchHandlerStart(context, NodeKind.MatchCase);
  }

  // The state's subtree start is at the `default`.
  static void handleMatchDefaultIntroducer(@NotNull Context context) {
    context.addLeafNode(NodeKind.MatchDefaultIntroducer);
    handleMatchHandlerStart(context, NodeKind.MatchDefault);
  }

  // IDE-specific: Carbon consumes the `}` unconditionally; here it may be missing at the end of file.
  static void handleMatchHandlerFinish(@NotNull Context context) {
    Context.State state = context.popState();
    if (!context.consumeIf(CbToken.CloseCurlyBrace)) {
      context.errorAfterPreviousToken("expected `}`");
    }
    context.addNode(state, NodeKind.MatchHandler);
  }

  // IDE-specific: Carbon consumes the `}` unconditionally; here it may be missing at the end of file.
  static void handleMatchStatementFinish(@NotNull Context context) {
    Context.State state = context.popState();
    if (!context.consumeIf(CbToken.CloseCurlyBrace)) {
      context.errorAfterPreviousToken("expected `}`");
    }
    context.addNode(state, NodeKind.MatchStatement);
  }
}
