package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/** Port of carbon-lang/toolchain/parse/handle_inline_decl.cpp: {@code inline Cpp '''...''';}. */
final class HandleInlineDecl {

  private HandleInlineDecl() {
  }

  static void handleInlineDeclAfterIntroducer(@NotNull Context context) {
    Context.State state = context.popState();

    if (context.positionIs(CbToken.Cpp)) {
      context.addLeafNode(NodeKind.CppNameExpr);
    }
    else {
      context.errorAfterPreviousToken("expected `Cpp` after `inline`");
      context.skipPastLikelyEnd(state.token());
      context.addNode(state, NodeKind.InlineCppDecl);
      return;
    }

    if (CbToken.STRINGS.contains(context.positionKind())) {
      context.addLeafNode(NodeKind.InlineImportBody);
      context.addNodeExpectingDeclSemi(state, NodeKind.InlineCppDecl, CbToken.Inline, /*isDefAllowed=*/false);
    }
    else {
      context.errorAfterPreviousToken("expected string literal after `inline Cpp`");
      context.skipPastLikelyEnd(state.token());
      context.addNode(state, NodeKind.InlineCppDecl);
    }
  }
}
