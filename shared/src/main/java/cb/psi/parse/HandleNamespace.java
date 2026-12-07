package cb.psi.parse;

import cb.psi.CbToken;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_namespace.cpp.
 */
final class HandleNamespace {

  private HandleNamespace() {
  }

  static void handleNamespace(@NotNull Context context) {
    Context.State state = context.popState();
    context.pushState(state, StateKind.NamespaceFinish);
    // Carbon passes BindingContext::CompileTimeEntityParam, which only matters for parameter lists.
    context.pushState(StateKind.DeclNameAndParams, state.token(), Context.BindingContext.CompileTimeEntityParam);
  }

  static void handleNamespaceFinish(@NotNull Context context) {
    Context.State state = context.popState();
    context.addNodeExpectingDeclSemi(state, NodeKind.Namespace, CbToken.Namespace, /*isDefAllowed=*/false);
  }
}
