package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/** Port of carbon-lang/toolchain/parse/handle_friend.cpp: {@code friend F;}. */
final class HandleFriend {

  private HandleFriend() {
  }

  // Handles processing of a complete `friend X` declaration.
  static void handleFriendDecl(@NotNull Context context) {
    Context.State state = context.popState();

    if (state.hasError()) {
      context.recoverFromDeclError(state, NodeKind.FriendDecl, /*skipPastLikelyEnd=*/true);
      return;
    }

    if (context.positionIs(CbToken.Identifier)) {
      context.addLeafNode(NodeKind.IdentifierNameExpr);
    }
    else {
      // A word that can't be a name, followed by the `;`, was most likely meant
      // as the name, and is what the message is about. Otherwise the name is
      // missing, and goes after `friend`.
      //
      // IDE-specific: the word must also continue the declaration's line, as in
      // HandleDeclNameAndParams. A word starting the next line is more likely the next declaration.
      boolean recoverAsRaw = CbToken.WORDS.contains(context.positionKind()) &&
                             context.positionKind(1) == CbToken.Semi &&
                             context.positionContinues(state.token());
      if (!recoverAsRaw) {
        context.errorAfterPreviousToken("expected identifier for friend declaration");
        context.recoverFromDeclError(state.withError(), NodeKind.FriendDecl, /*skipPastLikelyEnd=*/true);
        return;
      }
      // Carbon turns the word into an identifier token; here the word is wrapped in the error.
      context.addLeafNodeWithError(NodeKind.IdentifierNameExpr,
                                   "expected identifier for friend declaration; " +
                                   "prefix reserved word with `r#` to form a valid identifier");
    }

    context.addNodeExpectingDeclSemi(state, NodeKind.FriendDecl, CbToken.Friend, /*isDefAllowed=*/false);
  }
}
