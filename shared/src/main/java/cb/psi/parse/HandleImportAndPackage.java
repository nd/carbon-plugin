package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_import_and_package.cpp.
 * <p>
 * Not ported, because they only produce diagnostics and don't affect the tree in an IDE: placement
 * checks (VerifyInImports, the "must be the first non-comment line" check for `package` and
 * `library`) and `export` checks (RestrictExportToApi, `export` of a package import). Carbon skips
 * the rest of a misplaced declaration; here it's parsed normally. These diagnostics belong in an
 * annotator.
 */
final class HandleImportAndPackage {

  private HandleImportAndPackage() {
  }

  // Carbon: OnParseError.
  private static void onParseError(@NotNull Context context, @NotNull Context.State state, @NotNull NodeKind declaration) {
    context.skipPastLikelyEnd(state.token());
    context.addNode(state, declaration);
  }

  // Carbon: HandleDeclContent<DeclKind>.
  private static void handleDeclContent(@NotNull Context context, @NotNull Context.State state, @NotNull NodeKind declKind) {
    // Parse the package name.
    boolean hasPackageName = false;
    if (declKind == NodeKind.LibraryDecl || (declKind == NodeKind.ImportDecl && context.positionIs(CbToken.Library))) {
      // This is either `library ...` or `import library ...`, so no package name is expected.
    }
    else {
      // We require a package name. This is either an identifier or package name keyword.
      IElementType kind = context.positionKind();
      if (CbToken.IDENTIFIERS.contains(kind)) {
        context.addLeafNode(NodeKind.IdentifierPackageName);
      }
      else if (kind == CbToken.Core) {
        context.addLeafNode(NodeKind.CorePackageName);
      }
      else if (kind == CbToken.Cpp) {
        context.addLeafNode(NodeKind.CppPackageName);
      }
      else {
        // A word that can't be a name, followed by a token that can follow one, was most likely meant
        // as the name, and is what the message is about. Otherwise the name is missing, and goes after
        // the token before it.
        //
        // IDE-specific: the word must be on the declaration's line (or a continuation line). A word
        // starting the next line is more likely the next declaration's introducer.
        IElementType next = context.positionKind(1);
        boolean recoverAsRaw = CbToken.WORDS.contains(kind) && (next == CbToken.Semi || next == CbToken.Library) &&
                               context.positionContinues(state.token());
        String message = (declKind == NodeKind.PackageDecl
                          ? "expected identifier after `package`"
                          : "expected identifier or `library` after `import`") +
                         (recoverAsRaw ? "; prefix reserved word with `r#` to form a valid identifier" : "");
        if (!recoverAsRaw) {
          context.errorAfterPreviousToken(message);
          onParseError(context, state, declKind);
          return;
        }
        // Carbon turns the word into an identifier token; here the word is wrapped in the error.
        context.addLeafNodeWithError(NodeKind.IdentifierPackageName, message);
      }
      hasPackageName = true;
    }

    // Parse the optional library keyword.
    boolean acceptDefault = !hasPackageName;
    if (declKind == NodeKind.LibraryDecl) {
      if (!context.parseLibraryName(acceptDefault)) {
        onParseError(context, state, declKind);
        return;
      }
    }
    else {
      IElementType nextKind = context.positionKind();
      if (nextKind == CbToken.Library) {
        if (!context.parseLibrarySpecifier(acceptDefault)) {
          onParseError(context, state, declKind);
          return;
        }
      }
      else if (declKind == NodeKind.ImportDecl && nextKind == CbToken.Inline) {
        PsiBuilder.Marker inlineStart = context.builder().mark();
        context.consume();
        boolean hasBody = CbToken.STRINGS.contains(context.positionKind());
        if (hasBody) {
          context.addLeafNode(NodeKind.InlineImportBody);
        }
        else {
          context.addEmptyNode(NodeKind.InlineImportBody);
        }
        inlineStart.done(NodeKind.InlineImportSpecifier);
        if (!hasBody) {
          context.errorAfterPreviousToken("expected string literal after `inline`");
          onParseError(context, state, declKind);
          return;
        }
      }
      else if (CbToken.STRINGS.contains(nextKind) || (acceptDefault && nextKind == CbToken.Default)) {
        // If we come across a string literal and we didn't parse `library "..."` yet, then most
        // probably the user forgot to add `library` before the library name.
        context.errorAfterPreviousToken("missing `library` keyword");
        onParseError(context, state, declKind);
        return;
      }
    }

    if (context.consumeIf(CbToken.Semi)) {
      context.addNode(state, declKind);
    }
    else {
      context.diagnoseExpectedDeclSemi(context.tokenKind(state.token()));
      onParseError(context, state, declKind);
    }
  }

  static void handleImport(@NotNull Context context) {
    Context.State state = context.popState();
    handleDeclContent(context, state, NodeKind.ImportDecl);
  }

  static void handleExportName(@NotNull Context context) {
    Context.State state = context.popState();

    // Carbon: RestrictExportToApi, not ported (see the class comment).

    context.pushState(state, StateKind.ExportNameFinish);
    // Carbon passes BindingContext::CompileTimeEntityParam, which only matters for parameter lists.
    context.pushState(StateKind.DeclNameAndParams, state.token(), Context.BindingContext.CompileTimeEntityParam);
  }

  static void handleExportNameFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNodeExpectingDeclSemi(state, NodeKind.ExportDecl, CbToken.Export, /*isDefAllowed=*/false);
  }

  static void handlePackage(@NotNull Context context) {
    Context.State state = context.popState();
    handleDeclContent(context, state, NodeKind.PackageDecl);
  }

  static void handleLibrary(@NotNull Context context) {
    Context.State state = context.popState();
    handleDeclContent(context, state, NodeKind.LibraryDecl);
  }
}
