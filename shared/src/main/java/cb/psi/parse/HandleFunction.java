package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_function.cpp: function declarations and definitions.
 * <p>
 * Not ported yet: the statements of a body, which {@link Unported#handleUnportedStatementScope} skips;
 * and Carbon's tracking of deferred definitions, which only serves its semantic checks.
 * <p>
 * Markers: the declaration's marker, opened before its modifiers, travels in the state's subtree
 * start. A definition closes it as the FunctionDefinitionStart (or FunctionTerseDefinitionStart,
 * BuiltinFunctionDefinitionStart) node, then {@code precede()}s it with the marker for the whole
 * definition, as {@link HandleDeclDefinition} does for classes.
 */
final class HandleFunction {

  private HandleFunction() {
  }

  static void handleFunctionIntroducer(@NotNull Context context) {
    Context.State state = context.popState();

    context.pushState(state, StateKind.FunctionAfterParams);
    context.pushState(StateKind.DeclNameAndParams, state.token());
  }

  static void handleFunctionAfterParams(@NotNull Context context) {
    Context.State state = context.popState();

    // Regardless of whether there's a return type, we'll finish the signature.
    context.pushState(state, StateKind.FunctionSignatureFinish);

    // If there is a return type, parse the expression before adding the return
    // type node.
    if (context.positionIs(CbToken.MinusGreater)) {
      context.pushStateWithSubtreeStart(StateKind.FunctionReturnTypeFinish);
      context.consume();
      context.pushState(StateKind.ReturnTypeOrFormExpr);
    }
    else if (context.positionIs(CbToken.MinusGreaterQuestion)) {
      context.pushStateWithSubtreeStart(StateKind.FunctionReturnFormFinish);
      context.consume();
      context.pushStateForExpr(PrecedenceGroup.forType());
    }
  }

  static void handleReturnTypeOrFormExpr(@NotNull Context context) {
    context.popState();

    // `-> val T`, `-> ref T`, and `-> var T` specify a primitive return form.
    if (context.positionIs(CbToken.Val) ||
        context.positionIs(CbToken.Ref) ||
        context.positionIs(CbToken.Var)) {
      context.pushStateWithSubtreeStart(StateKind.PrimitiveFormFinish);
      context.consume();
    }
    context.pushStateForExpr(PrecedenceGroup.forType());
  }

  static void handleFunctionReturnTypeFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNode(state, NodeKind.ReturnType);
  }

  static void handleFunctionReturnFormFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNode(state, NodeKind.ReturnForm);
  }

  static void handleFunctionSignatureFinish(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.positionIs(CbToken.Semi)) {
      context.consume();
      context.addNode(state, NodeKind.FunctionDecl);
    }
    else if (context.positionIs(CbToken.OpenCurlyBrace)) {
      context.consume();
      // Any error is recorded on the FunctionDefinitionStart.
      state = addDefinitionStart(context, state, NodeKind.FunctionDefinitionStart).withHasError(false);
      context.pushState(state, StateKind.FunctionDefinitionFinish);
      context.pushState(StateKind.StatementScopeLoop);
    }
    else if (context.positionIs(CbToken.EqualGreater)) {
      context.consume();
      // Any error is recorded on the FunctionTerseDefinitionStart.
      state = addDefinitionStart(context, state, NodeKind.FunctionTerseDefinitionStart).withHasError(false);
      context.pushState(state, StateKind.FunctionTerseBodyFinish);
      context.pushStateForExpr(PrecedenceGroup.forTopLevelExpr());
    }
    else if (context.positionIs(CbToken.Equal)) {
      context.consume();
      state = addDefinitionStart(context, state, NodeKind.BuiltinFunctionDefinitionStart);
      if (CbToken.STRINGS.contains(context.positionKind())) {
        context.addLeafNode(NodeKind.BuiltinName);
      }
      else {
        context.errorAfterPreviousToken("expected builtin function name after `=`");
        state = state.withError();
      }
      boolean semi = context.consumeIf(CbToken.Semi);
      if (!semi && !state.hasError()) {
        context.diagnoseExpectedDeclSemi(context.tokenKind(state.token()));
        state = state.withError();
      }
      if (state.hasError()) {
        context.recoverFromDeclError(state, NodeKind.BuiltinFunctionDefinition, /*skipPastLikelyEnd=*/true);
      }
      else {
        context.addNode(state, NodeKind.BuiltinFunctionDefinition);
      }
    }
    else {
      if (!state.hasError()) {
        context.diagnoseExpectedDeclSemiOrDefinition(CbToken.Fn);
      }
      // Only need to skip if we've not already found a new line.
      boolean skipPastLikelyEnd = context.positionOnLineOf(state.token());
      context.recoverFromDeclError(state, NodeKind.FunctionDecl, skipPastLikelyEnd);
    }
  }

  /**
   * Closes the declaration's marker as the start node of a definition, after its last token, and
   * returns the state with a marker for the whole definition.
   */
  private static @NotNull Context.State addDefinitionStart(@NotNull Context context, @NotNull Context.State state,
                                                           @NotNull NodeKind startKind) {
    context.addNode(state, startKind);
    PsiBuilder.Marker start = state.subtreeStart();
    assert start != null;
    return state.withSubtreeStart(start.precede());
  }

  // IDE-specific: Carbon consumes the `}` unconditionally, as its lexer pairs brackets. Here the body
  // may end at the end of file, while it's being typed.
  static void handleFunctionDefinitionFinish(@NotNull Context context) {
    Context.State state = context.popState();
    if (!context.consumeIf(CbToken.CloseCurlyBrace)) {
      context.errorAfterPreviousToken("expected `}`");
    }
    context.addNode(state, NodeKind.FunctionDefinition);
  }

  static void handleFunctionTerseBodyFinish(@NotNull Context context) {
    Context.State state = context.popState();

    boolean semi = context.consumeIf(CbToken.Semi);
    if (!semi && !state.hasError()) {
      context.diagnoseExpectedDeclSemi(CbToken.Fn);
    }
    context.addNode(state, NodeKind.FunctionTerseDefinition);
  }
}
