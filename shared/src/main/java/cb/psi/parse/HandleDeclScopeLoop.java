package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Port of carbon-lang/toolchain/parse/handle_decl_scope_loop.cpp.
 */
final class HandleDeclScopeLoop {

  private HandleDeclScopeLoop() {
  }

  // Carbon: FinishAndSkipInvalidDecl.
  private static void finishAndSkipInvalidDecl(@NotNull Context context, @NotNull Context.State state) {
    // Output an invalid parse subtree including everything up to the next `;` or end of line.
    //
    // Carbon replaces the placeholder with an InvalidParseStart node; here the open subtree marker
    // already marks the start.
    context.skipPastLikelyEnd(context.position());
    context.addNode(state, NodeKind.InvalidParseSubtree);
  }

  // Carbon: HandleUnrecognizedDecl.
  private static void handleUnrecognizedDecl(@NotNull Context context, @NotNull Context.State state) {
    context.errorAtPosition("unrecognized declaration introducer");
    finishAndSkipInvalidDecl(context, state);
  }

  // Carbon: ApplyIntroducer.
  private static void applyIntroducer(@NotNull Context context, @NotNull Context.State state,
                                      @NotNull NodeKind introducerKind, @NotNull StateKind nextStateKind) {
    // Carbon replaces the placeholder node with the introducer node. In PSI the introducer node can
    // only be at the introducer token, which is after the modifiers.
    context.addLeafNode(introducerKind);
    // Reuse state here to retain its subtree start.
    context.pushState(state, nextStateKind);
  }

  // Carbon: DeclContextKind. Selects the column of the introducer table.
  enum DeclContextKind {
    RegularContext,
    ClassContext,
    InterfaceContext,
  }

  // Carbon: DeclIntroducerKind.
  private enum DeclIntroducerKind {
    Unrecognized,
    PackagingDecl,
    NonPackagingDecl,
  }

  // Carbon: DeclIntroducerInfo.
  private record DeclIntroducerInfo(@NotNull DeclIntroducerKind introducerKind,
                                    @Nullable NodeKind nodeKind,
                                    @Nullable StateKind stateKind) {
  }

  private static final DeclIntroducerInfo UNRECOGNIZED =
    new DeclIntroducerInfo(DeclIntroducerKind.Unrecognized, null, null);

