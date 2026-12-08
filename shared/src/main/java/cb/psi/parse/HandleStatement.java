package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_statement.cpp: statements in a function body.
 * <p>
 * Markers: a statement's node starts at its first token, so its finish state is pushed with an open
 * marker there: ExprStatementFinish, StatementBreakFinish, StatementReturn, StatementForFinish,
 * StatementIfConditionFinish, and so on. Nodes which start after a token Carbon consumes and
 * discards, like the ForHeader after {@code for}, get a marker after that token.
 * <p>
 * Not ported yet: {@code match}, which {@link Unported#handleUnportedMatch} skips.
 */
final class HandleStatement {

  private HandleStatement() {
  }

  /** Tokens which start a declaration in a statement context. */
  private static final TokenSet DECL_INTRODUCERS = TokenSet.create(
    CbToken.Adapt, CbToken.Alias, CbToken.Choice, CbToken.Class, CbToken.Constraint, CbToken.Fn, CbToken.Import,
    CbToken.Interface, CbToken.Let, CbToken.Library, CbToken.MatchFirst, CbToken.Namespace, CbToken.Observe,
    // We intentionally don't handle Package here, because `package.` can be
    // used at the start of an expression, and it's not worth disambiguating it.
    CbToken.Var, CbToken.Where);

  static void handleStatement(@NotNull Context context) {
    context.popAndDiscardState();

    IElementType kind = context.positionKind();
    if (kind == CbToken.Break) {
      context.pushStateWithSubtreeStart(StateKind.StatementBreakFinish);
      context.addLeafNode(NodeKind.BreakStatementStart);
    }
    else if (kind == CbToken.Continue) {
      context.pushStateWithSubtreeStart(StateKind.StatementContinueFinish);
      context.addLeafNode(NodeKind.ContinueStatementStart);
    }
    else if (kind == CbToken.For) {
      context.pushStateWithSubtreeStart(StateKind.StatementForFinish);
      int forToken = context.position();
      context.consume();
      // IDE-specific: StatementForHeader gets its marker after the `for`; see handleStatementForHeader.
      context.pushStateWithSubtreeStart(StateKind.StatementForHeader, forToken);
    }
    else if (kind == CbToken.If) {
      context.pushState(StateKind.StatementIf);
    }
    else if (kind == CbToken.Return) {
      context.pushStateWithSubtreeStart(StateKind.StatementReturn);
    }
    else if (kind == CbToken.Returned) {
      // TODO (Carbon): Consider handling this as a modifier.
      context.pushStateWithSubtreeStart(StateKind.VarAsReturned);
    }
    else if (kind == CbToken.While) {
      context.pushState(StateKind.StatementWhile);
    }
    else if (kind == CbToken.Match) {
      context.pushStateWithSubtreeStart(StateKind.MatchIntroducer);
    }
    else if (kind == CbToken.PeriodPeriodPeriod) {
      context.pushStateWithSubtreeStart(StateKind.StatementPackExpansionFinish);
      context.addLeafNode(NodeKind.PackExpansionStart);
      context.pushState(StateKind.Statement);
    }
    else if (DECL_INTRODUCERS.contains(kind) || NodeKind.isTokenModifier(kind)) {
      context.pushState(StateKind.DeclAsRegular);
    }
    else {
      context.pushStateWithSubtreeStart(StateKind.ExprStatementFinish);
      context.pushStateForExpr(PrecedenceGroup.forExprStatement());
    }
  }

  // Handles the `;` after a keyword statement.
  private static void handleStatementKeywordFinish(@NotNull Context context, @NotNull NodeKind nodeKind) {
    Context.State state = context.popState();

    if (!context.consumeIf(CbToken.Semi)) {
      context.errorAfterPreviousToken("`" + Context.spelling(context.tokenKind(state.token())) +
                                      "` statements must end with a `;`");
      // Recover to the next semicolon if possible.
      context.skipPastLikelyEnd(state.token());
    }
    context.addNode(state, nodeKind);
  }

  static void handleStatementBreakFinish(@NotNull Context context) {
    handleStatementKeywordFinish(context, NodeKind.BreakStatement);
  }

  static void handleStatementContinueFinish(@NotNull Context context) {
    handleStatementKeywordFinish(context, NodeKind.ContinueStatement);
  }

  /**
   * The state's token is the {@code for}, and its subtree start is after it, for the ForHeader node.
   * <p>
   * IDE-specific: ForHeader contains the ForIn node, which starts at the pattern, so two markers are
   * open at once. StatementForHeaderFinish is pushed here with the ForHeader marker, below
   * StatementForHeaderIn with the ForIn marker, instead of StatementForHeaderIn pushing it.
   */
  static void handleStatementForHeader(@NotNull Context context) {
    Context.State state = context.popState();

    int openParen = context.consumeAndAddOpenParen(state.token(), NodeKind.ForHeaderStart);
    if (openParen >= 0) {
      state = state.withToken(openParen);
    }
    context.pushState(state, StateKind.StatementForHeaderFinish);
    context.pushStateWithSubtreeStart(StateKind.StatementForHeaderIn, state.token());
    context.pushStateForPattern(StateKind.Pattern, Context.PatternFlags.DEFAULT, PrecedenceGroup.forTopLevelPattern(),
                                /*subtreeStart=*/false);
  }

  /** The state's subtree start is at the pattern, for the ForIn node. */
  static void handleStatementForHeaderIn(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.positionIs(CbToken.In)) {
      context.consume();
    }
    else if (context.positionIs(CbToken.Colon)) {
      context.errorAtPosition("`:` should be replaced by `in`");
      state = state.withError();
      context.consume();
    }
    else if (!state.hasError()) {
      context.errorAfterPreviousToken("expected `in` after loop pattern");
      state = state.withError();
    }
    context.addNode(state, NodeKind.ForIn);

    // Carbon: PushState(state, StatementForHeaderFinish). It's already on the stack; pass the error on.
    if (state.hasError()) {
      context.returnErrorOnState();

      // If we had a parse error, try to skip to the closing paren rather than
      // parsing an expression.
      //
      // IDE-specific: Carbon jumps to the matched `)`. Here it may be missing, and then nothing is
      // skipped.
      int openToken = context.topState().token();
      if (context.tokenKind(openToken) == CbToken.OpenParen) {
        context.skipToNextOf(TokenSet.create(CbToken.CloseParen), openToken);
        return;
      }
    }
    context.pushStateForExpr();
  }

  static void handleStatementForHeaderFinish(@NotNull Context context) {
    Context.State state = context.popState();

    context.consumeAndAddCloseSymbol(state, NodeKind.ForHeader);
    context.pushState(StateKind.CodeBlock);
  }

  static void handleStatementForFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNode(state, NodeKind.ForStatement);
  }

  static void handleStatementIf(@NotNull Context context) {
    context.popAndDiscardState();

    context.pushStateWithSubtreeStart(StateKind.StatementIfConditionFinish);
    int ifToken = context.position();
    context.consume();
    context.pushStateWithSubtreeStart(StateKind.ParenConditionAsIf, ifToken);
  }

  static void handleStatementIfConditionFinish(@NotNull Context context) {
    Context.State state = context.popState();

    context.pushState(state, StateKind.StatementIfThenBlockFinish);
    context.pushState(StateKind.CodeBlock);
  }

  static void handleStatementIfThenBlockFinish(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.positionIs(CbToken.Else)) {
      context.addLeafNode(NodeKind.IfStatementElse);
      context.pushState(state, StateKind.StatementIfElseBlockFinish);
      // `else if` is permitted as a special case.
      context.pushState(context.positionIs(CbToken.If) ? StateKind.StatementIf : StateKind.CodeBlock);
    }
    else {
      context.addNode(state, NodeKind.IfStatement);
    }
  }

  static void handleStatementIfElseBlockFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNode(state, NodeKind.IfStatement);
  }

  /** The state's subtree start is at the {@code return}, for the ReturnStatement node. */
  static void handleStatementReturn(@NotNull Context context) {
    Context.State state = context.popState();

    context.pushState(state, StateKind.StatementReturnFinish);
    context.addLeafNode(NodeKind.ReturnStatementStart);
    if (context.positionIs(CbToken.Var)) {
      // `return var;`
      context.addLeafNode(NodeKind.ReturnVarModifier);
    }
    else if (!context.positionIs(CbToken.Semi)) {
      // `return <expression>;`
      context.pushStateForExpr();
    }
    // Otherwise `return;`.
  }

  static void handleStatementReturnFinish(@NotNull Context context) {
    handleStatementKeywordFinish(context, NodeKind.ReturnStatement);
  }

  static void handleStatementPackExpansionFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNode(state, NodeKind.PackExpansionStatement);
  }

  static void handleStatementScopeLoop(@NotNull Context context) {
    // This maintains the current state until we're at the end of the scope.
    //
    // IDE-specific: the scope also ends at the end of file, as the `}` may be missing.
    if (context.positionIs(CbToken.CloseCurlyBrace) || context.atEnd()) {
      Context.State state = context.popState();
      if (state.hasError()) {
        context.returnErrorOnState();
      }
    }
    else {
      context.pushState(StateKind.Statement);
    }
  }

  static void handleStatementWhile(@NotNull Context context) {
    context.popAndDiscardState();

    context.pushStateWithSubtreeStart(StateKind.StatementWhileConditionFinish);
    int whileToken = context.position();
    context.consume();
    context.pushStateWithSubtreeStart(StateKind.ParenConditionAsWhile, whileToken);
  }

  static void handleStatementWhileConditionFinish(@NotNull Context context) {
    Context.State state = context.popState();

    context.pushState(state, StateKind.StatementWhileBlockFinish);
    context.pushState(StateKind.CodeBlock);
  }

  static void handleStatementWhileBlockFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNode(state, NodeKind.WhileStatement);
  }
}
