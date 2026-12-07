package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Port of carbon-lang/toolchain/parse/handle_period.cpp.
 * <p>
 */
final class HandlePeriod {

  private HandlePeriod() {
  }

  /**
   * Handles {@code .something} or {@code ->something}. The state's subtree start is the marker which
   * the {@code nodeKind} node closes: at the start of the object expression, or at the {@code .} of a
   * struct field designator. {@code parenStateKind} is null where {@code .(...)} isn't allowed
   * (Carbon: StateKind::Invalid). Carbon: HandlePeriodOrArrow.
   */
  private static void handlePeriodOrArrow(@NotNull Context context, @NotNull NodeKind nodeKind,
                                          @Nullable StateKind parenStateKind, boolean isArrow) {
    Context.State state = context.popState();

    // We're handling `.something` or `->something`.
    int dot = context.position();
    assert context.positionIs(isArrow ? CbToken.MinusGreater : CbToken.Period);
    context.consume();

    if (CbToken.IDENTIFIERS.contains(context.positionKind())) {
      // OK, `.` identifier.
      context.addLeafNode(NodeKind.IdentifierNameNotBeforeSignature);
    }
    else if (context.positionIs(CbToken.Base)) {
      // OK, `.base`.
      context.addLeafNode(NodeKind.BaseName);
    }
    else if (nodeKind != NodeKind.StructFieldDesignator &&
             context.positionIs(CbToken.Number) && context.builder().getTokenText().indexOf('.') < 0) {
      // OK, '.42'.
      context.addLeafNode(NodeKind.IntLiteral);
    }
    else if (parenStateKind != null && context.positionIs(CbToken.OpenParen)) {
      context.pushState(state, parenStateKind);
      context.pushState(StateKind.OnlyParenExpr);
      return;
    }
    else {
      // IDE-specific: the word must also continue the line of the `.`. A word starting the next line
      // more likely starts the next declaration.
      boolean recoverAsRaw = CbToken.WORDS.contains(context.positionKind()) && context.positionContinues(dot);
      String message = "expected identifier after `" + (isArrow ? "->" : ".") + "`" +
                       (recoverAsRaw ? "; prefix reserved word with `r#` to form a valid identifier" : "");
      // A reserved word in the name's position is what the message is about.
      // Otherwise the name is missing, and goes after the `.` or `->`.
      if (recoverAsRaw) {
        // If we see a word, assume it was intended to be a name. Carbon turns the word into an
        // identifier token; here the word is wrapped in the error.
        context.addLeafNodeWithError(NodeKind.IdentifierNameNotBeforeSignature, message);
      }
      else {
        context.errorAfterPreviousToken(message);
        context.addEmptyNode(NodeKind.IdentifierNameNotBeforeSignature);
        // Indicate the error to the parent state so that it can avoid producing
        // more errors.
        context.returnErrorOnState();
      }
    }

    context.addNode(state, nodeKind);
  }

  static void handlePeriodAsExpr(@NotNull Context context) {
    handlePeriodOrArrow(context, NodeKind.MemberAccessExpr, StateKind.CompoundMemberAccess, /*isArrow=*/false);
  }

  /**
   * The state is pushed with {@link Context#pushStateWithSubtreeStart}, so its marker is at the
   * {@code .}.
   */
  static void handlePeriodAsStruct(@NotNull Context context) {
    handlePeriodOrArrow(context, NodeKind.StructFieldDesignator, null, /*isArrow=*/false);
  }

  static void handleArrowExpr(@NotNull Context context) {
    handlePeriodOrArrow(context, NodeKind.PointerMemberAccessExpr, StateKind.CompoundPointerMemberAccess,
                        /*isArrow=*/true);
  }

  static void handleCompoundMemberAccess(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNode(state, NodeKind.MemberAccessExpr);
  }

  static void handleCompoundPointerMemberAccess(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNode(state, NodeKind.PointerMemberAccessExpr);
  }
}
