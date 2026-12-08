package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_choice.cpp: {@code choice C { A, B(x: i32) }}.
 * <p>
 * As for a class definition, the declaration's marker becomes ChoiceDefinitionStart, after the
 * {@code {}, and {@code precede()} opens the marker for ChoiceDefinition.
 */
final class HandleChoice {

  private HandleChoice() {
  }

  static void handleChoiceIntroducer(@NotNull Context context) {
    Context.State state = context.popState();

    context.pushState(state, StateKind.ChoiceDefinitionStart);
    // Choice alternative parameters, parsed separately below, are runtime by
    // default, unlike the choice type parameters handled here.
    context.pushState(StateKind.DeclNameAndParams, state.token(), Context.BindingContext.CompileTimeEntityParam);
  }

  static void handleChoiceDefinitionStart(@NotNull Context context) {
    Context.State state = context.popState();
    PsiBuilder.Marker start = state.subtreeStart();
    assert start != null;

    if (!context.positionIs(CbToken.OpenCurlyBrace)) {
      if (!state.hasError()) {
        context.errorAtOpeningBracketInsertionPoint("choice definition expected");
      }
      context.addNode(state, NodeKind.ChoiceDefinitionStart);
      // IDE-specific: Carbon adds the ChoiceDefinition node before skipping; here the node contains
      // the skipped tokens, so that they stay inside the declaration.
      PsiBuilder.Marker definition = start.precede();
      context.skipPastLikelyEnd(context.position());
      definition.done(NodeKind.ChoiceDefinition);
      return;
    }

    int openCurly = context.position();
    context.consume();
    context.addNode(state, NodeKind.ChoiceDefinitionStart);
    // The finish state's token is the `{`, the list's opening bracket (see handleChoiceAlternativeFinish).
    context.pushState(state.withHasError(false).withToken(openCurly).withSubtreeStart(start.precede()),
                      StateKind.ChoiceDefinitionFinish);
    if (!context.positionIs(CbToken.CloseCurlyBrace)) {
      context.pushState(StateKind.ChoiceAlternative);
    }
  }

  static void handleChoiceAlternative(@NotNull Context context) {
    Context.State state = context.popState();

    context.pushState(StateKind.ChoiceAlternativeFinish);

    NodeKind nameKind = context.positionKind(1) == CbToken.OpenParen
                        ? NodeKind.IdentifierNameMaybeBeforeSignature
                        : NodeKind.IdentifierNameNotBeforeSignature;
    if (context.positionIs(CbToken.Identifier)) {
      context.addLeafNode(nameKind);
    }
    else {
      // A word that can't be a name, followed by a token that can follow one,
      // was most likely meant as the name.
      IElementType next = context.positionKind(1);
      boolean recoverAsRaw = CbToken.WORDS.contains(context.positionKind()) &&
                             (next == CbToken.Comma || next == CbToken.CloseCurlyBrace || next == CbToken.OpenParen);
      String message = "expected choice alternative name" +
                       (recoverAsRaw ? "; prefix reserved word with `r#` to form a valid identifier" : "");
      if (!recoverAsRaw) {
        if (!state.hasError()) {
          context.errorAtPosition(message);
        }
        context.skipPastLikelyEnd(context.position());
        context.returnErrorOnState();
        return;
      }
      // Carbon turns the word into an identifier token; here the word is wrapped in the error.
      if (state.hasError()) {
        context.addLeafNode(nameKind);
      }
      else {
        context.addLeafNodeWithError(nameKind, message);
      }
    }

    if (context.positionIs(CbToken.OpenParen)) {
      context.pushStateForPattern(StateKind.PatternListAsExplicit, Context.PatternFlags.DEFAULT,
                                  PrecedenceGroup.forTopLevelExpr(), /*subtreeStart=*/true);
    }
  }

  static void handleChoiceAlternativeFinish(@NotNull Context context) {
    Context.State state = context.popState();

    if (state.hasError()) {
      context.returnErrorOnState();
      // IDE-specific: the body also ends at the end of file, as the `}` may be missing.
      if (!context.positionIs(CbToken.CloseCurlyBrace) && !context.atEnd()) {
        context.pushState(StateKind.ChoiceAlternative);
      }
      return;
    }

    // The parent is ChoiceDefinitionFinish, whose token is the `{`.
    if (context.consumeListToken(NodeKind.ChoiceAlternativeListComma, CbToken.CloseCurlyBrace, state.hasError(),
                                 context.topState().token()) == Context.ListTokenKind.Comma) {
      context.pushState(StateKind.ChoiceAlternative);
    }
  }

  // IDE-specific: Carbon consumes the `}` unconditionally; here it may be missing.
  static void handleChoiceDefinitionFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.consumeListClose(state, CbToken.CloseCurlyBrace);
    context.addNode(state, NodeKind.ChoiceDefinition);
  }
}