  // Carbon: the DeclIntroducers table.
  private static @NotNull DeclIntroducerInfo declIntroducer(@Nullable IElementType token, @NotNull DeclContextKind contextKind) {
    if (token == CbToken.Package) {
      return packaging(NodeKind.PackageIntroducer, StateKind.Package);
    }
    if (token == CbToken.Library) {
      return packaging(NodeKind.LibraryIntroducer, StateKind.Library);
    }
    if (token == CbToken.Import) {
      return packaging(NodeKind.ImportIntroducer, StateKind.Import);
    }
    if (token == CbToken.Alias) {
      return nonPackaging(NodeKind.AliasIntroducer, StateKind.Alias);
    }
    if (token == CbToken.Class) {
      return nonPackaging(NodeKind.ClassIntroducer, StateKind.TypeAfterIntroducerAsClass);
    }
    if (token == CbToken.Constraint) {
      return nonPackaging(NodeKind.NamedConstraintIntroducer, StateKind.TypeAfterIntroducerAsNamedConstraint);
    }
    if (token == CbToken.Interface) {
      return nonPackaging(NodeKind.InterfaceIntroducer, StateKind.TypeAfterIntroducerAsInterface);
    }
    if (token == CbToken.Let) {
      return contextKind == DeclContextKind.InterfaceContext
             ? nonPackaging(NodeKind.AssociatedConstantIntroducer, StateKind.AssociatedConstant)
             : nonPackaging(NodeKind.LetIntroducer, StateKind.Let);
    }
    if (token == CbToken.Var) {
      // `var` isn't an introducer in an interface.
      return contextKind == DeclContextKind.InterfaceContext
             ? UNRECOGNIZED
             : nonPackaging(NodeKind.VariableIntroducer, StateKind.VarAsRegular);
    }
    if (token == CbToken.Export) {
      return nonPackaging(NodeKind.ExportIntroducer, StateKind.ExportName);
    }
    if (token == CbToken.Impl) {
      return nonPackaging(NodeKind.ImplIntroducer, StateKind.ImplAfterIntroducer);
    }
    if (token == CbToken.Where) {
      return nonPackaging(NodeKind.WhereAssignmentIntroducer, StateKind.WhereAssignment);
    }
    if (token == CbToken.Fn) {
      return nonPackaging(NodeKind.FunctionIntroducer, StateKind.FunctionIntroducer);
    }
    if (token == CbToken.Namespace) {
      return nonPackaging(NodeKind.NamespaceStart, StateKind.Namespace);
    }
    if (token == CbToken.Adapt) {
      return nonPackaging(NodeKind.AdaptIntroducer, StateKind.AdaptAfterIntroducer);
    }
    if (token == CbToken.Base) {
      return nonPackaging(NodeKind.BaseIntroducer, StateKind.BaseAfterIntroducer);
    }
    if (token == CbToken.Choice) {
      return nonPackaging(NodeKind.ChoiceIntroducer, StateKind.ChoiceIntroducer);
    }
    if (token == CbToken.Friend) {
      return nonPackaging(NodeKind.FriendIntroducer, StateKind.FriendDecl);
    }
    if (token == CbToken.MatchFirst) {
      return nonPackaging(NodeKind.MatchFirstIntroducer, StateKind.MatchFirst);
    }
    if (token == CbToken.Observe) {
      return nonPackaging(NodeKind.ObserveIntroducer, StateKind.ObserveAfterIntroducer);
    }
    if (token == CbToken.Require) {
      return nonPackaging(NodeKind.RequireIntroducer, StateKind.RequireAfterIntroducer);
    }
    if (token == CbToken.Inline) {
      return nonPackaging(NodeKind.InlineIntroducer, StateKind.InlineDeclAfterIntroducer);
    }
    return UNRECOGNIZED;
  }

  private static @NotNull DeclIntroducerInfo nonPackaging(@NotNull NodeKind nodeKind, @NotNull StateKind stateKind) {
    return new DeclIntroducerInfo(DeclIntroducerKind.NonPackagingDecl, nodeKind, stateKind);
  }

  /**
   * Plugin-only: whether the token can only start a declaration: an introducer or a modifier. Used
   * by unported handlers to avoid skipping into the next declaration. {@code package} is excluded, as
   * {@code package.Name} is an expression.
   */
  static boolean startsDeclaration(@Nullable IElementType token) {
    if (token == CbToken.Package) {
      return false;
    }
    return declIntroducer(token, DeclContextKind.RegularContext) != UNRECOGNIZED || NodeKind.isTokenModifier(token) || token == CbToken.Extern;
  }

  private static @NotNull DeclIntroducerInfo packaging(@NotNull NodeKind nodeKind, @NotNull StateKind stateKind) {
    return new DeclIntroducerInfo(DeclIntroducerKind.PackagingDecl, nodeKind, stateKind);
  }

  // Carbon: TryHandleAsDecl.
  //
  // Not ported: tracking of the packaging state (whether `package` and `import` are allowed here).
  // That only produces diagnostics, which the IDE reports from an annotator instead.
  private static boolean tryHandleAsDecl(@NotNull Context context, @NotNull Context.State state, boolean sawModifier,
                                         @NotNull DeclContextKind declContextKind) {
    DeclIntroducerInfo info = declIntroducer(context.positionKind(), declContextKind);

    if (info.introducerKind() == DeclIntroducerKind.Unrecognized) {
      // A `;` with no modifiers is an empty declaration.
      if (!sawModifier && context.consumeIf(CbToken.Semi)) {
        context.addNode(state, NodeKind.EmptyDecl);
        return true;
      }
      return false;
    }

    assert info.nodeKind() != null && info.stateKind() != null;
    applyIntroducer(context, state, info.nodeKind(), info.stateKind());
    return true;
  }

