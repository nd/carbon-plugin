package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_code_block.cpp: braced blocks of statements.
 * <p>
 * CodeBlockFinish has an open marker before the {@code {}, for the CodeBlock node.
 */
final class HandleCodeBlock {

  private HandleCodeBlock() {
  }

  static void handleCodeBlock(@NotNull Context context) {
    context.popAndDiscardState();

    context.pushStateWithSubtreeStart(StateKind.CodeBlockFinish);
    if (context.positionIs(CbToken.OpenCurlyBrace)) {
      context.addLeafNode(NodeKind.CodeBlockStart);
      context.pushState(StateKind.StatementScopeLoop);
    }
    else {
      context.addEmptyNode(NodeKind.CodeBlockStart);

      // Recover by parsing a single statement.
      context.errorAtOpeningBracketInsertionPoint("expected braced code block");
      context.pushState(StateKind.Statement);
    }
  }

  static void handleCodeBlockFinish(@NotNull Context context) {
    Context.State state = context.popState();

    // If the block started with an open curly, this is a close curly.
    //
    // IDE-specific: Carbon consumes the `}` unconditionally; here it may be missing at the end of file.
    if (context.tokenKind(state.token()) == CbToken.OpenCurlyBrace && !context.consumeIf(CbToken.CloseCurlyBrace)) {
      context.errorAfterPreviousToken("expected `}`");
    }
    context.addNode(state, NodeKind.CodeBlock);
  }
}
