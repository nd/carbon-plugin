package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/handle_decl_name_and_params.cpp.
 * <p>
 * Node structure: Carbon adds a name qualifier after the name, bracketed by the name node. In PSI
 * the qualifier is a marker which {@link PsiBuilder.Marker#precede() precedes} the finished name
 * marker, so the qualifier encloses the name, any parameters and the {@code .}.
 */
final class HandleDeclNameAndParams {

  private HandleDeclNameAndParams() {
  }

  // Determines the binding context for an explicit `()` parameter list beginning
  // at the current position. A list that is a name qualifier (its matched `)` is
  // immediately followed by `.`) names a compile-time entity, so its parameters
  // use the compile-time-entity context; otherwise the list uses the enclosing
  // declaration's default `decl_context`.
  //
  // IDE-specific: Carbon jumps to the matched `)`; here the group is skipped and rolled back.
  private static @NotNull Context.BindingContext explicitParamListContext(@NotNull Context context,
                                                                          @NotNull Context.BindingContext declContext) {
    // A compile-time entity's parameters are compile-time whether or not this
    // list is a name qualifier, so there is no need to look ahead for the `.`.
    if (declContext == Context.BindingContext.CompileTimeEntityParam) {
      return declContext;
    }
    PsiBuilder.Marker probe = context.builder().mark();
    context.skipMatchingGroup();
    boolean period = context.positionIs(CbToken.Period);
    probe.rollbackTo();
    return period ? Context.BindingContext.CompileTimeEntityParam : declContext;
  }

  /** Pushes a parameter list state, with an open marker at the opening bracket. */
  private static void pushParamList(@NotNull Context context, @NotNull StateKind kind,
                                    @NotNull Context.BindingContext bindingContext) {
    context.pushStateForPattern(kind, Context.PatternFlags.DEFAULT.withBindingContext(bindingContext),
                                PrecedenceGroup.forTopLevelExpr(), /*subtreeStart=*/true);
  }

  // Carbon: HandleName.
  //
  // `nameStart` is an open marker before the name token, which is already consumed. It becomes the
  // name node; which kind depends on what follows the name.
  private static void handleName(@NotNull Context context, @NotNull Context.State state, @NotNull PsiBuilder.Marker nameStart,
                                 @NotNull NodeKind notBeforeParamsKind,
                                 @NotNull NodeKind notBeforeParamsQualifierKind,
                                 @NotNull NodeKind beforeParamsKind) {
    IElementType kind = context.positionKind();
    if (kind == CbToken.Period) {
      nameStart.done(notBeforeParamsKind);
      PsiBuilder.Marker qualifier = nameStart.precede();
      context.consume();
      qualifier.done(notBeforeParamsQualifierKind);
      // Carry the declaration's binding context across the qualified name so
      // the final parameter list uses the declaration's default phase.
      context.pushState(StateKind.DeclNameAndParams, context.position(), state.bindingContext());
    }
    else if (kind == CbToken.OpenSquareBracket) {
      nameStart.done(beforeParamsKind);
      // Carbon's state.subtree_start is the name node here, which a qualifier with parameters is
      // bracketed by. PSI needs that qualifier opened before the name, so it is opened now and
      // dropped in DeclNameAndParamsAfterParams if no `.` follows.
      context.pushState(state.withKind(StateKind.DeclNameAndParamsAfterImplicit).withSubtreeStart(nameStart.precede()));
      pushParamList(context, StateKind.PatternListAsImplicit, Context.BindingContext.DeducedParam);
    }
    else if (kind == CbToken.OpenParen) {
      nameStart.done(beforeParamsKind);
      context.pushState(state.withKind(StateKind.DeclNameAndParamsAfterParams).withSubtreeStart(nameStart.precede()));
      pushParamList(context, StateKind.PatternListAsExplicit, explicitParamListContext(context, state.bindingContext()));
    }
    else if (kind == CbToken.MinusGreater || kind == CbToken.MinusGreaterQuestion) {
      nameStart.done(beforeParamsKind);
    }
    else {
      nameStart.done(notBeforeParamsKind);
    }
  }

  private static void handleIdentifierName(@NotNull Context context, @NotNull Context.State state, @NotNull PsiBuilder.Marker nameStart) {
    handleName(context, state, nameStart,
               NodeKind.IdentifierNameNotBeforeSignature,
               NodeKind.IdentifierNameQualifierWithoutParams,
               NodeKind.IdentifierNameMaybeBeforeSignature);
  }

  static void handleDeclNameAndParams(@NotNull Context context) {
    Context.State state = context.popState();

    if (CbToken.IDENTIFIERS.contains(context.positionKind())) {
      PsiBuilder.Marker nameStart = context.builder().mark();
      context.consume();
      handleIdentifierName(context, state, nameStart);
      return;
    }

    // A word that can't be a name, followed by a token that can follow one, was most likely meant as
    // the name, and is what the message is about. Otherwise the name is missing, and goes after the
    // token before it.
    //
    // IDE-specific: the word must also continue the declaration's line, as in
    // HandleImportAndPackage. A word starting the next line is more likely the next declaration.
    IElementType next = context.positionKind(1);
    boolean recoverAsRaw = CbToken.WORDS.contains(context.positionKind()) &&
                           (next == CbToken.Period ||
                            next == CbToken.OpenSquareBracket ||
                            next == CbToken.OpenParen ||
                            next == CbToken.MinusGreater ||
                            next == CbToken.MinusGreaterQuestion ||
                            next == CbToken.Semi ||
                            next == CbToken.OpenCurlyBrace ||
                            next == CbToken.Equal) &&
                           context.positionContinues(state.token());

    // A state pushed after a `.` has the name's position as its token; the first name's state has the
    // declaration's first token. Note that the message names the declaration's first token, which is
    // a modifier if there is one: Carbon reports `impl class` as "`impl` introducer should be followed
    // by a name".
    String message = state.token() == context.position()
                     ? "`.` should be followed by a name"
                     : "`" + Context.spelling(context.tokenKind(state.token())) + "` introducer should be followed by a name";
    if (recoverAsRaw) {
      message += "; prefix reserved word with `r#` to form a valid identifier";
      // Carbon turns the word into an identifier token; here the word is wrapped in the error.
      PsiBuilder.Marker nameStart = context.builder().mark();
      PsiBuilder.Marker error = context.builder().mark();
      context.consume();
      error.error(message);
      handleIdentifierName(context, state, nameStart);
      return;
    }

    context.errorAfterPreviousToken(message);
    context.returnErrorOnState();
    context.addInvalidParse();
  }

  static void handleDeclNameAndParamsAfterImplicit(@NotNull Context context) {
    Context.State state = context.popState();

    context.pushState(state, StateKind.DeclNameAndParamsAfterParams);

    if (!context.positionIs(CbToken.OpenParen)) {
      return;
    }

    pushParamList(context, StateKind.PatternListAsExplicit, explicitParamListContext(context, state.bindingContext()));
  }

  static void handleDeclNameAndParamsAfterParams(@NotNull Context context) {
    Context.State state = context.popState();
    PsiBuilder.Marker qualifier = state.subtreeStart();
    assert qualifier != null;

    if (context.consumeIf(CbToken.Period)) {
      qualifier.done(NodeKind.IdentifierNameQualifierWithParams);
      context.pushState(StateKind.DeclNameAndParams, context.position(), state.bindingContext());
    }
    else {
      // Not a qualifier after all.
      qualifier.drop();
    }
  }
}
