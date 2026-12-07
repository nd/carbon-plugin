package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_let.cpp: {@code let} declarations, and associated
 * constants, which are {@code let} declarations in an interface.
 */
final class HandleLet {

  private HandleLet() {
  }

  static void handleLet(@NotNull Context context) {
    Context.State state = context.popState();

    // These will start at the `let`.
    context.pushState(state, StateKind.LetFinishAsRegular);
    context.pushState(state, StateKind.LetAfterPatternAsRegular);
    context.pushStateForPattern(StateKind.Pattern, Context.PatternFlags.DEFAULT,
                                PrecedenceGroup.forTopLevelPattern(), /*subtreeStart=*/false);
  }

  static void handleAssociatedConstant(@NotNull Context context) {
    Context.State state = context.popState();

    // Parse the associated constant pattern: identifier : type. The binding is a
    // checked generic by context, so no phase keyword is used.
    //
    // IDE-specific: Carbon adds the name node after consuming the `:`, and doesn't add it if the `:`
    // is missing. Here the name node is closed before the `:`, so the markers for it and for the
    // AssociatedConstantNameAndType node around it are kept open until the `:` is checked.
    PsiBuilder.Marker nameAndType = context.builder().mark();
    PsiBuilder.Marker name = context.builder().mark();
    boolean identifier = false;
    if (CbToken.IDENTIFIERS.contains(context.positionKind())) {
      context.consume();
      identifier = true;
    }
    else {
      IElementType kind = context.positionKind();
      if (kind == CbToken.Generic || kind == CbToken.Runtime || kind == CbToken.Template) {
        // Diagnose a phase keyword specifically, rather than reporting a missing
        // associated constant name.
        context.errorAtPosition("phase keyword is not allowed on an associated constant");
        state = state.withError();
      }
      else {
        // A word that can't be a name, followed by the `:`, was most likely
        // meant as the name, and is what the message is about. Otherwise the
        // name is missing, and goes after `let`.
        boolean recoverAsRaw = CbToken.WORDS.contains(kind) && context.positionKind(1) == CbToken.Colon;
        String message = "expected identifier in associated constant declaration" +
                         (recoverAsRaw ? "; prefix reserved word with `r#` to form a valid identifier" : "");
        if (recoverAsRaw) {
          // Carbon turns the word into an identifier token; here the word is wrapped in the error.
          PsiBuilder.Marker error = context.builder().mark();
          context.consume();
          error.error(message);
          identifier = true;
        }
        else {
          context.errorAfterPreviousToken(message);
          state = state.withError();
        }
      }
    }

    boolean colon = context.positionIs(CbToken.Colon);
    if (identifier && !colon) {
      context.errorAfterPreviousToken("expected `:` in associated constant declaration");
      state = state.withError();
    }

    if (!identifier || !colon) {
      name.drop();
      nameAndType.drop();
      context.skipPastLikelyEnd(context.previousToken());
      context.addNode(state, NodeKind.AssociatedConstantDecl);
      return;
    }

    name.done(NodeKind.IdentifierNameNotBeforeSignature);
    int colonToken = context.position();
    context.consume();
    state = state.withToken(colonToken);
    context.pushState(state, StateKind.LetFinishAsAssociatedConstant);
    context.pushState(state.withSubtreeStart(nameAndType), StateKind.LetAfterPatternAsAssociatedConstant);
    context.pushStateForExpr();
  }

  private static void handleLetAfterPattern(@NotNull Context context, @NotNull Context.State state,
                                            @NotNull NodeKind initKind) {
    if (state.hasError()) {
      TokenSet afterPattern = TokenSet.create(CbToken.Equal, CbToken.Semi);
      context.skipToNextOf(afterPattern, state.token());
    }

    if (context.positionIs(CbToken.Equal)) {
      context.addLeafNode(initKind);
      context.pushStateForExpr();
    }
  }

  static void handleLetAfterPatternAsRegular(@NotNull Context context) {
    Context.State state = context.popState();
    handleLetAfterPattern(context, state, NodeKind.LetInitializer);
  }

  /** The state's subtree start is the marker before the name, for AssociatedConstantNameAndType. */
  static void handleLetAfterPatternAsAssociatedConstant(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNode(state, NodeKind.AssociatedConstantNameAndType);
    handleLetAfterPattern(context, state, NodeKind.AssociatedConstantInitializer);
  }

  private static void handleLetFinish(@NotNull Context context, @NotNull NodeKind nodeKind) {
    Context.State state = context.popState();

    if (!context.consumeIf(CbToken.Semi)) {
      context.diagnoseExpectedDeclSemi(CbToken.Let);
      state = state.withError();
      context.skipPastLikelyEnd(state.token());
    }
    context.addNode(state, nodeKind);
  }

  static void handleLetFinishAsRegular(@NotNull Context context) {
    handleLetFinish(context, NodeKind.LetDecl);
  }

  static void handleLetFinishAsAssociatedConstant(@NotNull Context context) {
    handleLetFinish(context, NodeKind.AssociatedConstantDecl);
  }
}
