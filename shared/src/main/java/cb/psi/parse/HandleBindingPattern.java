package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Port of carbon-lang/toolchain/parse/handle_binding_pattern.cpp: binding patterns, such as
 * {@code x: i32}, {@code T:! type} and {@code ref self: Self}.
 * <p>
 * The state's subtree start is a marker at the start of the binding, which the binding pattern node
 * closes.
 * <p>
 * IDE-specific: Carbon decides about the phase keywords and {@code ref} before the name only after
 * the name and the {@code :}: whether they are redundant or invalid, and whether they wrap the name
 * in a node. Here each keyword is consumed with an open marker before it ({@link
 * Context#markAndConsumeIf}). A wrapper node closes the marker after the name; otherwise the marker
 * is dropped. An error about a keyword is placed before it with {@link Context#errorBefore}.
 */
final class HandleBindingPattern {

  private HandleBindingPattern() {
  }

  /** The keywords before the binding name, as open markers before them; null when absent. */
  private static final class Keywords {
    @Nullable PsiBuilder.Marker templateToken;
    @Nullable PsiBuilder.Marker genericToken;
    @Nullable PsiBuilder.Marker runtimeToken;
    @Nullable PsiBuilder.Marker refToken;
    @Nullable PsiBuilder.Marker misorderedUnusedToken;

    /**
     * Drops the markers which don't become wrapper nodes. The wrappers are closed afterwards, innermost
     * first, as a marker can't be closed while a marker opened after it is open.
     */
    void addWrappers(boolean template, boolean ref, boolean runtime) {
      drop(genericToken);
      drop(misorderedUnusedToken);
      if (!template) drop(templateToken);
      if (!runtime) drop(runtimeToken);
      if (!ref) drop(refToken);
      // Carbon adds TemplateBindingName, then RefBindingName, then RuntimeBindingName, each around the
      // previous node. `template` can't be combined with a `ref` or `runtime` wrapper, which are on
      // runtime bindings only, so the source order of the keywords gives the same nesting.
      if (ref) done(refToken, NodeKind.RefBindingName);
      if (runtime) done(runtimeToken, NodeKind.RuntimeBindingName);
      if (template) done(templateToken, NodeKind.TemplateBindingName);
    }

    void dropAll() {
      addWrappers(false, false, false);
    }

    private static void drop(@Nullable PsiBuilder.Marker marker) {
      if (marker != null) marker.drop();
    }

    private static void done(@Nullable PsiBuilder.Marker marker, @NotNull NodeKind kind) {
      assert marker != null;
      marker.done(kind);
    }
  }

  /**
   * Determines whether a `:` binding is a generic binding, from its contextual default and any
   * explicit phase keyword. `isForm` is true for a `:?` form binding, whose phase is fixed and
   * unaffected by phase keywords.
   * <p>
   * A keyword that is *redundant* with the contextual default is diagnosed here. A keyword that is
   * *invalid* for the context (such as `runtime` on a compile-time entity's parameter) is
   * intentionally not rejected here: the requested phase is honored, and `check` diagnoses the
   * resulting phase as invalid for the context.
   * <p>
   * Returns the phase, and sets {@code redundantModifier[0]}. Carbon: ResolveBindingPhase.
   */
  private static boolean resolveBindingPhase(@NotNull Context context, @NotNull Context.State state, boolean isForm,
                                             @NotNull Keywords keywords, boolean self, boolean @NotNull [] redundantModifier) {
    // `template`/`generic` force a generic binding, `runtime` forces a runtime
    // binding, and otherwise the context's default applies.
    boolean resolvedGeneric;
    if (keywords.templateToken != null || keywords.genericToken != null) {
      resolvedGeneric = true;
    }
    else if (keywords.runtimeToken != null) {
      resolvedGeneric = false;
    }
    else {
      // For `self`, the default is always `runtime` so that `[ref self]` is
      // diagnosed for being in the wrong place, not for being a generic ref
      // binding.
      resolvedGeneric = state.bindingContext() != Context.BindingContext.ExplicitParam && !self;
    }

    // A form binding's phase is fixed, so phase keywords don't apply to it, and
    // there is no point diagnosing a redundant keyword once the binding is
    // already in error.
    if (isForm || state.hasError()) {
      return resolvedGeneric;
    }

    // Diagnose a phase keyword that is redundant with the contextual default. A
    // keyword that is invalid (rather than redundant) is left for `check`.
    if (keywords.genericToken != null && state.bindingContext() != Context.BindingContext.ExplicitParam) {
      context.errorBefore(keywords.genericToken,
                          "`generic` is redundant here; this binding is a checked generic by default");
      redundantModifier[0] = true;
    }
    else if (keywords.runtimeToken != null && state.bindingContext() == Context.BindingContext.ExplicitParam) {
      context.errorBefore(keywords.runtimeToken, "`runtime` is redundant here; this binding is runtime by default");
      redundantModifier[0] = true;
    }
    return resolvedGeneric;
  }

  /** Carbon: the message of ExpectedBindingPattern. */
  private static @NotNull String expectedBindingPatternMessage(boolean expectedName, boolean recoverAsRaw) {
    return "expected " + (expectedName ? "name" : "`:` or `:?`") + " in binding pattern" +
           (recoverAsRaw ? "; prefix reserved word with `r#` to form a valid identifier" : "");
  }

  static void handleBindingPattern(@NotNull Context context) {
    Context.State state = context.popState();

    // Carbon: the on_error lambda handles an invalid pattern introducer for parameters and variables.
    // Its uses are inlined below; each one only reports an error if the state has none yet.

    // Phase keywords and `ref` may precede the name.
    Keywords keywords = new Keywords();
    keywords.templateToken = context.markAndConsumeIf(CbToken.Template);
    keywords.genericToken = context.markAndConsumeIf(CbToken.Generic);
    keywords.runtimeToken = context.markAndConsumeIf(CbToken.Runtime);
    keywords.refToken = context.markAndConsumeIf(CbToken.Ref);

    if (keywords.refToken != null && state.inVarPattern()) {
      context.errorBefore(keywords.refToken, "found `ref` inside `var` pattern");
      state = state.withError();
    }

    // Recover from `unused` written after a phase keyword or `ref` by consuming
    // it and wrapping the binding in `unused`, as if it had been written first.
    // The misordering is diagnosed later, once we know the modifier is itself
    // valid; a redundant or invalid modifier is diagnosed on its own, and we
    // don't stack the ordering error on top of it.
    IElementType misorderedUnusedModifier = CbToken.Unused;
    boolean anyKeyword = keywords.templateToken != null || keywords.genericToken != null ||
                         keywords.runtimeToken != null || keywords.refToken != null;
    if (anyKeyword && context.positionIs(CbToken.Unused)) {
      misorderedUnusedModifier = keywords.templateToken != null ? CbToken.Template
                                 : keywords.genericToken != null ? CbToken.Generic
                                 : keywords.runtimeToken != null ? CbToken.Runtime
                                 : CbToken.Ref;
      // The UnusedPattern node goes around the whole binding.
      PsiBuilder.Marker binding = state.subtreeStart();
      assert binding != null;
      context.pushState(new Context.State(StateKind.FinishUnusedPattern, false, context.position(), binding.precede()));
      keywords.misorderedUnusedToken = context.markAndConsumeIf(CbToken.Unused);
    }

    // The first item should be an identifier, the placeholder `_`, or `self`.
    boolean self = false;
    IElementType kind = context.positionKind();
    if (CbToken.IDENTIFIERS.contains(kind)) {
      context.addLeafNode(NodeKind.IdentifierNameNotBeforeSignature);
    }
    else if (kind == CbToken.SelfValueIdentifier) {
      // Checking will validate where `self` may be declared. Its type may be
      // omitted, in which case it defaults to `Self` (see below).
      self = true;
      context.addLeafNode(NodeKind.SelfValueName);
    }
    else if (kind == CbToken.Underscore) {
      if (state.inFieldShorthandPattern()) {
        context.errorAtPosition("anonymous binding found in struct pattern; use `.field = _: field_type` or " +
                                "`unused field: field_type`");
        state = state.withError();
      }
      context.addLeafNode(NodeKind.UnderscoreName);
    }
    else if (CbToken.WORDS.contains(kind) && HandlePattern.isBindingPatternOperator(context.positionKind(1))) {
      // A word token that is not a valid binding name appeared before the `:`,
      // such as a numeric type literal or a keyword. For error recovery, convert
      // the token to an identifier, as we can be confident that a word in this
      // position was intended to be a declared name.
      if (!state.hasError()) {
        // Carbon turns the word into an identifier token; here the word is wrapped in the error.
        context.addLeafNodeWithError(NodeKind.IdentifierNameNotBeforeSignature,
                                     expectedBindingPatternMessage(true, true));
      }
      else {
        context.addLeafNode(NodeKind.IdentifierNameNotBeforeSignature);
      }
    }
    else {
      // The missing name goes after the modifiers before it. With none, the
      // binding starts at the token found in the name's place.
      if (!state.hasError()) {
        String message = expectedBindingPatternMessage(true, false);
        if (state.token() == context.position()) {
          context.errorAtPosition(message);
        }
        else {
          context.errorAfterPreviousToken(message);
        }
        state = state.withError();
      }
      // Add a placeholder for the name.
      context.addEmptyNode(NodeKind.IdentifierNameNotBeforeSignature);
    }

    IElementType tokenKind = context.positionKind();
    if (!HandlePattern.isBindingPatternOperator(tokenKind)) {
      // TODO (Carbon): We should allow omitting the type in a generic `self` binding.
      if (self && keywords.templateToken == null && keywords.genericToken == null && keywords.runtimeToken == null) {
        // A `self` binding may omit its type; checking supplies the implicit
        // `Self` type. There is no type node, so this produces a
        // `SelfBindingPattern` rather than a `LetBindingPattern`.
        keywords.addWrappers(false, keywords.refToken != null, false);
        context.addNode(state, NodeKind.SelfBindingPattern);
        if (state.hasError()) {
          context.returnErrorOnState();
        }
        return;
      }
      if (!state.hasError()) {
        context.errorAfterPreviousToken(expectedBindingPatternMessage(false, false));
        state = state.withError();
      }
      keywords.dropAll();
      // Add a substitute for the identifier name and virtual type-start nodes.
      context.addInvalidParse();
      context.addInvalidParse();
      context.pushState(state, StateKind.BindingPatternFinishAsRegular);
      return;
    }

    // TODO (Carbon): `:?` introduces a form binding, from pending proposal #5389; proposal
    // #7254 suggests replacing it with a `fwd` binding modifier. Until then form
    // bindings are handled inline here, and are unaffected by phase keywords and
    // contextual defaults.
    boolean isForm = tokenKind == CbToken.ColonQuestion;
    boolean[] redundantModifier = {false};
    boolean resolvedGeneric = resolveBindingPhase(context, state, isForm, keywords, self, redundantModifier);

    // `template` and `ref` wrap the binding name, and each is only meaningful on
    // a particular kind of binding: `template` on a generic binding, and `ref` on
    // a runtime `:` binding. Using one elsewhere is diagnosed and marks the
    // binding as errored; we skip its wrapper node rather than attach it to a
    // binding that can't hold it, which would leave the parse tree malformed.
    boolean templateNode = false;
    if (keywords.templateToken != null) {
      if (isForm || !resolvedGeneric) {
        if (!state.hasError()) {
          context.errorBefore(keywords.templateToken, "`template` is only allowed on a generic binding");
        }
        state = state.withError();
      }
      else {
        templateNode = true;
      }
    }

    boolean refNode = false;
    if (keywords.refToken != null) {
      if (isForm || resolvedGeneric) {
        if (!state.hasError()) {
          context.errorBefore(keywords.refToken, "`ref` is only allowed on a runtime binding");
        }
        state = state.withError();
      }
      else {
        refNode = true;
      }
    }

    // Preserve an explicit `runtime` keyword as a node wrapping the binding name,
    // so its token is accounted for and `check` sees that the phase was written.
    // It applies only to a runtime `:` binding; on a generic or form binding the
    // keyword doesn't set the phase and any misuse is diagnosed separately, so no
    // node is added there.
    boolean runtimeNode = keywords.runtimeToken != null && !isForm && !resolvedGeneric;

    // Now diagnose a misordered `unused` (recovered above), but only for an
    // otherwise-valid modifier: a redundant modifier sets `redundantModifier`,
    // and an invalid `template`/`ref` sets `hasError`. Mark the binding in error
    // once diagnosed, since recovery reordered the tokens the user wrote.
    if (keywords.misorderedUnusedToken != null && !redundantModifier[0] && !state.hasError()) {
      context.errorBefore(keywords.misorderedUnusedToken,
                          "`unused` must be written before `" + Context.spelling(misorderedUnusedModifier) + "`");
      state = state.withError();
    }

    keywords.addWrappers(templateNode, refNode, runtimeNode);

    StateKind finishKind;
    if (isForm) {
      finishKind = StateKind.BindingPatternFinishAsForm;
    }
    else if (resolvedGeneric) {
      finishKind = StateKind.BindingPatternFinishAsGeneric;
    }
    else {
      finishKind = StateKind.BindingPatternFinishAsRegular;
    }

    // Use the `:` or `:?` for the root node.
    state = state.withToken(context.position());
    // Add a virtual node before the binding's type expression.
    context.addLeafNode(!isForm && resolvedGeneric ? NodeKind.CompileTimeBindingPatternTypeStart
                                                   : NodeKind.BindingPatternTypeStart);
    context.pushState(state, finishKind);
    context.pushStateForExpr(PrecedenceGroup.forType());
  }

  /** Handles BindingPatternFinishAs(Generic|Regular|Form). */
  private static void handleBindingPatternFinish(@NotNull Context context, @NotNull StateKind finishKind) {
    Context.State state = context.popState();

    NodeKind nodeKind;
    if (state.inVarPattern()) {
      nodeKind = state.inFieldShorthandPattern() ? NodeKind.StructPatternFieldVarBindingPattern
                                                 : NodeKind.VarBindingPattern;
      if (finishKind != StateKind.BindingPatternFinishAsRegular) {
        context.errorAtPosition("found " + (finishKind == StateKind.BindingPatternFinishAsGeneric ? "generic" : "`:?`") +
                                " binding inside `var` pattern");
        state = state.withError();
      }
    }
    else {
      if (state.inFieldShorthandPattern() && finishKind != StateKind.BindingPatternFinishAsRegular) {
        context.errorAtPosition("found " + (finishKind == StateKind.BindingPatternFinishAsGeneric ? "generic" : "`:?`") +
                                " binding as shorthand struct pattern element");
        state = state.withError();
      }
      nodeKind = switch (finishKind) {
        case BindingPatternFinishAsGeneric -> NodeKind.CompileTimeBindingPattern;
        case BindingPatternFinishAsRegular -> state.inFieldShorthandPattern()
                                              ? NodeKind.StructPatternFieldLetBindingPattern
                                              : NodeKind.LetBindingPattern;
        case BindingPatternFinishAsForm -> NodeKind.FormBindingPattern;
        default -> throw new IllegalStateException("Unexpected StateKind " + finishKind);
      };
    }

    context.addNode(state, nodeKind);

    // Propagate errors to the parent state so that they can take different
    // actions on invalid patterns.
    if (state.hasError()) {
      context.returnErrorOnState();
    }
  }

  static void handleBindingPatternFinishAsGeneric(@NotNull Context context) {
    handleBindingPatternFinish(context, StateKind.BindingPatternFinishAsGeneric);
  }

  static void handleBindingPatternFinishAsRegular(@NotNull Context context) {
    handleBindingPatternFinish(context, StateKind.BindingPatternFinishAsRegular);
  }

  static void handleBindingPatternFinishAsForm(@NotNull Context context) {
    handleBindingPatternFinish(context, StateKind.BindingPatternFinishAsForm);
  }
}
