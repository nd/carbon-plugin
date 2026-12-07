package cb.psi.parse;

import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_type.cpp.
 */
final class HandleType {

  private HandleType() {
  }

  private static void handleTypeAfterIntroducer(@NotNull Context context, @NotNull StateKind afterParamsStateKind) {
    Context.State state = context.popState();
    context.pushState(state, afterParamsStateKind);
    // Carbon passes BindingContext::CompileTimeEntityParam, which only matters for parameter lists.
    context.pushState(StateKind.DeclNameAndParams, state.token(), Context.BindingContext.CompileTimeEntityParam);
  }

  static void handleTypeAfterIntroducerAsClass(@NotNull Context context) {
    handleTypeAfterIntroducer(context, StateKind.DeclOrDefinitionAsClass);
  }

  static void handleTypeAfterIntroducerAsInterface(@NotNull Context context) {
    handleTypeAfterIntroducer(context, StateKind.DeclOrDefinitionAsInterface);
  }

  static void handleTypeAfterIntroducerAsNamedConstraint(@NotNull Context context) {
    handleTypeAfterIntroducer(context, StateKind.DeclOrDefinitionAsNamedConstraint);
  }
}