  // Carbon: ResolveAmbiguousTokenAsDeclaration.
  //
  // Returns true if the current token is an introducer which may also be a modifier, and here it is
  // the introducer.
  private static boolean resolveAmbiguousTokenAsDeclaration(@NotNull Context context, @Nullable IElementType positionKind) {
    if (positionKind != CbToken.Base &&
        positionKind != CbToken.Export &&
        positionKind != CbToken.Extend &&
        positionKind != CbToken.Impl) {
      return false;
    }

    // This is an ambiguous token, so now we check what the next token is.
    IElementType next = context.positionKind(1);
    if (next == CbToken.Adapt ||
        next == CbToken.Alias ||
        next == CbToken.Class ||
        next == CbToken.Constraint ||
        next == CbToken.Extern ||
        next == CbToken.Fn ||
        next == CbToken.Import ||
        next == CbToken.Inline ||
        next == CbToken.Interface ||
        next == CbToken.Let ||
        next == CbToken.Library ||
        next == CbToken.Namespace ||
        next == CbToken.Require ||
        next == CbToken.Var ||
        next == CbToken.Where ||
        NodeKind.isTokenModifier(next)) {
      return false;
    }
    if (next == CbToken.Package) {
      // `package.foo` is an expression; any other token after `package` is a `package` introducer.
      return context.positionKind(2) == CbToken.Period;
    }
    return true;
  }

  // Carbon: TryHandleAsModifier.
  private static boolean tryHandleAsModifier(@NotNull Context context) {
    IElementType positionKind = context.positionKind();
    if (resolveAmbiguousTokenAsDeclaration(context, positionKind)) {
      return false;
    }

    NodeKind modifier = NodeKind.tokenModifier(positionKind);
    if (modifier != null) {
      context.addLeafNode(modifier);
      return true;
    }

    if (positionKind == CbToken.Extern) {
      PsiBuilder.Marker externStart = context.builder().mark();
      context.consume();
      if (context.positionIs(CbToken.Library)) {
        // `extern library <owning_library>` syntax.
        context.parseLibrarySpecifier(/*acceptDefault=*/true);
        // TODO: Consider error recovery when a non-declaration token is next, like a typo of the
        // library name.
        externStart.done(NodeKind.ExternModifierWithLibrary);
      }
      else {
        // `extern` syntax without a library.
        externStart.done(NodeKind.ExternModifier);
      }
      return true;
    }

    return false;
  }

  // Carbon: HandleDecl(Context&, DeclContextKind).
  private static void handleDecl(@NotNull Context context, @NotNull DeclContextKind declContextKind) {
    Context.State state = context.popState();

    // Carbon adds a placeholder node, to be replaced by the declaration introducer once it is found.
    // Here the subtree start marker plays that role: whichever node ends the declaration closes it.
    state = state.withSubtreeStart(context.builder().mark());

    boolean sawModifier = false;
    while (tryHandleAsModifier(context)) {
      sawModifier = true;
    }
    if (!tryHandleAsDecl(context, state, sawModifier, declContextKind)) {
      handleUnrecognizedDecl(context, state);
    }
  }

  static void handleDeclAsClass(@NotNull Context context) {
    handleDecl(context, DeclContextKind.ClassContext);
  }

  static void handleDeclAsInterface(@NotNull Context context) {
    handleDecl(context, DeclContextKind.InterfaceContext);
  }

  static void handleDeclAsRegular(@NotNull Context context) {
    handleDecl(context, DeclContextKind.RegularContext);
  }

  // Carbon: HandleDeclScopeLoop(Context&, StateKind).
  private static void handleDeclScopeLoop(@NotNull Context context, @NotNull StateKind declStateKind) {
    // This maintains the current state unless we're at the end of the scope.
    if (context.positionIs(CbToken.CloseCurlyBrace) || context.atEnd()) {
      // This is the end of the scope, so the loop state ends.
      context.popAndDiscardState();
      return;
    }

    context.pushState(declStateKind);
  }

  static void handleDeclScopeLoopAsClass(@NotNull Context context) {
    handleDeclScopeLoop(context, StateKind.DeclAsClass);
  }

  static void handleDeclScopeLoopAsInterface(@NotNull Context context) {
    handleDeclScopeLoop(context, StateKind.DeclAsInterface);
  }

  static void handleDeclScopeLoopAsRegular(@NotNull Context context) {
    handleDeclScopeLoop(context, StateKind.DeclAsRegular);
  }
}
