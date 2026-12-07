package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_requirement.cpp: the requirements after {@code where},
 * such as {@code .A = i32}, {@code T impls I} and {@code a == b}, joined by {@code and}.
 * <p>
 * Markers: RequirementBegin is pushed with an open marker at the start of the requirement, which
 * passes to RequirementOperator and RequirementOperatorFinish and becomes the requirement node
 * around both operands. WhereFinish has the marker of the whole {@code where} expression.
 */
final class HandleRequirement {

  private HandleRequirement() {
  }

  static void handleRequirementBegin(@NotNull Context context) {
    Context.State state = context.popState();

    // Peek ahead for `.designator = ...`, and give it special handling.
    if (context.positionIs(CbToken.Period) &&
        context.positionKind(1) == CbToken.Identifier &&
        context.positionKind(2) == CbToken.Equal) {
      PsiBuilder.Marker designator = context.builder().mark();
      context.consume();
      context.addLeafNode(NodeKind.IdentifierNameNotBeforeSignature);
      designator.done(NodeKind.RewriteDesignatorExpr);
      int equal = context.position();
      context.consume();
      context.pushState(state.withToken(equal), StateKind.RequirementOperatorFinish);
    }
    else {
      // Carbon pushes a new state; its subtree start is the same as this state's.
      context.pushState(state.withToken(context.position()), StateKind.RequirementOperator);
    }
    context.pushStateForExpr(PrecedenceGroup.forRequirements());
  }

  static void handleRequirementOperator(@NotNull Context context) {
    Context.State state = context.popState();

    IElementType kind = context.positionKind();
    if (kind != CbToken.Impls && kind != CbToken.EqualEqual) {
      if (kind == CbToken.Equal) {
        // Reject `=` since correct usage is consumed in `HandleRequirementBegin`.
        if (!state.hasError()) {
          context.errorAtPosition("requirement can only use `=` after `.member` designator");
        }
      }
      else if (!state.hasError()) {
        context.errorAfterPreviousToken("requirement should use `impls`, `=`, or `==` operator");
      }
      // IDE-specific: no requirement node is added, so the marker is dropped.
      context.dropSubtreeStart(state);
      context.returnErrorOnState();
      return;
    }

    int operator = context.position();
    context.consume();
    context.pushState(state.withToken(operator), StateKind.RequirementOperatorFinish);
    context.pushStateForExpr(PrecedenceGroup.forRequirements());
  }

  static void handleRequirementOperatorFinish(@NotNull Context context) {
    Context.State state = context.popState();

    IElementType tokenKind = context.tokenKind(state.token());
    if (tokenKind == CbToken.Impls) {
      context.addNode(state, NodeKind.RequirementImpls);
    }
    else if (tokenKind == CbToken.Equal) {
      context.addNode(state, NodeKind.RequirementEqual);
    }
    else if (tokenKind == CbToken.EqualEqual) {
      context.addNode(state, NodeKind.RequirementEqualEqual);
    }
    else {
      // RequirementOperatorFinish state is only pushed in
      // HandleRequirementOperator on one of the three requirement operator
      // tokens.
      throw new IllegalStateException("Unexpected token kind for requirement operator: " + tokenKind);
    }
    if (state.hasError()) {
      context.returnErrorOnState();
    }
    if (context.positionIs(CbToken.And)) {
      context.addLeafNode(NodeKind.RequirementAnd);
      context.pushStateWithSubtreeStart(StateKind.RequirementBegin);
    }
  }

  static void handleWhereFinish(@NotNull Context context) {
    Context.State state = context.popState();
    if (state.hasError()) {
      context.returnErrorOnState();
    }
    context.addNode(state, NodeKind.WhereExpr);
  }
}
