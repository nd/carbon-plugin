package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_form_literal.cpp.
 * <p>
 * Only PrimitiveFormFinish is ported, for return forms ({@code -> ref T}). Form literals
 * ({@code form(ref T)}) aren't ported yet: HandleExprInPostfix skips them as UnportedExpr.
 */
final class HandleFormLiteral {

  private HandleFormLiteral() {
  }

  /** The state's token and subtree start are at the {@code ref}, {@code var} or {@code val}. */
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
}
