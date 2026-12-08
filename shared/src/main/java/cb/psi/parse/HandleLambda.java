package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_lambda.cpp: lambdas, {@code fn [T: type](x: T) -> T => x}
 * and {@code fn (x: i32) { ... }}.
 * <p>
 * Markers: the LambdaIntroducer state is pushed with an open marker before the {@code fn}. As for a
 * function definition, it becomes the LambdaDefinitionStart (or LambdaTerseDefinitionStart) node,
 * and {@code precede()} opens the marker for the Lambda (or LambdaTerseDefinition) node.
 */
final class HandleLambda {

  private HandleLambda() {
  }

  static void handleLambdaIntroducer(@NotNull Context context) {
    Context.State state = context.popState();
    context.addLeafNode(NodeKind.LambdaIntroducer);
    context.pushState(state, StateKind.LambdaAfterIntroducer);
  }

  static void handleLambdaAfterIntroducer(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.positionIs(CbToken.OpenSquareBracket)) {
      context.pushState(state, StateKind.LambdaAfterImplicitParams);
      pushParamList(context, StateKind.PatternListAsImplicit, Context.BindingContext.DeducedParam);
    }
    else if (context.positionIs(CbToken.OpenParen)) {
      context.pushState(state, StateKind.LambdaAfterParams);
      pushParamList(context, StateKind.PatternListAsExplicit, Context.BindingContext.ExplicitParam);
    }
    else {
      // No implicit or explicit params.
      context.pushState(state, StateKind.LambdaAfterParams);
    }
  }

  static void handleLambdaAfterImplicitParams(@NotNull Context context) {
    Context.State state = context.popState();

    context.pushState(state, StateKind.LambdaAfterParams);
    if (context.positionIs(CbToken.OpenParen)) {
      pushParamList(context, StateKind.PatternListAsExplicit, Context.BindingContext.ExplicitParam);
    }
    // Otherwise no explicit params after implicit params.
  }

  /** A parameter list's state has an open marker at its opening bracket. */
  private static void pushParamList(@NotNull Context context, @NotNull StateKind kind,
                                    @NotNull Context.BindingContext bindingContext) {
    context.pushStateForPattern(kind, Context.PatternFlags.DEFAULT.withBindingContext(bindingContext),
                                PrecedenceGroup.forTopLevelExpr(), /*subtreeStart=*/true);
  }

  private static void parseLambdaBody(@NotNull Context context, @NotNull Context.State state, boolean hasReturnType) {
    PsiBuilder.Marker start = state.subtreeStart();
    assert start != null;

    if (context.positionIs(CbToken.EqualGreater)) {
      // Terse body `=> expr`
      context.consume();
      context.addNode(state, NodeKind.LambdaTerseDefinitionStart);
      context.pushState(state.withHasError(false).withSubtreeStart(start.precede()), StateKind.LambdaTerseBodyFinish);
      context.pushStateForExpr(PrecedenceGroup.forTopLevelExpr());
    }
    else if (context.positionIs(CbToken.OpenCurlyBrace)) {
      // Block body `{ ... }`
      context.consume();
      context.addNode(state, NodeKind.LambdaDefinitionStart);
      context.pushState(state.withHasError(false).withSubtreeStart(start.precede()), StateKind.LambdaBodyFinish);
      context.pushState(StateKind.StatementScopeLoop);
    }
    else {
      context.errorAfterPreviousToken(hasReturnType ? "expected `{` after return type" : "expected `->`, `=>`, or `{`");
      // Bundle everything into a complete lambda node for error recovery --
      // otherwise the orphaned `LambdaIntroducer` would be left where an
      // expression is required, for example in `(fn)`.
      context.addNode(state, NodeKind.LambdaDefinitionStart);
      start.precede().done(NodeKind.Lambda);
    }
  }

  static void handleLambdaAfterParams(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.positionIs(CbToken.MinusGreater)) {
      // Has return type.
      context.pushState(state, StateKind.LambdaBody);
      context.pushStateWithSubtreeStart(StateKind.FunctionReturnTypeFinish);
      context.consume();
      context.pushState(StateKind.ReturnTypeOrFormExpr);
    }
    else if (context.positionIs(CbToken.MinusGreaterQuestion)) {
      // Has return form.
      context.pushState(state, StateKind.LambdaBody);
      context.pushStateWithSubtreeStart(StateKind.FunctionReturnFormFinish);
      context.consume();
      context.pushStateForExpr(PrecedenceGroup.forType());
    }
    else {
      parseLambdaBody(context, state, /*hasReturnType=*/false);
    }
  }

  static void handleLambdaBody(@NotNull Context context) {
    Context.State state = context.popState();
    parseLambdaBody(context, state, /*hasReturnType=*/true);
  }

  // IDE-specific: Carbon consumes the `}` unconditionally; here it may be missing at the end of file.
  static void handleLambdaBodyFinish(@NotNull Context context) {
    Context.State state = context.popState();
    if (!context.consumeIf(CbToken.CloseCurlyBrace)) {
      context.errorAfterPreviousToken("expected `}`");
    }
    context.addNode(state, NodeKind.Lambda);
  }

  static void handleLambdaTerseBodyFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNode(state, NodeKind.LambdaTerseDefinition);
  }
}
