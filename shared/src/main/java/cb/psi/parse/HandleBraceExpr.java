package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_brace_expr.cpp: struct literals {@code {.a = 1}} and
 * struct type literals {@code {.a: i32}}.
 * <p>
 * A brace expression starts as Unknown, and the first field decides whether it is a value or a type
 * literal; the finish states are switched to the matching variant. Like a parenthesized expression,
 * the {@code {} is a placeholder until then.
 * <p>
 * Each field state is pushed with {@link Context#pushStateWithSubtreeStart}, so its marker is at the
 * start of the field, and the field node closes it around the designator, the separator and the
 * expression.
 */
final class HandleBraceExpr {

  private HandleBraceExpr() {
  }

  static void handleBraceExpr(@NotNull Context context) {
    Context.State state = context.popState();

    assert context.positionIs(CbToken.OpenCurlyBrace);
    context.pushState(state.withSubtreeStart(context.addPlaceholderNode()), StateKind.BraceExprFinishAsUnknown);
    if (!context.positionIs(CbToken.CloseCurlyBrace)) {
      context.pushStateWithSubtreeStart(StateKind.BraceExprParamAsUnknown);
    }
  }

  /** Prints a diagnostic for brace expression syntax errors. Carbon: HandleBraceExprParamError. */
  private static void handleBraceExprParamError(@NotNull Context context, @NotNull Context.State state,
                                                @NotNull StateKind paramFinishStateKind) {
    String expected = switch (paramFinishStateKind) {
      case BraceExprParamFinishAsType -> "`.field: field_type`";
      case BraceExprParamFinishAsValue -> "`.field = value`";
      case BraceExprParamFinishAsUnknown -> "`.field: field_type` or `.field = value`";
      default -> throw new IllegalStateException("Unexpected state: " + paramFinishStateKind);
    };
    context.errorAtPosition("expected " + expected);
    context.pushState(state.withError(), paramFinishStateKind);
  }

  /** Handles BraceExprParamAs(Type|Value|Unknown). */
  private static void handleBraceExprParam(@NotNull Context context, @NotNull StateKind afterDesignatorKind,
                                           @NotNull StateKind paramFinishKind) {
    Context.State state = context.popState();

    if (!context.positionIs(CbToken.Period)) {
      handleBraceExprParamError(context, state, paramFinishKind);
      return;
    }

    context.pushState(state, afterDesignatorKind);
    context.pushStateWithSubtreeStart(StateKind.PeriodAsStruct);
  }

  static void handleBraceExprParamAsType(@NotNull Context context) {
    handleBraceExprParam(context, StateKind.BraceExprParamAfterDesignatorAsType, StateKind.BraceExprParamFinishAsType);
  }

  static void handleBraceExprParamAsValue(@NotNull Context context) {
    handleBraceExprParam(context, StateKind.BraceExprParamAfterDesignatorAsValue, StateKind.BraceExprParamFinishAsValue);
  }

  static void handleBraceExprParamAsUnknown(@NotNull Context context) {
    handleBraceExprParam(context, StateKind.BraceExprParamAfterDesignatorAsUnknown,
                         StateKind.BraceExprParamFinishAsUnknown);
  }

  /** Handles BraceExprParamAfterDesignatorAs(Type|Value|Unknown). */
  private static void handleBraceExprParamAfterDesignator(@NotNull Context context, @NotNull StateKind paramFinishKind) {
    Context.State state = context.popState();

    if (state.hasError()) {
      TokenSet recoveryKinds = TokenSet.create(CbToken.Equal, CbToken.Colon, CbToken.Comma);
      IElementType recoveryKind = context.findNextOf(recoveryKinds, state.token());
      if (recoveryKind == null || recoveryKind == CbToken.Comma) {
        context.pushState(state, paramFinishKind);
        return;
      }
      context.skipToNextOf(recoveryKinds, state.token());
    }

    // Work out the kind of this element.
    boolean isType;
    if (context.positionIs(CbToken.Colon)) {
      isType = true;
    }
    else if (context.positionIs(CbToken.Equal)) {
      isType = false;
    }
    else {
      handleBraceExprParamError(context, state, paramFinishKind);
      return;
    }

    // If we're changing from unknown, update the related finish states.
    if (paramFinishKind == StateKind.BraceExprParamFinishAsUnknown) {
      Context.State finishState = context.popState();
      assert finishState.kind() == StateKind.BraceExprFinishAsUnknown : finishState;
      if (isType) {
        finishState = finishState.withKind(StateKind.BraceExprFinishAsType);
        paramFinishKind = StateKind.BraceExprParamFinishAsType;
      }
      else {
        finishState = finishState.withKind(StateKind.BraceExprFinishAsValue);
        paramFinishKind = StateKind.BraceExprParamFinishAsValue;
      }
      context.pushState(finishState);
    }

    StateKind wantParamFinishKind = isType ? StateKind.BraceExprParamFinishAsType : StateKind.BraceExprParamFinishAsValue;
    if (paramFinishKind != wantParamFinishKind) {
      handleBraceExprParamError(context, state, paramFinishKind);
      return;
    }

    // Struct type fields and value fields use the same grammar except
    // that one has a `:` separator and the other has an `=` separator.
    state = state.withToken(context.position());
    context.consume();
    context.pushState(state, paramFinishKind);
    context.pushStateForExpr();
  }

  static void handleBraceExprParamAfterDesignatorAsType(@NotNull Context context) {
    handleBraceExprParamAfterDesignator(context, StateKind.BraceExprParamFinishAsType);
  }

  static void handleBraceExprParamAfterDesignatorAsValue(@NotNull Context context) {
    handleBraceExprParamAfterDesignator(context, StateKind.BraceExprParamFinishAsValue);
  }

  static void handleBraceExprParamAfterDesignatorAsUnknown(@NotNull Context context) {
    handleBraceExprParamAfterDesignator(context, StateKind.BraceExprParamFinishAsUnknown);
  }

  /**
   * Handles BraceExprParamFinishAs(Type|Value|Unknown).
   * <p>
   * For a field with an error, Carbon adds an InvalidParse leaf instead of the field node, and the
   * field's nodes stay in the brace expression. Here the field's marker is dropped, and an empty
   * InvalidParse is added at the current position.
   */
  private static void handleBraceExprParamFinish(@NotNull Context context, @NotNull NodeKind fieldKind,
                                                 @NotNull NodeKind commaKind, @NotNull StateKind paramState) {
    Context.State state = context.popState();

    if (state.hasError()) {
      context.dropSubtreeStart(state);
      context.addInvalidParse();
      context.returnErrorOnState();
    }
    else {
      context.addNode(state, fieldKind);
    }

    if (context.consumeListToken(commaKind, CbToken.CloseCurlyBrace, state.hasError(), context.topState().token()) ==
        Context.ListTokenKind.Comma) {
      context.pushStateWithSubtreeStart(paramState);
    }
  }

  static void handleBraceExprParamFinishAsType(@NotNull Context context) {
    handleBraceExprParamFinish(context, NodeKind.StructTypeLiteralField, NodeKind.StructTypeLiteralComma,
                               StateKind.BraceExprParamAsType);
  }

  static void handleBraceExprParamFinishAsValue(@NotNull Context context) {
    handleBraceExprParamFinish(context, NodeKind.StructLiteralField, NodeKind.StructLiteralComma,
                               StateKind.BraceExprParamAsValue);
  }

  static void handleBraceExprParamFinishAsUnknown(@NotNull Context context) {
    handleBraceExprParamFinish(context, NodeKind.InvalidParse, NodeKind.InvalidParse,
                               StateKind.BraceExprParamAsUnknown);
  }

  /** Handles BraceExprFinishAs(Type|Value|Unknown). */
  private static void handleBraceExprFinish(@NotNull Context context, @NotNull NodeKind startKind,
                                            @NotNull NodeKind endKind) {
    Context.State state = context.popState();

    PsiBuilder.Marker placeholder = state.subtreeStart();
    assert placeholder != null;
    state = state.withSubtreeStart(context.replacePlaceholderNode(placeholder, startKind));
    context.consumeListClose(state, CbToken.CloseCurlyBrace);
    context.addNode(state, endKind);
  }

  static void handleBraceExprFinishAsType(@NotNull Context context) {
    handleBraceExprFinish(context, NodeKind.StructTypeLiteralStart, NodeKind.StructTypeLiteral);
  }

  static void handleBraceExprFinishAsValue(@NotNull Context context) {
    handleBraceExprFinish(context, NodeKind.StructLiteralStart, NodeKind.StructLiteral);
  }

  static void handleBraceExprFinishAsUnknown(@NotNull Context context) {
    handleBraceExprFinishAsValue(context);
  }
}
