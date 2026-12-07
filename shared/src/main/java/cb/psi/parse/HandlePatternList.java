package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_pattern_list.cpp: tuple patterns and parameter lists.
 * <p>
 * Not ported yet: struct patterns ({@code PatternListAsStruct} and the struct field states), which
 * {@link Unported#handleUnportedStructPattern} skips.
 * <p>
 * Markers: a PatternListAs* state has an open marker at the opening bracket, which its finish state
 * closes around the whole list. PatternListElementCheckForDefaultValue has an open marker at the start
 * of the element, which becomes the DefaultValuePattern node if a {@code =} follows the pattern, and is
 * dropped otherwise.
 */
final class HandlePatternList {

  private HandlePatternList() {
  }

  // Handles PatternListElementAs(Tuple|Explicit|Implicit).
  private static void handlePatternListElement(@NotNull Context context, @NotNull StateKind finishStateKind) {
    Context.State state = context.popState();

    context.pushStateForPattern(finishStateKind, state.pattern(), state.ambientPrecedence(), /*subtreeStart=*/false);
    // For patterns inside of list elements we normally check for a default value.
    context.pushStateForPattern(StateKind.PatternListElementCheckForDefaultValue, state.pattern(),
                                state.ambientPrecedence(), /*subtreeStart=*/true);
    context.pushStateForPattern(StateKind.Pattern, state.pattern(), state.ambientPrecedence(), /*subtreeStart=*/false);
  }

  static void handlePatternListElementAsTuple(@NotNull Context context) {
    handlePatternListElement(context, StateKind.PatternListElementFinishAsTuple);
  }

  static void handlePatternListElementAsExplicit(@NotNull Context context) {
    handlePatternListElement(context, StateKind.PatternListElementFinishAsExplicit);
  }

  static void handlePatternListElementAsImplicit(@NotNull Context context) {
    handlePatternListElement(context, StateKind.PatternListElementFinishAsImplicit);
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

  // Handles PatternListElementFinishAs(Tuple|Explicit|Implicit).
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

  static void handlePatternListElementFinishAsExplicit(@NotNull Context context) {
    handlePatternListElementFinish(context, CbToken.CloseParen, StateKind.PatternListElementAsExplicit);
  }

  static void handlePatternListElementFinishAsImplicit(@NotNull Context context) {
    handlePatternListElementFinish(context, CbToken.CloseSquareBracket, StateKind.PatternListElementAsImplicit);
  }

  // Handles PatternListAs(Tuple|Explicit|Implicit).
  //
  // The state's token and subtree start are at the opening bracket.
  private static void handlePatternList(@NotNull Context context, @NotNull NodeKind nodeKind,
                                        @NotNull IElementType openTokenKind, @NotNull IElementType closeTokenKind,
                                        @NotNull StateKind paramState, @NotNull StateKind finishStateEmpty,
                                        @NotNull StateKind finishStateNonempty) {
    Context.State state = context.popState();

    if (state.inFieldShorthandPattern() && nodeKind == NodeKind.TuplePatternStart) {
      context.errorAtPosition("tuple pattern in shorthand struct pattern field; use `.field = (...)` instead");
      context.returnErrorOnState();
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

  // Handles PatternListFinishAs(Paren|Tuple|Explicit|Implicit).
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

  static void handlePatternListFinishAsExplicit(@NotNull Context context) {
    handlePatternListFinish(context, NodeKind.ExplicitParamList, CbToken.CloseParen);
  }

  static void handlePatternListFinishAsImplicit(@NotNull Context context) {
    handlePatternListFinish(context, NodeKind.ImplicitParamList, CbToken.CloseSquareBracket);
  }
}
