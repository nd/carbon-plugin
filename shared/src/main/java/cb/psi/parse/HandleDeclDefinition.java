package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_decl_definition.cpp.
 * <p>
 * Node structure: Carbon adds {@code ClassDefinitionStart} at the {@code {}, bracketed by the
 * introducer, so it covers the introducer, modifiers, name and {@code {}. {@code ClassDefinition}
 * is added at the {@code }}, bracketed by {@code ClassDefinitionStart}. In PSI the declaration's
 * subtree start marker is finished as {@code ClassDefinitionStart}, and the definition marker
 * {@link PsiBuilder.Marker#precede() precedes} it.
 * <p>
 * Not ported yet: the Impl variants (`impl` needs expressions).
 */
final class HandleDeclDefinition {

  private HandleDeclDefinition() {
  }

  // Carbon: HandleDeclOrDefinition.
  private static void handleDeclOrDefinition(@NotNull Context context, @NotNull NodeKind declKind,
                                             @NotNull NodeKind definitionStartKind,
                                             @NotNull StateKind definitionFinishState) {
    Context.State state = context.popState();
    if (state.hasError() || !context.positionIs(CbToken.OpenCurlyBrace)) {
      context.addNodeExpectingDeclSemi(state, declKind, context.tokenKind(state.token()), /*isDefAllowed=*/true);
      return;
    }

    context.consume();
    context.addNode(state, definitionStartKind);
    PsiBuilder.Marker definitionStart = state.subtreeStart();
    assert definitionStart != null;

    context.pushState(state.withKind(definitionFinishState).withSubtreeStart(definitionStart.precede()));
    if (declKind == NodeKind.ClassDecl) {
      context.pushState(StateKind.DeclScopeLoopAsClass);
    }
    else if (declKind == NodeKind.InterfaceDecl) {
      context.pushState(StateKind.DeclScopeLoopAsInterface);
    }
    else {
      // As in Carbon, a named constraint's body is a regular scope.
      context.pushState(StateKind.DeclScopeLoopAsRegular);
    }
  }

  static void handleDeclOrDefinitionAsClass(@NotNull Context context) {
    handleDeclOrDefinition(context, NodeKind.ClassDecl, NodeKind.ClassDefinitionStart,
                           StateKind.DeclDefinitionFinishAsClass);
  }

  static void handleDeclOrDefinitionAsImpl(@NotNull Context context) {
    handleDeclOrDefinition(context, NodeKind.ImplDecl, NodeKind.ImplDefinitionStart,
                           StateKind.DeclDefinitionFinishAsImpl);
  }

  static void handleDeclOrDefinitionAsInterface(@NotNull Context context) {
    handleDeclOrDefinition(context, NodeKind.InterfaceDecl, NodeKind.InterfaceDefinitionStart,
                           StateKind.DeclDefinitionFinishAsInterface);
  }

  static void handleDeclOrDefinitionAsNamedConstraint(@NotNull Context context) {
    handleDeclOrDefinition(context, NodeKind.NamedConstraintDecl, NodeKind.NamedConstraintDefinitionStart,
                           StateKind.DeclDefinitionFinishAsNamedConstraint);
  }

  // Carbon: HandleDeclDefinitionFinish.
  //
  // IDE-specific: Carbon consumes the `}` unconditionally, because its lexer pairs every `{` with a
  // `}`, inserting one if needed. Here the declaration loop can also end at the end of file, when the
  // `}` hasn't been typed yet: that is reported, and the definition ends there.
  private static void handleDeclDefinitionFinish(@NotNull Context context, @NotNull NodeKind definitionKind) {
    Context.State state = context.popState();
    if (!context.consumeIf(CbToken.CloseCurlyBrace)) {
      context.errorAfterPreviousToken("expected `}`");
    }
    context.addNode(state, definitionKind);
  }

  static void handleDeclDefinitionFinishAsClass(@NotNull Context context) {
    handleDeclDefinitionFinish(context, NodeKind.ClassDefinition);
  }

  static void handleDeclDefinitionFinishAsImpl(@NotNull Context context) {
    handleDeclDefinitionFinish(context, NodeKind.ImplDefinition);
  }

  static void handleDeclDefinitionFinishAsInterface(@NotNull Context context) {
    handleDeclDefinitionFinish(context, NodeKind.InterfaceDefinition);
  }

  static void handleDeclDefinitionFinishAsNamedConstraint(@NotNull Context context) {
    handleDeclDefinitionFinish(context, NodeKind.NamedConstraintDefinition);
  }
}
