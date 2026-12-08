package cb.psi.parse;

import cb.psi.CbToken;
import cb.psi.parse.PrecedenceGroup.OperatorPriority;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Port of carbon-lang/toolchain/parse/handle_expr.cpp.
 * <p>
 * An expression is parsed by two nested loops, each a state which pushes itself back while the
 * expression continues:
 * <ul>
 *   <li>ExprInPostfix parses a primary expression, such as a name or a literal, and continues as
 *   ExprInPostfixLoop, which handles what may follow it: {@code .name}, {@code ->name}, calls and
 *   indexing.</li>
 *   <li>ExprLoop, below it on the stack, handles the operators which may follow the postfix
 *   expression. For an infix operator, it pushes an ExprLoopForXxx state, and an Expr for the right
 *   operand with the operator's precedence as the ambient precedence: an operator with a lower
 *   precedence ends the operand, and the loop continues with the whole operator expression as its
 *   left operand. A prefix operator is handled by HandleExpr in the same way.</li>
 * </ul>
 * The loop states keep an open marker at the start of the expression, which the next node closes
 * around the nodes added so far: see {@link Context#wrapPrecedingNodes}.
 * <p>
 * The primary expressions with their own states are in HandleArrayExpr, HandleFormLiteral,
 * HandleTypeofExpr, HandleLambda, HandleParenExpr and HandleBraceExpr.
 */
final class HandleExpr {

  private HandleExpr() {
  }

  /** Carbon's Lex::TokenKind::is_keyword(). */
  private static final TokenSet KEYWORDS = TokenSet.create(CbToken.KEYWORDS);

  /** Carbon: DiagnoseStatementOperatorAsSubExpr. */
  private static void diagnoseStatementOperatorAsSubExpr(@NotNull Context context) {
    context.errorAtPosition("operator `" + Context.spelling(context.positionKind()) +
                            "` can only be used as a complete statement");
  }

  static void handleExpr(@NotNull Context context) {
    Context.State state = context.popState();

    // Check for a prefix operator.
    PrecedenceGroup operatorPrecedence = PrecedenceGroup.forLeading(context.positionKind());
    if (operatorPrecedence != null) {
      Context.TokenDiagnostic fixityDiagnostic = null;
      if (PrecedenceGroup.getPriority(state.ambientPrecedence(), operatorPrecedence) != OperatorPriority.RightFirst) {
        // The precedence rules don't permit this prefix operator in this
        // context. Diagnose this, but carry on and parse it anyway.
        if (PrecedenceGroup.getPriority(PrecedenceGroup.forTopLevelExpr(), operatorPrecedence) == OperatorPriority.RightFirst) {
          context.errorAtPosition("parentheses are required around this unary `" +
                                  Context.spelling(context.positionKind()) + "` operator");
        }
        else {
          // This operator wouldn't be allowed even if parenthesized.
          diagnoseStatementOperatorAsSubExpr(context);
        }
      }
      else {
        // Check that this operator follows the proper whitespace rules.
        fixityDiagnostic = context.diagnoseOperatorFixity(Context.OperatorFixity.Prefix);
      }

      if (context.positionIs(CbToken.If)) {
        // Both get a marker before the `if`: IfExprFinish's, opened first, is the outer one.
        context.pushStateWithSubtreeStart(StateKind.IfExprFinish);
        context.pushStateWithSubtreeStart(StateKind.IfExprFinishCondition);
      }
      else {
        context.pushStateForExprLoop(StateKind.ExprLoopForPrefixOperator, state.ambientPrecedence(), operatorPrecedence);
      }

      context.consume(fixityDiagnostic);
      context.pushStateForExpr(operatorPrecedence);
    }
    else {
      context.pushStateForExprLoop(StateKind.ExprLoop, state.ambientPrecedence(), PrecedenceGroup.forPostfixExpr());
      context.pushStateWithSubtreeStart(StateKind.ExprInPostfix);
    }
  }

  static void handleExprInPostfix(@NotNull Context context) {
    Context.State state = context.popState();

    // Continue to the loop state.
    state = state.withKind(StateKind.ExprInPostfixLoop);

    // Parses a primary expression, which is either a terminal portion of an
    // expression tree, such as an identifier or literal, or a parenthesized
    // expression.
    IElementType tokenKind = context.positionKind();
    NodeKind leafKind = primaryLeafKind(context);
    if (leafKind != null) {
      // Carbon: the cases for the identifier, the literals, `Core`, `Cpp`, `self` and `Self`.
      context.addLeafNode(leafKind);
      context.pushState(state);
      return;
    }

    if (tokenKind == CbToken.Package) {
      context.addLeafNode(NodeKind.PackageExpr);
      if (!context.positionIs(CbToken.Period)) {
        context.errorAfterPreviousToken("expected `.` after `package` expression");
        state = state.withError();
      }
      context.pushState(state);
      return;
    }

    if (tokenKind == CbToken.Period) {
      state = handleDesignator(context, state);
      context.pushState(state);
      return;
    }

    if (tokenKind == CbToken.OpenCurlyBrace) {
      context.pushState(state);
      context.pushState(StateKind.BraceExpr);
      return;
    }

    if (tokenKind == CbToken.OpenParen) {
      context.pushState(state);
      context.pushState(StateKind.ParenExpr);
      return;
    }

    // IDE-specific: `fn` is a lambda only if it continues the line of the token before it. While
    // typing, a `fn` which starts a new line is more likely to start the next declaration, and is a
    // missing expression below.
    if (tokenKind == CbToken.Fn && context.positionContinues(context.previousToken())) {
      context.pushState(state);
      context.pushStateWithSubtreeStart(StateKind.LambdaIntroducer);
      return;
    }

    // These states add their node around the whole expression, so they're pushed with a marker before
    // the keyword.
    if (tokenKind == CbToken.Array) {
      context.pushState(state);
      context.pushStateWithSubtreeStart(StateKind.ArrayExpr);
      return;
    }
    if (tokenKind == CbToken.Form) {
      context.pushState(state);
      context.pushStateWithSubtreeStart(StateKind.FormLiteral);
      return;
    }
    if (tokenKind == CbToken.TypeOf) {
      context.pushState(state);
      context.pushStateWithSubtreeStart(StateKind.TypeOfExpr);
      return;
    }

    // Carbon: the `default` case. Carbon diagnoses it unless the lexer already did (an Error token).
    boolean inPattern = context.stateKindFromTop(0) == StateKind.ExprLoop &&
                        context.stateKindFromTop(1) == StateKind.ExprPattern;
    // The missing expression goes after the token before it, unless it
    // starts a statement. Then the token before it ends another statement,
    // and the statement starts at the token found in the expression's
    // place.
    boolean startsStatement = context.stateKindFromTop(0) == StateKind.ExprLoop &&
                              context.stateKindFromTop(1) == StateKind.ExprStatementFinish;
    String message = inPattern ? "expected pattern" : "expected expression";
    if (startsStatement) {
      context.errorAtPosition(message);
    }
    else {
      context.errorAfterPreviousToken(message);
    }

    // Add a node to keep the parse tree balanced.
    context.addInvalidParse();
    context.returnErrorOnState();
    context.dropSubtreeStart(state);
  }

  /**
   * The node kind of a primary expression which is a single token, or null if the current token
   * isn't one.
   * <p>
   * IDE-specific: our lexer has a few token kinds where Carbon's has a different set:
   * <ul>
   *   <li>Number is Carbon's IntLiteral or RealLiteral: a real literal has a radix point.</li>
   *   <li>NumericTypeLiteral is IntTypeLiteral, UnsignedIntTypeLiteral or FloatTypeLiteral, by its
   *   first letter.</li>
   *   <li>Raw identifiers and raw string and char literals have their own kinds.</li>
   * </ul>
   */
  private static @Nullable NodeKind primaryLeafKind(@NotNull Context context) {
    IElementType kind = context.positionKind();
    if (CbToken.IDENTIFIERS.contains(kind)) return NodeKind.IdentifierNameExpr;
    if (CbToken.STRINGS.contains(kind)) return NodeKind.StringLiteral;
    if (CbToken.CHARS.contains(kind)) return NodeKind.CharLiteral;
    if (kind == CbToken.Number) {
      return context.builder().getTokenText().indexOf('.') >= 0 ? NodeKind.RealLiteral : NodeKind.IntLiteral;
    }
    if (kind == CbToken.NumericTypeLiteral) {
      return switch (context.builder().getTokenText().charAt(0)) {
        case 'u' -> NodeKind.UnsignedIntTypeLiteral;
        case 'f' -> NodeKind.FloatTypeLiteral;
        default -> NodeKind.IntTypeLiteral;
      };
    }
    if (kind == CbToken.False) return NodeKind.BoolLiteralFalse;
    if (kind == CbToken.True) return NodeKind.BoolLiteralTrue;
    if (kind == CbToken.DollarIntLiteral) return NodeKind.PositionalParamExpr;
    if (kind == CbToken.Bool) return NodeKind.BoolTypeLiteral;
    if (kind == CbToken.Char) return NodeKind.CharTypeLiteral;
    if (kind == CbToken.Str) return NodeKind.StringTypeLiteral;
    if (kind == CbToken.Type) return NodeKind.TypeTypeLiteral;
    if (kind == CbToken.Auto) return NodeKind.AutoTypeLiteral;
    if (kind == CbToken.Core) return NodeKind.CoreNameExpr;
    if (kind == CbToken.Cpp) return NodeKind.CppNameExpr;
    if (kind == CbToken.SelfValueIdentifier) return NodeKind.SelfValueNameExpr;
    if (kind == CbToken.SelfTypeIdentifier) return NodeKind.SelfTypeNameExpr;
    return null;
  }

  /**
   * Parses a designator, {@code .Member} or {@code .Self}, as a primary expression. Returns the
   * state, with an error if there was one. Carbon: the {@code Period} case of HandleExprInPostfix.
   */
  private static @NotNull Context.State handleDesignator(@NotNull Context context, @NotNull Context.State state) {
    // For periods, we look at the next token to form a designator like
    // `.Member` or `.Self`.
    PsiBuilder.Marker designator = context.builder().mark();
    int period = context.position();
    context.consume();
    if (CbToken.IDENTIFIERS.contains(context.positionKind())) {
      // OK, `.` identifier.
      context.addLeafNode(NodeKind.IdentifierNameNotBeforeSignature);
    }
    else if (context.positionIs(CbToken.SelfTypeIdentifier)) {
      // OK, `.Self`.
      context.addLeafNode(NodeKind.SelfTypeName);
    }
    else {
      // A keyword after the `.` was most likely meant as the name, and is
      // what the message is about. Otherwise the name is missing, and goes
      // after the `.`.
      //
      // IDE-specific: the keyword must also continue the line of the `.`. A keyword starting the next
      // line more likely starts the next declaration.
      boolean recoverAsRaw = KEYWORDS.contains(context.positionKind()) && context.positionContinues(period);
      String message = "expected identifier or `Self` after `.`" +
                       (recoverAsRaw ? "; prefix reserved word with `r#` to form a valid identifier" : "");
      // Only consume if it is a number or word.
      if (recoverAsRaw) {
        context.addLeafNodeWithError(NodeKind.IdentifierNameNotBeforeSignature, message);
      }
      else if (context.positionIs(CbToken.Number)) {
        context.errorAfterPreviousToken(message);
        context.addLeafNode(NodeKind.InvalidParse);
      }
      else {
        context.errorAfterPreviousToken(message);
        context.addInvalidParse();
        // Indicate the error to the parent state so that it can avoid
        // producing more errors. We only do this on this path where we don't
        // consume the token after the period, where we expect further errors
        // since we likely haven't recovered.
        context.returnErrorOnState();
      }
      state = state.withError();
    }
    designator.done(NodeKind.DesignatorExpr);
    return state;
  }

  static void handleExprInPostfixLoop(@NotNull Context context) {
    // This is a cyclic state that repeats, so this state is typically pushed back
    // on.
    Context.State state = context.popState().withToken(context.position());
    IElementType kind = context.positionKind();
    if (kind == CbToken.Period) {
      context.pushState(context.wrapPrecedingNodes(state));
      context.pushState(state, StateKind.PeriodAsExpr);
      return;
    }

    if (kind == CbToken.MinusGreater) {
      context.pushState(context.wrapPrecedingNodes(state));
      context.pushState(state, StateKind.ArrowExpr);
      return;
    }
    if (kind == CbToken.OpenParen) {
      context.pushState(context.wrapPrecedingNodes(state));
      context.pushState(state, StateKind.CallExpr);
      return;
    }
    if (kind == CbToken.OpenSquareBracket) {
      context.pushState(context.wrapPrecedingNodes(state));
      context.pushState(state, StateKind.IndexExpr);
      return;
    }

    if (state.hasError()) {
      context.returnErrorOnState();
    }
    context.dropSubtreeStart(state);
  }

  static void handleExprLoop(@NotNull Context context) {
    Context.State state = context.popState();

    IElementType operatorKind = context.positionKind();
    PrecedenceGroup.Trailing trailingOperator =
      PrecedenceGroup.forTrailing(operatorKind, context.isTrailingOperatorInfix());

    if (trailingOperator == null) {
      // TODO (Carbon): Generalize this to handle a sequence of operator modifiers once we
      // have more than one.
      if (context.positionIs(CbToken.Unsafe)) {
        operatorKind = context.positionKind(1);
        trailingOperator = PrecedenceGroup.forTrailing(operatorKind, context.isTrailingOperatorInfix());
      }

      if (trailingOperator == null) {
        endExprLoop(context, state);
        return;
      }
    }

    PrecedenceGroup operatorPrecedence = trailingOperator.level();
    boolean isBinary = trailingOperator.isBinary();

    // TODO (Carbon): If this operator is ambiguous with either the ambient precedence
    // or the LHS precedence, and there's a variant with a different fixity
    // that would work, use that one instead for error recovery.
    if (PrecedenceGroup.getPriority(state.ambientPrecedence(), operatorPrecedence) != OperatorPriority.RightFirst) {
      // The precedence rules don't permit this operator in this context. Try
      // again in the enclosing expression context.
      endExprLoop(context, state);
      return;
    }

    Context.TokenDiagnostic fixityDiagnostic = null;
    if (PrecedenceGroup.getPriority(state.lhsPrecedence(), operatorPrecedence) != OperatorPriority.LeftFirst) {
      // Either the LHS operator and this operator are ambiguous, or the
      // LHS operator is a unary operator that can't be nested within
      // this operator. Either way, parentheses are required.
      if (PrecedenceGroup.getPriority(PrecedenceGroup.forTopLevelExpr(), operatorPrecedence) == OperatorPriority.RightFirst) {
        context.errorAtPosition("parentheses are required to disambiguate operator precedence");
      }
      else {
        // This operator wouldn't be allowed even if parenthesized.
        diagnoseStatementOperatorAsSubExpr(context);
      }
      state = state.withError();
    }
    else {
      fixityDiagnostic = context.diagnoseOperatorFixity(isBinary ? Context.OperatorFixity.Infix
                                                                 : Context.OperatorFixity.Postfix);
    }

    // For operator modifiers, wrap the first operand in the modifier.
    if (context.positionIs(CbToken.Unsafe)) {
      if (context.positionKind(1) == CbToken.As) {
        Context.State next = context.wrapPrecedingNodes(state);
        context.consume();
        context.addNode(state, NodeKind.UnsafeModifier);
        state = next;
      }
      else {
        context.errorAtPosition("`" + Context.spelling(context.positionKind()) + "` not allowed on operator `" +
                                Context.spelling(context.positionKind(1)) + "`");
        context.consume();
        state = state.withError();
      }
    }

    // `where` also needs a virtual parse tree node, and parses its right
    // argument in a mode where it can handle requirement operators like
    // `impls` and `=`.
    //
    // IDE-specific: as for `and` and `or` below, the WhereOperand node is closed before the `where`,
    // so it contains only the operand. The WhereFinish state replaces this loop state: the expression
    // ends after the requirements.
    if (operatorKind == CbToken.Where) {
      Context.State next = context.wrapPrecedingNodes(state);
      context.addNode(state, NodeKind.WhereOperand);
      int operatorToken = context.position();
      context.consume(fixityDiagnostic);
      context.pushState(next.withToken(operatorToken).withLhsPrecedence(operatorPrecedence), StateKind.WhereFinish);
      context.pushStateWithSubtreeStart(StateKind.RequirementBegin);
      return;
    }

    if (isBinary) {
      // For `and` and `or`, wrap the first operand in a virtual parse tree
      // node so that checking can insert control flow here.
      //
      // IDE-specific: Carbon adds the operand node after consuming the operator, with the operator as
      // its token. Here the node is closed before the operator, so it contains only the operand.
      StateKind kind = StateKind.ExprLoopForInfixOperator;
      if (operatorKind == CbToken.And || operatorKind == CbToken.Or) {
        Context.State next = context.wrapPrecedingNodes(state);
        boolean isAnd = operatorKind == CbToken.And;
        context.addNode(state, isAnd ? NodeKind.ShortCircuitOperandAnd : NodeKind.ShortCircuitOperandOr);
        state = next;
        kind = isAnd ? StateKind.ExprLoopForShortCircuitOperatorAsAnd : StateKind.ExprLoopForShortCircuitOperatorAsOr;
      }

      int operatorToken = context.position();
      context.consume(fixityDiagnostic);
      state = state.withToken(operatorToken).withLhsPrecedence(operatorPrecedence);

      context.pushState(state, kind);
      context.pushStateForExpr(operatorPrecedence);
    }
    else {
      int operatorToken = context.position();
      context.consume(fixityDiagnostic);
      state = state.withToken(operatorToken).withLhsPrecedence(operatorPrecedence);

      Context.State next = context.wrapPrecedingNodes(state);
      context.addNode(state, NodeKind.postfixOperator(operatorKind));
      context.pushState(next.withHasError(false));
    }
  }

  /**
   * Ends an expression loop: the expression doesn't continue. Carbon returns without pushing the
   * state again.
   */
  private static void endExprLoop(@NotNull Context context, @NotNull Context.State state) {
    if (state.hasError()) {
      context.returnErrorOnState();
    }
    context.dropSubtreeStart(state);
  }

  /**
   * Adds the operator node around the expression since the state's subtree start, then goes back to
   * ExprLoop with a marker preceding the node. Carbon: HandleExprLoopForOperator.
   */
  private static void handleExprLoopForOperator(@NotNull Context context, @NotNull Context.State state,
                                                @NotNull NodeKind nodeKind) {
    Context.State next = context.wrapPrecedingNodes(state);
    context.addNode(state, nodeKind);
    context.pushState(next.withHasError(false), StateKind.ExprLoop);
  }

  static void handleExprLoopForInfixOperator(@NotNull Context context) {
    Context.State state = context.popState();
    handleExprLoopForOperator(context, state, NodeKind.infixOperator(context.tokenKind(state.token())));
  }

  static void handleExprLoopForPrefixOperator(@NotNull Context context) {
    Context.State state = context.popState();
    handleExprLoopForOperator(context, state, NodeKind.prefixOperator(context.tokenKind(state.token())));
  }

  static void handleExprLoopForShortCircuitOperatorAsAnd(@NotNull Context context) {
    Context.State state = context.popState();
    handleExprLoopForOperator(context, state, NodeKind.ShortCircuitOperatorAnd);
  }

  static void handleExprLoopForShortCircuitOperatorAsOr(@NotNull Context context) {
    Context.State state = context.popState();
    handleExprLoopForOperator(context, state, NodeKind.ShortCircuitOperatorOr);
  }

  /** The state's subtree start is at the start of the statement, for the ExprStatement node. */
  static void handleExprStatementFinish(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.consumeIf(CbToken.Semi)) {
      context.addNode(state, NodeKind.ExprStatement);
      return;
    }

    if (!state.hasError()) {
      context.errorAfterPreviousToken("expected `;` after expression statement");
    }

    context.skipPastLikelyEnd(state.token());
    context.addNode(state, NodeKind.ExprStatement);
  }
}
