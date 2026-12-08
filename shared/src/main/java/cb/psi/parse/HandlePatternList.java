package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_pattern_list.cpp: tuple patterns, struct patterns and
 * parameter lists.
 * <p>
 * Markers: a PatternListAs* state has an open marker at the opening bracket, which its finish state
 * closes around the whole list. PatternListElementCheckForDefaultValue has an open marker at the start
 * of the element, which becomes the DefaultValuePattern node if a {@code =} follows the pattern, and is
 * dropped otherwise. StructPatternFieldAfterDesignator has an open marker at the {@code .}, which
 * StructPatternDesignatedFieldFinish closes as the StructPatternDesignatedField node.
 */
final class HandlePatternList {

  private HandlePatternList() {
  }

  // Handles PatternListElementAs(Tuple|Explicit|Implicit).
  //
  // Carbon pops the state here; the struct variant sets a flag on it first, so here the caller pops it
  // and passes the flags.
  private static void handlePatternListElement(@NotNull Context context, @NotNull Context.State state,
                                               @NotNull Context.PatternFlags flags, @NotNull StateKind patternState,
                                               @NotNull StateKind finishStateKind) {
    context.pushStateForPattern(finishStateKind, flags, state.ambientPrecedence(), /*subtreeStart=*/false);
    // For patterns inside of list elements we normally check for a default value.
    // Parsing a struct designator is special case as that also is looking for a
    // required `=` sign, so we handle looking for an optional default value in
    // that state.
    if (patternState != StateKind.StructPatternFieldAfterDesignator) {
      context.pushStateForPattern(StateKind.PatternListElementCheckForDefaultValue, flags,
                                  state.ambientPrecedence(), /*subtreeStart=*/true);
    }
    // Pattern opens its own markers; StructPatternFieldAfterDesignator needs one at the `.`.
    context.pushStateForPattern(patternState, flags, state.ambientPrecedence(),
                                /*subtreeStart=*/patternState == StateKind.StructPatternFieldAfterDesignator);
  }

  static void handlePatternListElementAsTuple(@NotNull Context context) {
    Context.State state = context.popState();
    handlePatternListElement(context, state, state.pattern(), StateKind.Pattern,
                             StateKind.PatternListElementFinishAsTuple);
  }

  static void handlePatternListElementAsStruct(@NotNull Context context) {
    Context.State state = context.popState();
    IElementType kind = context.positionKind();
    if (kind == CbToken.Period) {
      handlePatternListElement(context, state, state.pattern(), StateKind.StructPatternFieldAfterDesignator,
                               StateKind.PatternListElementFinishAsStruct);
      context.pushStateWithSubtreeStart(StateKind.PeriodAsStruct);
    }
    else if (kind == CbToken.Underscore) {
      // If this ends up as part of a binding pattern, it will look like a
      // shorthand pattern such as `{_: i32}`.
      handlePatternListElement(context, state, state.pattern().withInFieldShorthandPattern(true),
                               StateKind.StructPatternUnderscore, StateKind.PatternListElementFinishAsStruct);
    }
    else {
      handlePatternListElement(context, state, state.pattern().withInFieldShorthandPattern(true), StateKind.Pattern,
                               StateKind.PatternListElementFinishAsStruct);
    }
  }

  static void handlePatternListElementAsExplicit(@NotNull Context context) {
    Context.State state = context.popState();
    handlePatternListElement(context, state, state.pattern(), StateKind.Pattern,
                             StateKind.PatternListElementFinishAsExplicit);
  }

  static void handlePatternListElementAsImplicit(@NotNull Context context) {
    Context.State state = context.popState();
    handlePatternListElement(context, state, state.pattern(), StateKind.Pattern,
                             StateKind.PatternListElementFinishAsImplicit);
  }

  static void handleStructPatternDesignatedFieldFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNode(state, NodeKind.StructPatternDesignatedField);
  }

  private static final TokenSet DESIGNATED_FIELD_RECOVERY =
    TokenSet.create(CbToken.Equal, CbToken.Comma, CbToken.CloseCurlyBrace);

  // The state's token and subtree start are at the `.`.
  static void handleStructPatternFieldAfterDesignator(@NotNull Context context) {
    Context.State state = context.popState();

    if (state.hasError()) {
      // recover from error returned when parsing designator
      context.skipToNextOf(DESIGNATED_FIELD_RECOVERY, state.token());
    }

    if (!context.positionIs(CbToken.Equal)) {
      if (!state.hasError()) {
        state = state.withError();
        context.errorAfterPreviousToken("expected `= value` after `.field`");
      }
      // Carbon: skip_to_recovery_position(/*add_invalid_parse=*/true).
      if (context.findNextOf(DESIGNATED_FIELD_RECOVERY, state.token()) != CbToken.Equal) {
        context.addInvalidParse();
      }
      context.skipToNextOf(DESIGNATED_FIELD_RECOVERY, state.token());
      // IDE-specific: Carbon's lexer guarantees the struct pattern's `}`, so it always finds a
      // recovery token. Here there may be none (an unclosed `{`, or the line ends), and the field
      // ends where it is.
      if (!context.positionIs(CbToken.Equal)) {
        context.pushState(state, StateKind.StructPatternDesignatedFieldFinish);
        return;
      }
    }

    context.consume();
    context.pushState(state, StateKind.StructPatternDesignatedFieldFinish);
    context.pushStateForPattern(StateKind.Pattern, state.pattern(), state.ambientPrecedence(), /*subtreeStart=*/false);
  }

  static void handleStructPatternUnderscore(@NotNull Context context) {
    Context.State state = context.popState();

    if (HandlePattern.isBindingPatternOperator(context.positionKind(1))) {
      context.pushStateForPattern(StateKind.BindingPattern, state.pattern(), state.ambientPrecedence(),
                                  /*subtreeStart=*/true);
      return;
    }

    assert context.positionIs(CbToken.Underscore);
    PsiBuilder.Marker underscore = context.builder().mark();
    context.consume();
    if (!context.positionIs(CbToken.CloseCurlyBrace)) {
      boolean hasError = true;
      boolean hasComma = context.positionIs(CbToken.Comma);
      IElementType tokenKind = context.positionKind();
      if (hasComma) {
        if (context.positionKind(1) == CbToken.CloseCurlyBrace) {
          // We have a trailing `,` followed by `}`, so there is no error
          hasError = false;
        }
        else {
          tokenKind = context.positionKind(1);
        }
      }
      if (hasError) {
        // IDE-specific: Carbon reports the error at the unexpected token, which is the one after the
        // `,` when there is one. Here it goes before the `,`, after the `_`: PsiBuilder can't put an
        // error at a later token, and the `,` is consumed by the list.
        String after = hasComma ? "`,` in struct pattern with `_` field" : "`_` in struct pattern";
        String unexpected = tokenKind == null ? "end of file" : "token `" + Context.spelling(tokenKind) + "`";
        context.errorAtPosition("unexpected " + unexpected + " after " + after + ", expected `}`");
        state = state.withError();
      }
    }
    underscore.done(NodeKind.PatternListUnderscoreField);
    if (state.hasError()) {
      context.returnErrorOnState();
    }
  }

  static void handlePatternListElementCheckForDefaultValue(@NotNull Context context) {
    Context.State state = context.popState();
    PsiBuilder.Marker element = state.subtreeStart();
    assert element != null;

    if (state.hasError()) {
      context.returnErrorOnState();
    }

    // Check for the optional `=` indicating a default value.
    if (!context.positionIs(CbToken.Equal)) {
      element.drop();
      return;
    }

    // Add the first virtual node surrounding the value expr node, to facilitate
    // handling in check.
    int equalsToken = context.position();
    context.addLeafNode(NodeKind.DefaultValueExprStart);
    context.pushState(state.withToken(equalsToken), StateKind.PatternListElementFinishDefaultValue);

    // Check for the underscore `_` indicating the default value is unspecified.
    if (context.positionIs(CbToken.Underscore)) {
      context.addLeafNode(NodeKind.DefaultValueUnspecified);
      return;
    }

    context.pushStateForExpr(state.ambientPrecedence());
  }

  static void handlePatternListElementFinishDefaultValue(@NotNull Context context) {
    Context.State state = context.popState();

    // Propagate any expr parsing errors upwards to initiate error recovery
    // at the pattern list level.
    if (state.hasError()) {
      context.returnErrorOnState();
    }

    context.addNode(state, NodeKind.DefaultValuePattern);
  }

  // Handles PatternListElementFinishAs(Tuple|Struct|Explicit|Implicit).
  private static void handlePatternListElementFinish(@NotNull Context context, @NotNull IElementType closeToken,
                                                     @NotNull StateKind paramStateKind) {
    Context.State state = context.popState();

    if (state.hasError()) {
      context.returnErrorOnState();
    }

    // The parent is the list's finish state, whose token is the opening bracket.
    Context.ListTokenKind listTokenKind = context.consumeListToken(NodeKind.PatternListComma, closeToken,
                                                                   state.hasError(), context.topState().token());

    // If we have a comma, the parent is now a tuple pattern not a parenthesized
    // pattern.
    if (listTokenKind != Context.ListTokenKind.Close && paramStateKind == StateKind.PatternListElementAsTuple) {
      Context.State parentState = context.popState();
      assert parentState.kind() == StateKind.PatternListFinishAsTuple ||
             parentState.kind() == StateKind.PatternListFinishAsParen;
      context.pushState(parentState, StateKind.PatternListFinishAsTuple);
    }

    if (listTokenKind == Context.ListTokenKind.Comma) {
      context.pushStateForPattern(paramStateKind, state.pattern().withInFieldShorthandPattern(false),
                                  state.ambientPrecedence(), /*subtreeStart=*/false);
    }
  }

  static void handlePatternListElementFinishAsTuple(@NotNull Context context) {
    handlePatternListElementFinish(context, CbToken.CloseParen, StateKind.PatternListElementAsTuple);
  }

  static void handlePatternListElementFinishAsStruct(@NotNull Context context) {
    handlePatternListElementFinish(context, CbToken.CloseCurlyBrace, StateKind.PatternListElementAsStruct);
  }

  static void handlePatternListElementFinishAsExplicit(@NotNull Context context) {
    handlePatternListElementFinish(context, CbToken.CloseParen, StateKind.PatternListElementAsExplicit);
  }

  static void handlePatternListElementFinishAsImplicit(@NotNull Context context) {
    handlePatternListElementFinish(context, CbToken.CloseSquareBracket, StateKind.PatternListElementAsImplicit);
  }

  // Handles PatternListAs(Tuple|Struct|Explicit|Implicit).
  //
  // The state's token and subtree start are at the opening bracket.
  private static void handlePatternList(@NotNull Context context, @NotNull NodeKind nodeKind,
                                        @NotNull IElementType openTokenKind, @NotNull IElementType closeTokenKind,
                                        @NotNull StateKind paramState, @NotNull StateKind finishStateEmpty,
                                        @NotNull StateKind finishStateNonempty) {
    Context.State state = context.popState();

    if (state.inFieldShorthandPattern()) {
      if (nodeKind == NodeKind.TuplePatternStart) {
        context.errorAtPosition("tuple pattern in shorthand struct pattern field; use `.field = (...)` instead");
        context.returnErrorOnState();
      }
      else if (nodeKind == NodeKind.StructPatternStart) {
        context.errorAtPosition("struct pattern in shorthand struct pattern field; use `.field = {...}` instead");
        context.returnErrorOnState();
      }
    }

    assert context.positionIs(openTokenKind);
    // Carbon pushes the finish state before adding the opening bracket's node; the order doesn't
    // matter here, as the finish state's marker is already open before the bracket.
    PsiBuilder.Marker open = context.builder().mark();
    context.consume();
    open.done(nodeKind);
    boolean empty = context.positionIs(closeTokenKind);
    context.pushState(state, empty ? finishStateEmpty : finishStateNonempty);
    if (!empty) {
      context.pushStateForPattern(paramState, state.pattern(), PrecedenceGroup.forTopLevelExpr(), /*subtreeStart=*/false);
    }
  }

  static void handlePatternListAsTuple(@NotNull Context context) {
    // If the list is nonempty, use PatternListFinishAsParen as the parent. This
    // will be replaced by PatternListFinishAsTuple if we see a comma.
    handlePatternList(context, NodeKind.TuplePatternStart, CbToken.OpenParen, CbToken.CloseParen,
                      StateKind.PatternListElementAsTuple, StateKind.PatternListFinishAsTuple,
                      StateKind.PatternListFinishAsParen);
  }

  static void handlePatternListAsStruct(@NotNull Context context) {
    handlePatternList(context, NodeKind.StructPatternStart, CbToken.OpenCurlyBrace, CbToken.CloseCurlyBrace,
                      StateKind.PatternListElementAsStruct, StateKind.PatternListFinishAsStruct,
                      StateKind.PatternListFinishAsStruct);
  }

  static void handlePatternListAsExplicit(@NotNull Context context) {
    handlePatternList(context, NodeKind.ExplicitParamListStart, CbToken.OpenParen, CbToken.CloseParen,
                      StateKind.PatternListElementAsExplicit, StateKind.PatternListFinishAsExplicit,
                      StateKind.PatternListFinishAsExplicit);
  }

  static void handlePatternListAsImplicit(@NotNull Context context) {
    handlePatternList(context, NodeKind.ImplicitParamListStart, CbToken.OpenSquareBracket, CbToken.CloseSquareBracket,
                      StateKind.PatternListElementAsImplicit, StateKind.PatternListFinishAsImplicit,
                      StateKind.PatternListFinishAsImplicit);
  }

  // Handles PatternListFinishAs(Paren|Tuple|Struct|Explicit|Implicit).
  //
  // IDE-specific: Carbon consumes the closing bracket unconditionally; here it may be missing.
  private static void handlePatternListFinish(@NotNull Context context, @NotNull NodeKind nodeKind,
                                              @NotNull IElementType tokenKind) {
    Context.State state = context.popState();

    context.consumeListClose(state, tokenKind);
    context.addNode(state, nodeKind);
  }

  static void handlePatternListFinishAsParen(@NotNull Context context) {
    handlePatternListFinish(context, NodeKind.ParenPattern, CbToken.CloseParen);
  }

  static void handlePatternListFinishAsTuple(@NotNull Context context) {
    handlePatternListFinish(context, NodeKind.TuplePattern, CbToken.CloseParen);
  }

  static void handlePatternListFinishAsStruct(@NotNull Context context) {
    handlePatternListFinish(context, NodeKind.StructPattern, CbToken.CloseCurlyBrace);
  }

  static void handlePatternListFinishAsExplicit(@NotNull Context context) {
    handlePatternListFinish(context, NodeKind.ExplicitParamList, CbToken.CloseParen);
  }

  static void handlePatternListFinishAsImplicit(@NotNull Context context) {
    handlePatternListFinish(context, NodeKind.ImplicitParamList, CbToken.CloseSquareBracket);
  }
}
