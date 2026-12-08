package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_form_literal.cpp: form literals, {@code form(ref T)}, and
 * the primitive forms in them and in return forms ({@code -> ref T}).
 * <p>
 * The FormLiteral state is pushed with an open marker before the {@code form}, for the FormLiteral
 * node. PrimitiveForm is pushed with an open marker after the {@code (}, for the primitive form node,
 * which contains the {@code ref}, {@code var} or {@code val} and the type.
 */
final class HandleFormLiteral {

  private HandleFormLiteral() {
  }

  static void handleFormLiteral(@NotNull Context context) {
    Context.State state = context.popState();

    int keyword = context.position();
    context.addLeafNode(NodeKind.FormLiteralKeyword);
    int paren = context.consumeAndAddOpenParen(keyword, NodeKind.FormLiteralOpenParen);
    if (paren >= 0) {
      // Stash the open paren token for use by ConsumeAndAddCloseSymbol.
      state = state.withToken(paren);
    }
    else {
      state = state.withError();
    }
    context.pushState(state, StateKind.FormLiteralFinish);
    if (state.hasError()) {
      context.addInvalidParse();
    }
    else {
      context.pushStateWithSubtreeStart(StateKind.PrimitiveForm, keyword);
    }
  }

  static void handlePrimitiveForm(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.positionIs(CbToken.Ref) || context.positionIs(CbToken.Var) || context.positionIs(CbToken.Val)) {
      state = state.withToken(context.position());
      context.consume();
    }
    else {
      context.errorAfterPreviousToken("expected `ref`, `var`, or `val` after `form(`");
      state = state.withError();
    }
    context.pushState(state, StateKind.PrimitiveFormFinish);
    context.pushStateForExpr();
  }

  /**
   * The state's token is the {@code ref}, {@code var} or {@code val}, unless it is missing; its subtree
   * start is before it.
   */
  static void handlePrimitiveFormFinish(@NotNull Context context) {
    Context.State state = context.popState();

    // Arbitrary default, only used in error recovery.
    NodeKind nodeKind = NodeKind.ValPrimitiveForm;
    IElementType kind = context.tokenKind(state.token());
    if (kind == CbToken.Ref) {
      nodeKind = NodeKind.RefPrimitiveForm;
    }
    else if (kind == CbToken.Var) {
      nodeKind = NodeKind.VarPrimitiveForm;
    }
    else if (kind == CbToken.Val) {
      nodeKind = NodeKind.ValPrimitiveForm;
    }
    else {
      assert state.hasError();
      // Use the default nodeKind set earlier for error recovery.
    }
    context.addNode(state, nodeKind);
  }

  static void handleFormLiteralFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.consumeAndAddCloseSymbol(state, NodeKind.FormLiteral);
  }
}
