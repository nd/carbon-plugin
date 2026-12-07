package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_where.cpp: {@code where} assignment declarations, such
 * as {@code where Z1 = D;} in an {@code impl}. {@code where} expressions are in
 * {@link HandleRequirement}.
 */
final class HandleWhere {

  private HandleWhere() {
  }

  static void handleWhereAssignment(@NotNull Context context) {
    Context.State state = context.popState();

    if (!context.positionIs(CbToken.Identifier)) {
      if (!state.hasError()) {
        context.errorAfterPreviousToken("expected identifier in `where` assignment declaration");
      }
      context.recoverFromDeclError(state, NodeKind.WhereAssignmentDecl, /*skipPastLikelyEnd=*/true);
      return;
    }
    context.addLeafNode(NodeKind.IdentifierNameNotBeforeSignature);

    if (!context.positionIs(CbToken.Equal)) {
      if (!state.hasError()) {
        context.errorAfterPreviousToken("missing `=` in `where` assignment");
      }
      context.recoverFromDeclError(state, NodeKind.WhereAssignmentDecl, /*skipPastLikelyEnd=*/true);
      return;
    }
    context.addLeafNode(NodeKind.WhereAssignmentOperator);
    context.pushState(state, StateKind.WhereAssignmentDecl);
    context.pushStateForExpr(PrecedenceGroup.forRequirements());
  }

  static void handleWhereAssignmentDecl(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNodeExpectingDeclSemi(state, NodeKind.WhereAssignmentDecl, CbToken.Where, /*isDefAllowed=*/false);
  }
}
