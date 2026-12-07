package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Port of carbon-lang/toolchain/parse/handle_pattern.cpp: the dispatch to the kinds of patterns, and
 * expression patterns.
 * <p>
 * All states pushed here get an open marker at the start of the pattern: each adds a node around
 * the pattern, except ExprPattern, which uses its marker for an error around the expression.
 */
final class HandlePattern {

  private HandlePattern() {
  }

  /** Carbon: Lex::TokenKind::is_binding_pattern_operator(). */
  static boolean isBindingPatternOperator(@Nullable IElementType kind) {
    return kind == CbToken.Colon || kind == CbToken.ColonQuestion;
  }

  static void handlePattern(@NotNull Context context) {
    Context.State state = context.popState();

    IElementType kind = context.positionKind();
    StateKind patternKind;
    if (kind == CbToken.OpenParen) {
      patternKind = StateKind.PatternListAsTuple;
    }
    else if (kind == CbToken.OpenCurlyBrace) {
      patternKind = StateKind.PatternListAsStruct;
    }
    else if (kind == CbToken.Var) {
      patternKind = StateKind.VariablePattern;
    }
    else if (kind == CbToken.Unused) {
      patternKind = StateKind.UnusedPattern;
    }
    else if (kind == CbToken.Template || kind == CbToken.Generic || kind == CbToken.Runtime || kind == CbToken.Ref ||
             // `self` is always a binding, even when its type is omitted (and so is not
             // followed by a `:`).
             kind == CbToken.SelfValueIdentifier) {
      patternKind = StateKind.BindingPattern;
    }
    else if ((CbToken.WORDS.contains(kind) && isBindingPatternOperator(context.positionKind(1))) ||
             state.inFieldShorthandPattern()) {
      patternKind = StateKind.BindingPattern;
    }
    else {
      context.pushStateForPattern(StateKind.ExprPattern, state.pattern(), state.ambientPrecedence(), /*subtreeStart=*/true);
      context.pushStateForExpr(state.ambientPrecedence());
      return;
    }
    context.pushStateForPattern(patternKind, state.pattern(), state.ambientPrecedence(), /*subtreeStart=*/true);
  }

  static void handleExprPattern(@NotNull Context context) {
    Context.State state = context.popState();
    PsiBuilder.Marker expr = state.subtreeStart();
    assert expr != null;

    // If we parsed an expression followed by a binding operator, we most likely
    // have a malformed attempt to introduce a binding pattern that we interpreted
    // as an expression pattern, so diagnose that here rather than diagnosing a
    // missing `;` at an outer level.
    if (isBindingPatternOperator(context.positionKind())) {
      if (!state.hasError()) {
        // Carbon reports the error on the expression's tokens; here the error element contains them.
        expr.error("unexpected expression before `" + Context.spelling(context.positionKind()) + "` in binding pattern");
        state = state.withError();
      }
      else {
        expr.drop();
      }
      context.consume();
      // It'd be nice to skip the type expression here too, but we can't determine
      // the end of it.
    }
    else {
      expr.drop();
    }

    if (state.hasError()) {
      context.returnErrorOnState();
    }
  }
}
