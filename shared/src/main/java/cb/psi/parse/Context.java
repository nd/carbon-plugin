package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.lang.WhitespacesBinders;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Parser context, a port of carbon-lang/toolchain/parse/context.h.
 * <p>
 * Holds the explicit state stack that drives parsing instead of recursion. Handlers pop their own
 * state, consume tokens, add nodes, and push the states that should run next. States are executed
 * in LIFO order, so a handler pushes its "finish" state first and its sub-states after.
 * <p>
 * Differences from Carbon:
 * <ul>
 *   <li>Tokens are read from a {@link PsiBuilder} which skips whitespace and comments, so a "position"
 *   is the builder's current token, and there is no FileStart/FileEnd token.</li>
 *   <li>Nodes are created with PsiBuilder markers instead of appending to a postorder array. A leaf
 *   node is a marker around one token. A node with children is a marker opened where the subtree
 *   starts, kept in {@link State#subtreeStart}, and closed when Carbon adds the node.</li>
 *   <li>Diagnostics are PsiBuilder error elements at the current position, so they can't be attached
 *   to an earlier token.</li>
 * </ul>
 */
public final class Context {

  /**
   * Used to track state on the state stack. Mirrors Context::State in context.h.
   * <p>
   * Carbon copies states by value and modifies the copy:
   * {@code auto state = PopState(); state.has_error = true; PushState(state);}.
   * Here states are immutable; the {@code withXxx} methods return a modified copy.
   *
   * @param kind         the state.
   * @param hasError     set when an error was found and contextual error recovery may be needed.
   * @param token        a token providing context for the subtree, usually its first token. Stored as
   *                     the builder's raw token index (which counts whitespace and comments too).
   * @param subtreeStart Carbon's subtree_start: an open marker at the start of the subtree which this
   *                     state will finish with {@link #addNode}. Null for states that don't own a
   *                     node. Copies of a state share the marker, the same way copies of a Carbon
   *                     state share the subtree_start position.
   * @param ambientPrecedence how an expression should interact with outside context: operators with
   *                     a lower precedence end the expression.
   * @param lhsPrecedence the precedence of the operator whose expression is the left-hand side of the
   *                     next operator.
   * @param pattern      Carbon's pattern fields: in_var_pattern, in_unused_pattern,
   *                     in_field_shorthand_pattern and binding_context.
   */
  public record State(@NotNull StateKind kind, boolean hasError, int token, @Nullable PsiBuilder.Marker subtreeStart,
                      @NotNull PrecedenceGroup ambientPrecedence, @NotNull PrecedenceGroup lhsPrecedence,
                      @NotNull PatternFlags pattern) {

    /** A state with Carbon's default precedences and pattern fields. */
    public State(@NotNull StateKind kind, boolean hasError, int token, @Nullable PsiBuilder.Marker subtreeStart) {
      this(kind, hasError, token, subtreeStart, PrecedenceGroup.forTopLevelExpr(), PrecedenceGroup.forTopLevelExpr(),
           PatternFlags.DEFAULT);
    }

    public State(@NotNull StateKind kind, boolean hasError, int token, @Nullable PsiBuilder.Marker subtreeStart,
                 @NotNull PrecedenceGroup ambientPrecedence, @NotNull PrecedenceGroup lhsPrecedence) {
      this(kind, hasError, token, subtreeStart, ambientPrecedence, lhsPrecedence, PatternFlags.DEFAULT);
    }

    /** Set when parsing a pattern inside a `var`. */
    public boolean inVarPattern() {
      return pattern.inVarPattern();
    }

    /** Set when parsing a pattern inside `unused`. */
    public boolean inUnusedPattern() {
      return pattern.inUnusedPattern();
    }

    /** Set when parsing a shorthand field of a struct pattern, `{a: i32}`. */
    public boolean inFieldShorthandPattern() {
      return pattern.inFieldShorthandPattern();
    }

    /** The context which decides the default phase of a `:` binding. */
    public @NotNull BindingContext bindingContext() {
      return pattern.bindingContext();
    }

    public @NotNull State withKind(@NotNull StateKind kind) {
      return new State(kind, hasError, token, subtreeStart, ambientPrecedence, lhsPrecedence, pattern);
    }

    public @NotNull State withError() {
      return withHasError(true);
    }

    public @NotNull State withHasError(boolean hasError) {
      return hasError == this.hasError ? this : new State(kind, hasError, token, subtreeStart, ambientPrecedence, lhsPrecedence, pattern);
    }

    public @NotNull State withToken(int token) {
      return new State(kind, hasError, token, subtreeStart, ambientPrecedence, lhsPrecedence, pattern);
    }

    public @NotNull State withSubtreeStart(@Nullable PsiBuilder.Marker subtreeStart) {
      return new State(kind, hasError, token, subtreeStart, ambientPrecedence, lhsPrecedence, pattern);
    }

    public @NotNull State withLhsPrecedence(@NotNull PrecedenceGroup lhsPrecedence) {
      return new State(kind, hasError, token, subtreeStart, ambientPrecedence, lhsPrecedence, pattern);
    }

    @Override
    public String toString() {
      return kind + " @" + token + " hasError=" + hasError;
    }
  }

  /** The context of a binding pattern, which decides whether a `:` binding is generic by default. */
  public enum BindingContext {
    // An explicit `()` parameter of a function, or a local binding
    // (`let`/`var`/`for`/`match`). Runtime by default.
    ExplicitParam,
    // A deduced `[]` parameter, whether of a function, a compile-time entity, or
    // an `impl`'s `forall`. Checked generic by default.
    DeducedParam,
    // An explicit `()` parameter of a compile-time entity (such as a `class`), or
    // of a parameterized name qualifier. Checked generic by default.
    CompileTimeEntityParam,
  }

  /**
   * Carbon's pattern fields of a state, grouped so that copying a state doesn't list them one by one.
   */
  public record PatternFlags(boolean inVarPattern, boolean inUnusedPattern, boolean inFieldShorthandPattern,
                             @NotNull BindingContext bindingContext) {
    public static final PatternFlags DEFAULT = new PatternFlags(false, false, false, BindingContext.ExplicitParam);

    public @NotNull PatternFlags withInVarPattern(boolean value) {
      return new PatternFlags(value, inUnusedPattern, inFieldShorthandPattern, bindingContext);
    }

    public @NotNull PatternFlags withInUnusedPattern(boolean value) {
      return new PatternFlags(inVarPattern, value, inFieldShorthandPattern, bindingContext);
    }

    public @NotNull PatternFlags withInFieldShorthandPattern(boolean value) {
      return new PatternFlags(inVarPattern, inUnusedPattern, value, bindingContext);
    }

    public @NotNull PatternFlags withBindingContext(@NotNull BindingContext value) {
      return new PatternFlags(inVarPattern, inUnusedPattern, inFieldShorthandPattern, value);
    }
  }

  /** Carbon: ListTokenKind, what ConsumeListToken found. */
  public enum ListTokenKind { Comma, Close, CommaClose }

  private final PsiBuilder myBuilder;
  private final ArrayList<State> myStateStack = new ArrayList<>();
  /** For each placeholder's marker, the open marker right after its token. See {@link #addPlaceholderNode}. */
  private final Map<PsiBuilder.Marker, PsiBuilder.Marker> myPlaceholderEnds = new HashMap<>();

  public Context(@NotNull PsiBuilder builder) {
    myBuilder = builder;
  }

  public @NotNull PsiBuilder builder() {
    return myBuilder;
  }

  // ---- State stack ----

  public boolean isStateStackEmpty() {
    return myStateStack.isEmpty();
  }

  public @NotNull State topState() {
    return myStateStack.getLast();
  }

  /** Pushes a new state with the current position as its token. */
  public void pushState(@NotNull StateKind kind) {
    myStateStack.add(new State(kind, false, position(), null));
  }

  /** Pushes a new state with the given token. Carbon: PushState(kind, token). */
  public void pushState(@NotNull StateKind kind, int token) {
    myStateStack.add(new State(kind, false, token, null));
  }

  /**
   * Pushes a new state with an open marker at the current position as its subtree start, for a state
   * which will add a node around nodes added after it.
   */
  public void pushStateWithSubtreeStart(@NotNull StateKind kind) {
    myStateStack.add(new State(kind, false, position(), myBuilder.mark()));
  }

  /**
   * Pushes a new state with the given token and an open marker at the current position. Used where
   * Carbon pushes a state with a token it has already consumed, and the node must not contain it.
   */
  public void pushStateWithSubtreeStart(@NotNull StateKind kind, int token) {
    myStateStack.add(new State(kind, false, token, myBuilder.mark()));
  }

  /** Pushes a new expression state with the default ambient precedence. Carbon: PushState(StateKind::Expr). */
  public void pushStateForExpr() {
    pushStateForExpr(PrecedenceGroup.forTopLevelExpr());
  }

  /** Pushes a new expression state with specific precedence. Carbon: PushStateForExpr. */
  public void pushStateForExpr(@NotNull PrecedenceGroup ambientPrecedence) {
    myStateStack.add(new State(StateKind.Expr, false, position(), null, ambientPrecedence, PrecedenceGroup.forTopLevelExpr()));
  }

  /**
   * Pushes a new state with detailed precedence for expression resume states. Carbon:
   * PushStateForExprLoop.
   * <p>
   * The state's subtree start is an open marker at the start of the expression. An operator node,
   * added when the expression continues with an operator, closes it around the operands, and the
   * state continues with a new marker which precedes it. When the expression doesn't continue, the
   * marker is dropped: the expression is the node already added. See {@link #wrapPrecedingNodes}.
   */
  public void pushStateForExprLoop(@NotNull StateKind kind, @NotNull PrecedenceGroup ambientPrecedence,
                                   @NotNull PrecedenceGroup lhsPrecedence) {
    myStateStack.add(new State(kind, false, position(), myBuilder.mark(), ambientPrecedence, lhsPrecedence));
  }

  /**
   * IDE-specific: for a state whose subtree start is an open marker at the start of an expression,
   * returns a copy of the state whose marker precedes the original one, and the original one, which
   * the caller closes around the nodes added so far.
   * <p>
   * Carbon adds a node like MemberAccessExpr after its children in postorder, and the node's first
   * child is the expression which was already parsed. A PsiBuilder node can't be opened after its
   * children, so the state keeps a marker open at the start of the expression: closing it adds the
   * node around everything since that start, and {@link PsiBuilder.Marker#precede()} opens the marker
   * for the next node, which will contain this one.
   */
  public @NotNull State wrapPrecedingNodes(@NotNull State state) {
    PsiBuilder.Marker start = state.subtreeStart();
    assert start != null : "State " + state + " has no subtree start";
    return state.withSubtreeStart(start.precede());
  }

  /**
   * IDE-specific: drops the open marker of a state which ends without adding its node. Carbon has
   * nothing to clean up, as its subtree start is just a position.
   */
  public void dropSubtreeStart(@NotNull State state) {
    PsiBuilder.Marker start = state.subtreeStart();
    assert start != null : "State " + state + " has no subtree start";
    start.drop();
  }

  /**
   * Pushes a new state with a specific token and binding context. Used when starting a parameter list
   * whose bindings have a non-default phase, or when carrying a declaration's binding context across a
   * qualified name. Carbon: PushState(kind, token, binding_context).
   */
  public void pushState(@NotNull StateKind kind, int token, @NotNull BindingContext bindingContext) {
    myStateStack.add(new State(kind, false, token, null, PrecedenceGroup.forTopLevelExpr(),
                               PrecedenceGroup.forTopLevelExpr(), PatternFlags.DEFAULT.withBindingContext(bindingContext)));
  }

  /**
   * Pushes a new state for handling a pattern. Carbon: PushStateForPattern.
   * <p>
   * IDE-specific: with {@code subtreeStart}, the state gets an open marker at the current position, for
   * a pattern state which adds a node around the pattern.
   */
  public void pushStateForPattern(@NotNull StateKind kind, @NotNull PatternFlags pattern,
                                  @NotNull PrecedenceGroup precedence, boolean subtreeStart) {
    myStateStack.add(new State(kind, false, position(), subtreeStart ? myBuilder.mark() : null, precedence,
                               PrecedenceGroup.forTopLevelExpr(), pattern));
  }

  /** The kind of the state {@code depth} states below the top of the stack; 0 is the top. */
  public @Nullable StateKind stateKindFromTop(int depth) {
    int i = myStateStack.size() - 1 - depth;
    return i >= 0 ? myStateStack.get(i).kind() : null;
  }

  /** Pushes a state which was previously popped, e.g. to retain its token and error flag. */
  public void pushState(@NotNull State state) {
    myStateStack.add(state);
  }

  /** Pushes a previously popped state with a different kind, retaining its token and error flag. */
  public void pushState(@NotNull State state, @NotNull StateKind kind) {
    myStateStack.add(state.withKind(kind));
  }

  public @NotNull State popState() {
    return myStateStack.removeLast();
  }

  public void popAndDiscardState() {
    popState();
  }

  /** Propagates an error up the state stack, to the parent state. Carbon: ReturnErrorOnState. */
  public void returnErrorOnState() {
    myStateStack.set(myStateStack.size() - 1, myStateStack.getLast().withError());
  }

  // ---- Nodes ----

  /** Adds a leaf node for the current token and consumes it. Carbon: AddLeafNode(kind, Consume()). */
  public void addLeafNode(@NotNull IElementType kind) {
    PsiBuilder.Marker m = myBuilder.mark();
    consume();
    m.done(kind);
  }

  /**
   * Adds an empty node at the current position without consuming a token. Carbon:
   * AddLeafNode(kind, *position_, has_error), which is used for a missing piece of syntax.
   * <p>
   * The node is placed right after the previous token, before any whitespace, like the error which
   * Carbon reports for the missing syntax.
   */
  public void addEmptyNode(@NotNull IElementType kind) {
    PsiBuilder.Marker m = myBuilder.mark();
    m.done(kind);
    m.setCustomEdgeTokenBinders(WhitespacesBinders.GREEDY_LEFT_BINDER, WhitespacesBinders.DEFAULT_RIGHT_BINDER);
  }

  /** Adds a leaf node for the current token, marking the token itself as an error, and consumes it. */
  public void addLeafNodeWithError(@NotNull IElementType kind, @NotNull String message) {
    PsiBuilder.Marker m = myBuilder.mark();
    PsiBuilder.Marker error = myBuilder.mark();
    consume();
    error.error(message);
    m.done(kind);
  }

  /**
   * Adds a placeholder node for the current token and consumes it. Returns the placeholder's marker,
   * which the caller keeps as the state's subtree start and later passes to
   * {@link #replacePlaceholderNode}. Carbon: {@code AddLeafNode(NodeKind::Placeholder, Consume())}.
   * <p>
   * IDE-specific: a PsiBuilder node can't change its type once it is done. So the placeholder is an
   * open marker before the token, and a second open marker right after it marks where the node will
   * end. Nodes added after the placeholder start after the second marker, so the first one can still
   * be closed around just the token, with {@link PsiBuilder.Marker#doneBefore}.
   */
  public @NotNull PsiBuilder.Marker addPlaceholderNode() {
    PsiBuilder.Marker placeholder = myBuilder.mark();
    consume();
    myPlaceholderEnds.put(placeholder, myBuilder.mark());
    return placeholder;
  }

  /**
   * Replaces the placeholder node with a leaf node of the given kind. Returns an open marker preceding
   * it, for the node which will contain it. Carbon: ReplacePlaceholderNode.
   */
  public @NotNull PsiBuilder.Marker replacePlaceholderNode(@NotNull PsiBuilder.Marker placeholder, @NotNull NodeKind kind) {
    PsiBuilder.Marker end = myPlaceholderEnds.remove(placeholder);
    assert end != null : "Not a placeholder";
    PsiBuilder.Marker outer = placeholder.precede();
    placeholder.doneBefore(kind, end);
    end.drop();
    return outer;
  }

  /**
   * IDE-specific: if the current token has the given kind, consumes it and returns an open marker
   * before it, which the caller later closes or drops. The marker lets the caller add a node around
   * the token and what follows, or report an error at the token after it was consumed (see
   * {@link #errorBefore}). Returns null otherwise.
   */
  public @Nullable PsiBuilder.Marker markAndConsumeIf(@NotNull IElementType kind) {
    if (!positionIs(kind)) {
      return null;
    }
    PsiBuilder.Marker marker = myBuilder.mark();
    consume();
    return marker;
  }

  /**
   * IDE-specific: reports an error at an earlier token, before which {@code tokenMarker} is open. The
   * error is an empty error element right before the token, like {@link #errorAtPosition}. Carbon
   * can emit a diagnostic at any token.
   */
  public void errorBefore(@NotNull PsiBuilder.Marker tokenMarker, @NotNull String message) {
    PsiBuilder.Marker error = tokenMarker.precede();
    error.errorBefore(message, tokenMarker);
    error.setCustomEdgeTokenBinders(WhitespacesBinders.DEFAULT_LEFT_BINDER, WhitespacesBinders.GREEDY_RIGHT_BINDER);
  }

  /** Adds an empty InvalidParse node at the current position. Carbon: AddInvalidParse. */
  public void addInvalidParse() {
    addEmptyNode(NodeKind.InvalidParse);
  }

  /** Finishes the node whose subtree started at {@code state.subtreeStart()}. Carbon: AddNode(kind, ...). */
  public void addNode(@NotNull State state, @NotNull IElementType kind) {
    PsiBuilder.Marker start = state.subtreeStart();
    assert start != null : "State " + state + " has no subtree start";
    start.done(kind);
  }

  /**
   * Reports an error right after the previous token: something is missing there. Carbon:
   * {@code emitter().Emit(PointAfterPreviousToken(), ...)}.
   * <p>
   * The error is an empty error element placed before any whitespace. Note that PsiBuilder keeps
   * only the first of several errors at the same position.
   */
  public void errorAfterPreviousToken(@NotNull String message) {
    myBuilder.error(message);
  }

  /**
   * Reports an error at the current token: the token is wrong. Carbon:
   * {@code emitter().Emit(*position_, ...)}.
   * <p>
   * The error is an empty error element placed after whitespace, immediately before the token. The
   * token itself isn't wrapped, as it may be a bracket which recovery has to skip as a group.
   */
  public void errorAtPosition(@NotNull String message) {
    PsiBuilder.Marker m = myBuilder.mark();
    m.error(message);
    m.setCustomEdgeTokenBinders(WhitespacesBinders.DEFAULT_LEFT_BINDER, WhitespacesBinders.GREEDY_RIGHT_BINDER);
  }

  // ---- Token position ----

  /**
   * The current token as a raw token index. Carbon: {@code *position_}.
   * <p>
   * {@link PsiBuilder#rawTokenIndex()} doesn't skip whitespace, so the token type is requested first.
   */
  public int position() {
    myBuilder.getTokenType();
    return myBuilder.rawTokenIndex();
  }

  /** The kind of the current token, or null at the end of file. */
  public @Nullable IElementType positionKind() {
    return myBuilder.getTokenType();
  }

  /** The kind of the token {@code n} non-whitespace tokens ahead; 0 is the current token. */
  public @Nullable IElementType positionKind(int lookahead) {
    return lookahead == 0 ? myBuilder.getTokenType() : myBuilder.lookAhead(lookahead);
  }

  public boolean positionIs(@NotNull IElementType kind) {
    return myBuilder.getTokenType() == kind;
  }

  public boolean atEnd() {
    return myBuilder.eof();
  }

  /** The kind of the token at a raw token index, e.g. {@code state.token()}. Carbon: tokens().GetKind(token). */
  public @Nullable IElementType tokenKind(int rawTokenIndex) {
    return myBuilder.rawLookup(rawTokenIndex - myBuilder.rawTokenIndex());
  }

  /**
   * How a token kind is written in a diagnostic: its fixed spelling, as Carbon prints a
   * Lex::TokenKind argument.
   */
  public static @NotNull String spelling(@Nullable IElementType kind) {
    if (kind instanceof CbToken token && token.getSpelling() != null) {
      return token.getSpelling();
    }
    return String.valueOf(kind);
  }

  /** Consumes the current token. */
  public void consume() {
    myBuilder.advanceLexer();
  }

  /** Consumes the current token if it has the given kind; returns whether it did. */
  public boolean consumeIf(@NotNull IElementType kind) {
    if (positionIs(kind)) {
      consume();
      return true;
    }
    return false;
  }

  // ---- Operators ----

  /** Carbon: OperatorFixity. */
  public enum OperatorFixity { Prefix, Infix, Postfix }

  /**
   * IDE-specific: a diagnostic about the current token, which is reported when the token is consumed,
   * by {@link #consume(TokenDiagnostic)}. Carbon reports a diagnostic at a location before or after
   * any token, while a PsiBuilder error element can only be added at the current position.
   *
   * @param afterToken whether the error goes right after the token (Carbon:
   *                   {@code DiagnosticLoc::After}) rather than at it.
   */
  public record TokenDiagnostic(@NotNull String message, boolean afterToken) {
  }

  /** Consumes the current token, reporting a diagnostic about it, if any. */
  public void consume(@Nullable TokenDiagnostic diagnostic) {
    if (diagnostic != null && !diagnostic.afterToken()) {
      errorAtPosition(diagnostic.message());
    }
    consume();
    if (diagnostic != null && diagnostic.afterToken()) {
      errorAfterPreviousToken(diagnostic.message());
    }
  }

  /**
   * Whether there is whitespace before the current token. Carbon: tokens().HasLeadingWhitespace.
   * Comments count as whitespace, as Carbon doesn't lex them as tokens.
   */
  public boolean hasLeadingWhitespace() {
    position();
    return isTrivia(myBuilder.rawLookup(-1));
  }

  /** Whether there is whitespace after the current token. Carbon: tokens().HasTrailingWhitespace. */
  public boolean hasTrailingWhitespace() {
    position();
    return isTrivia(myBuilder.rawLookup(1));
  }

  /**
   * The raw index of the token before the current one, skipping whitespace and comments, or the
   * current position at the start of the file. Carbon: {@code *(position_ - 1)}.
   */
  /** The raw index of the token before {@code token}, skipping whitespace and comments, or -1. */
  public int tokenBefore(int token) {
    for (int i = token - position() - 1; ; i--) {
      IElementType kind = myBuilder.rawLookup(i);
      if (kind == null) {
        return -1;
      }
      if (!isTrivia(kind)) {
        return position() + i;
      }
    }
  }

  /** The raw index of the token before the current one, skipping whitespace and comments. */
  public int previousToken() {
    int position = position();
    for (int i = -1; ; i--) {
      IElementType kind = myBuilder.rawLookup(i);
      if (kind == null) {
        return position;
      }
      if (!isTrivia(kind)) {
        return position + i;
      }
    }
  }

  /** The kind of the token before the current one, or null at the start of the file. Carbon: {@code *(position_ - 1)}. */
  private @Nullable IElementType previousTokenKind() {
    position();
    for (int i = -1; ; i--) {
      IElementType kind = myBuilder.rawLookup(i);
      if (!isTrivia(kind)) {
        return kind;
      }
    }
  }

  private static boolean isTrivia(@Nullable IElementType kind) {
    return CbToken.WHITESPACES.contains(kind) || CbToken.COMMENTS.contains(kind);
  }

  /**
   * Returns true if the current token satisfies the lexical validity rules for an infix operator.
   * Carbon: IsLexicallyValidInfixOperator.
   */
  public boolean isLexicallyValidInfixOperator() {
    assert !atEnd() : "Expected an operator token.";

    boolean leadingSpace = hasLeadingWhitespace();
    boolean trailingSpace = hasTrailingWhitespace();

    // If there's whitespace on both sides, it's an infix operator.
    if (leadingSpace && trailingSpace) {
      return true;
    }

    // If there's whitespace on exactly one side, it's not an infix operator.
    if (leadingSpace || trailingSpace) {
      return false;
    }

    // Otherwise, for an infix operator, the preceding token must be any close
    // bracket, identifier, or literal and the next token must be an open paren,
    // identifier, or literal.
    return isAssumedEndOfOperand(previousTokenKind()) && isAssumedStartOfOperand(positionKind(1));
  }

  /** Determines whether the current trailing operator should be treated as infix. Carbon: IsTrailingOperatorInfix. */
  public boolean isTrailingOperatorInfix() {
    if (atEnd()) {
      return false;
    }

    // An operator that follows the infix operator rules is parsed as
    // infix, unless the next token means that it can't possibly be.
    if (isLexicallyValidInfixOperator() && isPossibleStartOfOperand(positionKind(1))) {
      return true;
    }

    // A trailing operator with leading whitespace that's not valid as infix is
    // not valid at all. If the next token looks like the start of an operand,
    // then parse as infix, otherwise as postfix. Either way we'll produce a
    // diagnostic later on.
    return hasLeadingWhitespace() && isAssumedStartOfOperand(positionKind(1));
  }

  /**
   * Diagnoses whether the current token is not written properly for the given fixity. For example,
   * because mandatory whitespace is missing. Regardless of whether there's an error, it's expected
   * that parsing continues. Carbon: DiagnoseOperatorFixity.
   * <p>
   * IDE-specific: returns the diagnostic, which the caller reports when it consumes the operator,
   * with {@link #consume(TokenDiagnostic)}.
   */
  public @Nullable TokenDiagnostic diagnoseOperatorFixity(@NotNull OperatorFixity fixity) {
    if (!isSymbol(positionKind())) {
      // Whitespace-based fixity rules only apply to symbolic operators.
      return null;
    }

    if (fixity == OperatorFixity.Infix) {
      // Infix operators must satisfy the infix operator rules.
      if (isLexicallyValidInfixOperator()) {
        return null;
      }
    }
    else {
      boolean prefix = fixity == OperatorFixity.Prefix;

      // Whitespace is not permitted between a symbolic pre/postfix operator
      // and its operand, and pre/postfix operators must not satisfy the infix
      // operator rules.
      if (!(prefix ? hasTrailingWhitespace() : hasLeadingWhitespace()) && !isLexicallyValidInfixOperator()) {
        return null;
      }
    }
    return diagnoseInvalidOperatorFixity(fixity);
  }

  /** Carbon: DiagnoseInvalidOperatorFixity. */
  private @NotNull TokenDiagnostic diagnoseInvalidOperatorFixity(@NotNull OperatorFixity fixity) {
    if (fixity == OperatorFixity.Infix) {
      // Infix operators must satisfy the infix operator rules.
      // Whitespace missing on one side goes at that side. Whitespace missing
      // around the operator is about the operator.
      if (hasLeadingWhitespace()) {
        return new TokenDiagnostic("whitespace missing after binary operator", true);
      }
      if (hasTrailingWhitespace()) {
        return new TokenDiagnostic("whitespace missing before binary operator", false);
      }
      return new TokenDiagnostic("whitespace missing around binary operator", false);
    }

    boolean prefix = fixity == OperatorFixity.Prefix;

    // Whitespace is not permitted between a symbolic pre/postfix operator and
    // its operand.
    if (prefix ? hasTrailingWhitespace() : hasLeadingWhitespace()) {
      return new TokenDiagnostic("whitespace is not allowed " + (prefix ? "after" : "before") + " this unary operator", false);
    }
    // Pre/postfix operators must not satisfy the infix operator rules.
    return new TokenDiagnostic("whitespace is required " + (prefix ? "before" : "after") + " this unary operator", !prefix);
  }

  /** Carbon: Lex::TokenKind::is_symbol(): the token is punctuation rather than a word. */
  private static boolean isSymbol(@Nullable IElementType kind) {
    return kind != null && !CbToken.WORDS.contains(kind);
  }

  /**
   * Determines whether the given token is considered to be the start of an operand according to the
   * rules for infix operator parsing. Carbon: IsAssumedStartOfOperand.
   */
  private static boolean isAssumedStartOfOperand(@Nullable IElementType kind) {
    return kind == CbToken.OpenParen || CbToken.IDENTIFIERS.contains(kind) || kind == CbToken.Number ||
           CbToken.STRINGS.contains(kind);
  }

  /**
   * Determines whether the given token is considered to be the end of an operand according to the
   * rules for infix operator parsing. Carbon: IsAssumedEndOfOperand.
   */
  private static boolean isAssumedEndOfOperand(@Nullable IElementType kind) {
    return isClosingBracket(kind) || CbToken.IDENTIFIERS.contains(kind) || kind == CbToken.Number ||
           CbToken.STRINGS.contains(kind);
  }

  /**
   * Determines whether the given token could possibly be the start of an operand. This is
   * conservatively correct, and will never incorrectly return `false`, but can incorrectly return
   * `true`. Carbon: IsPossibleStartOfOperand.
   */
  private static boolean isPossibleStartOfOperand(@Nullable IElementType kind) {
    return !(isClosingBracket(kind) || kind == CbToken.Comma || kind == CbToken.Semi || kind == CbToken.Colon);
  }

  // ---- Lists and brackets ----

  /**
   * If the current position is a {@code ,}, consumes it, adds the provided token, and returns
   * {@code Comma}. Returns {@code Close} if the current position is {@code closeKind} (for example,
   * {@code )}). {@code CommaClose} indicates it found both (for example, {@code ,)}). Handles cases
   * where invalid tokens are present by advancing the position, and may emit errors. Pass
   * {@code alreadyHasError} in order to suppress duplicate errors. Carbon: ConsumeListToken.
   * <p>
   * IDE-specific: {@code listOpenToken} is the list's opening bracket, which limits recovery (see
   * {@link #skipToNextOf}). If recovery finds neither a {@code ,} nor the closing bracket, as the
   * brackets may be unpaired, nothing is consumed and {@code Close} is returned: the list ends, and
   * its closing bracket is missing.
   */
  public @NotNull ListTokenKind consumeListToken(@NotNull NodeKind commaKind, @NotNull IElementType closeKind,
                                                 boolean alreadyHasError, int listOpenToken) {
    if (!positionIs(CbToken.Comma) && !positionIs(closeKind)) {
      recoverFromInvalidListToken(closeKind, alreadyHasError, listOpenToken);
    }

    if (positionIs(closeKind) || !positionIs(CbToken.Comma)) {
      return ListTokenKind.Close;
    }
    addLeafNode(commaKind);
    return positionIs(closeKind) ? ListTokenKind.CommaClose : ListTokenKind.Comma;
  }

  /** Diagnoses and skips past an invalid token in ConsumeListToken. Carbon: RecoverFromInvalidListToken. */
  private void recoverFromInvalidListToken(@NotNull IElementType closeKind, boolean alreadyHasError, int listOpenToken) {
    // Don't error a second time on the same element.
    if (!alreadyHasError) {
      errorAfterPreviousToken("expected `,` or `" + spelling(closeKind) + "`");
      returnErrorOnState();
    }

    // Recover from the invalid token.
    // IDE-specific: Carbon's lexer guarantees that the closing bracket exists; here there may be none.
    skipToNextOf(TokenSet.create(CbToken.Comma, closeKind), listOpenToken);
  }

  /**
   * Consumes the closing symbol matching the opening symbol of {@code state.token()} and adds the
   * node closing the state's subtree start. If the closing symbol isn't at the current position,
   * diagnoses and skips to it. Carbon: ConsumeAndAddCloseSymbol.
   */
  public void consumeAndAddCloseSymbol(@NotNull State state, @NotNull NodeKind closeKind) {
    IElementType openTokenKind = tokenKind(state.token());
    if (isOpeningBracket(openTokenKind) && positionIs(closingFor(openTokenKind))) {
      consume();
      addNode(state, closeKind);
    }
    else {
      diagnoseAndSkipToCloseSymbol(state, closeKind);
    }
  }

  /**
   * Carbon: DiagnoseAndSkipToCloseSymbol. The skipped tokens are wrapped in the error, as Carbon
   * reports the error on their range.
   * <p>
   * IDE-specific: if there is no matching closing symbol, reports it as missing instead.
   */
  private void diagnoseAndSkipToCloseSymbol(@NotNull State state, @NotNull NodeKind closeKind) {
    IElementType openTokenKind = tokenKind(state.token());
    if (!isOpeningBracket(openTokenKind)) {
      addNode(state, closeKind);
      return;
    }

    IElementType closeTokenKind = closingFor(openTokenKind);
    PsiBuilder.Marker skipped = myBuilder.mark();
    if (skipToNextOf(TokenSet.create(closeTokenKind), state.token())) {
      skipped.error("unexpected tokens before `" + spelling(closeTokenKind) + "`");
      consume();
    }
    else {
      skipped.drop();
      if (!state.hasError()) {
        errorAfterPreviousToken("expected `" + spelling(closeTokenKind) + "`");
      }
    }
    addNode(state, closeKind);
  }

  /**
   * IDE-specific: consumes the closing bracket of a list if it is at the current position, and
   * otherwise reports it as missing, unless the state already has an error. Carbon consumes the
   * closing bracket unconditionally, as its lexer guarantees that it exists and list parsing stops
   * there.
   */
  public void consumeListClose(@NotNull State state, @NotNull IElementType closeKind) {
    if (!consumeIf(closeKind) && !state.hasError()) {
      errorAfterPreviousToken("expected `" + spelling(closeKind) + "`");
    }
  }

  /**
   * Skips to the next of the given tokens at the current bracketing level, and returns true. Returns
   * false and skips nothing if there is no such token. Carbon: FindNextOf followed by SkipTo.
   * <p>
   * IDE-specific: Carbon's lexer has paired the brackets, so the search can't leave the current
   * bracketing level. Here the search also stops at the end of the file and at a line which doesn't
   * continue the line of {@code root} (see {@link #positionContinues}), so that recovery inside an
   * unclosed bracket doesn't skip into the next declaration.
   */
  public boolean skipToNextOf(@NotNull TokenSet kinds, int root) {
    PsiBuilder.Marker probe = myBuilder.mark();
    if (scanToNextOf(kinds, root) != null) {
      probe.drop();
      return true;
    }
    probe.rollbackTo();
    return false;
  }

  /**
   * Returns the kind of the next of the given tokens at the current bracketing level, or null if
   * there is none, without moving. Carbon: FindNextOf. The search stops like {@link #skipToNextOf}.
   */
  public @Nullable IElementType findNextOf(@NotNull TokenSet kinds, int root) {
    PsiBuilder.Marker probe = myBuilder.mark();
    IElementType found = scanToNextOf(kinds, root);
    probe.rollbackTo();
    return found;
  }

  private @Nullable IElementType scanToNextOf(@NotNull TokenSet kinds, int root) {
    while (true) {
      IElementType kind = positionKind();
      if (kinds.contains(kind)) {
        return kind;
      }

      // Step to the next token at the current bracketing level.
      if (kind == null || isClosingBracket(kind) || !positionContinues(root)) {
        // There are no more tokens at this level.
        return null;
      }
      if (!skipMatchingGroup()) {
        consume();
      }
    }
  }

  // ---- Shared syntax ----

  /**
   * Handles parsing of the library name. Returns whether there was one; reports an error otherwise.
   * Carbon: ParseLibraryName.
   */
  public boolean parseLibraryName(boolean acceptDefault) {
    if (CbToken.STRINGS.contains(positionKind())) {
      addLeafNode(NodeKind.LibraryName);
      return true;
    }

    if (acceptDefault && positionIs(CbToken.Default)) {
      addLeafNode(NodeKind.DefaultLibrary);
      return true;
    }

    errorAfterPreviousToken(acceptDefault
          ? "expected `default` or a string literal to specify the library name"
          : "expected a string literal to specify the library name");
    return false;
  }

  /**
   * Handles parsing `library <name>`. Requires that the position is a `library` token. Returns
   * whether there was a library name. Carbon: ParseLibrarySpecifier.
   */
  public boolean parseLibrarySpecifier(boolean acceptDefault) {
    assert positionIs(CbToken.Library);
    PsiBuilder.Marker libraryStart = myBuilder.mark();
    consume();
    boolean hasName = parseLibraryName(acceptDefault);
    if (!hasName) {
      addEmptyNode(NodeKind.LibraryName);
    }
    libraryStart.done(NodeKind.LibrarySpecifier);
    return hasName;
  }

  // ---- Declaration endings ----

  /**
   * Adds a node for a declaration's semicolon. Includes error recovery when the token is not a
   * semicolon, using {@code declKind} and {@code isDefAllowed} to inform diagnostics. Carbon:
   * AddNodeExpectingDeclSemi.
   */
  public void addNodeExpectingDeclSemi(@NotNull State state, @NotNull NodeKind nodeKind,
                                       @NotNull IElementType declKind, boolean isDefAllowed) {
    if (!state.hasError() && consumeIf(CbToken.Semi)) {
      addNode(state, nodeKind);
      return;
    }
    recoverFromMissingDeclSemi(state, nodeKind, declKind, isDefAllowed);
  }

  /** Carbon: RecoverFromMissingDeclSemi. */
  public void recoverFromMissingDeclSemi(@NotNull State state, @NotNull NodeKind nodeKind,
                                         @NotNull IElementType declKind, boolean isDefAllowed) {
    // TODO (Carbon): This could better handle things like:
    //   base: { }
    //   var n: i32;
    //       ^ Ends up at `n`, instead of `var`.
    if (!state.hasError()) {
      if (isDefAllowed) {
        diagnoseExpectedDeclSemiOrDefinition(declKind);
      }
      else {
        diagnoseExpectedDeclSemi(declKind);
      }
    }
    recoverFromDeclError(state, nodeKind, /*skipPastLikelyEnd=*/true);
  }

  /** Finishes a declaration with an error, optionally skipping to its likely end. Carbon: RecoverFromDeclError. */
  public void recoverFromDeclError(@NotNull State state, @NotNull NodeKind nodeKind, boolean skipPastLikelyEnd) {
    if (skipPastLikelyEnd) {
      skipPastLikelyEnd(state.token());
    }
    addNode(state, nodeKind);
  }

  /**
   * If the current token is a {@code (}, consumes it as a {@code startKind} leaf node and returns its
   * index. Otherwise, reports the missing {@code (} after {@code defaultToken}, adds an empty
   * {@code startKind} node, and returns -1. Carbon: ConsumeAndAddOpenParen, DiagnoseExpectedOpenParen.
   */
  public int consumeAndAddOpenParen(int defaultToken, @NotNull NodeKind startKind) {
    if (!positionIs(CbToken.OpenParen)) {
      errorAtOpeningBracketInsertionPoint("expected `(` after `" + spelling(tokenKind(defaultToken)) + "`");
      addEmptyNode(startKind);
      return -1;
    }
    int openParen = position();
    addLeafNode(startKind);
    return openParen;
  }

  /**
   * Reports an error where a missing opening bracket belongs: before the current token if it's on
   * the line where the previous token ends, otherwise after the previous token. Carbon:
   * {@code emitter().Emit(OpeningBracketInsertionPoint(), ...)}.
   */
  public void errorAtOpeningBracketInsertionPoint(@NotNull String message) {
    if (!atEnd() && previousToken() >= 0 && positionOnLineOf(previousToken())) {
      errorAtPosition(message);
    }
    else {
      errorAfterPreviousToken(message);
    }
  }

  /** Carbon: DiagnoseExpectedDeclSemi. */
  public void diagnoseExpectedDeclSemi(@Nullable IElementType expectedKind) {
    errorAfterPreviousToken("`" + spelling(expectedKind) + "` declarations must end with a `;`");
  }

  /** Carbon: DiagnoseExpectedDeclSemiOrDefinition. */
  public void diagnoseExpectedDeclSemiOrDefinition(@Nullable IElementType expectedKind) {
    errorAfterPreviousToken("`" + spelling(expectedKind) +
                            "` declarations must either end with a `;` or have a `{ ... }` block for a definition");
  }

  // ---- Recovery ----

  /**
   * If the current token is an opening bracket, skips to after its closing bracket and returns true.
   * Carbon: SkipMatchingGroup.
   * <p>
   * IDE-specific: Carbon's lexer pairs all brackets, inserting recovery tokens where needed, so Carbon
   * just jumps to the matched token. Here brackets are paired while skipping:
   * <ul>
   *   <li>a closing bracket matching an enclosing open one closes it and any unclosed ones inside it;</li>
   *   <li>a {@code }} matching nothing ends the group without being consumed: it most likely closes an
   *   enclosing scope;</li>
   *   <li>a {@code )} or {@code ]} matching nothing is skipped;</li>
   *   <li>the end of file ends the group.</li>
   * </ul>
   */
  public boolean skipMatchingGroup() {
    if (!isOpeningBracket(positionKind())) {
      return false;
    }
    ArrayList<IElementType> openStack = new ArrayList<>();
    while (!atEnd()) {
      IElementType kind = positionKind();
      if (isOpeningBracket(kind)) {
        openStack.add(kind);
      }
      else if (isClosingBracket(kind)) {
        int i = openStack.lastIndexOf(openingFor(kind));
        if (i >= 0) {
          openStack.subList(i, openStack.size()).clear();
        }
        else if (kind == CbToken.CloseCurlyBrace) {
          return true;
        }
      }
      consume();
      if (openStack.isEmpty()) {
        return true;
      }
    }
    return true;
  }

  /**
   * Skips to the likely end of the construct started at {@code skipRoot}: past a {@code ;}, or before
   * an unmatched {@code }}, or before the first token that starts a line indented no more than the
   * root's line. Matched bracket groups are skipped as a whole. Carbon: SkipPastLikelyEnd.
   * <p>
   * IDE-specific: Carbon always skips at least one token. Here nothing is skipped if the current
   * token is already on a later line which ends the construct. While typing, a declaration is often
   * incomplete, and the next line is a separate declaration which shouldn't be swallowed:
   * <pre>
   * import
   * import Foo;
   * </pre>
   */
  public void skipPastLikelyEnd(int skipRoot) {
    if (atEnd()) {
      return;
    }

    if (!positionContinues(skipRoot)) {
      return;
    }
    int rootLineIndent = indentColumn(tokenOffset(skipRoot));

    do {
      if (positionIs(CbToken.CloseCurlyBrace)) {
        // Immediately bail out if we hit an unmatched close curly, this will pop us up a level of the
        // syntax grouping.
        return;
      }

      // We assume that a semicolon is always intended to be the end of the current construct.
      if (consumeIf(CbToken.Semi)) {
        return;
      }

      // Skip over any matching group of tokens.
      if (skipMatchingGroup()) {
        continue;
      }

      // Otherwise just step forward one token.
      consume();
    }
    while (!atEnd() && keepScanning(rootLineIndent));
  }

  /**
   * IDE-specific: whether the current token may continue the construct started at {@code root}. It
   * may unless it is on a later line, starts that line, and isn't indented more than the root's
   * line. Used to keep recovery from taking tokens from the next declaration.
   */
  public boolean positionContinues(int root) {
    return !atEnd() && (position() == root || keepScanning(indentColumn(tokenOffset(root))));
  }

  /**
   * Whether the current token is on the same line as {@code token}. Carbon:
   * {@code tokens().GetLine(*position()) == tokens().GetLine(token)}.
   */
  public boolean positionOnLineOf(int token) {
    return !atEnd() && lineStart(tokenOffset(position())) == lineStart(tokenOffset(token));
  }

  /**
   * Whether skipping continues at the current token: it doesn't start its line (it continues the
   * line of a previous token), or its line is indented more than the root's line.
   */
  private boolean keepScanning(int rootLineIndent) {
    int offset = tokenOffset(position());
    int indent = indentColumn(offset);
    return offset - lineStart(offset) > indent || indent > rootLineIndent;
  }

  private int tokenOffset(int rawTokenIndex) {
    return myBuilder.rawTokenTypeStart(rawTokenIndex - myBuilder.rawTokenIndex());
  }

  private int lineStart(int offset) {
    CharSequence text = myBuilder.getOriginalText();
    int i = offset;
    while (i > 0 && text.charAt(i - 1) != '\n') {
      i--;
    }
    return i;
  }

  /** The column of the first non-whitespace character on the line containing {@code offset}. */
  private int indentColumn(int offset) {
    CharSequence text = myBuilder.getOriginalText();
    int start = lineStart(offset);
    int i = start;
    while (i < text.length() && (text.charAt(i) == ' ' || text.charAt(i) == '\t')) {
      i++;
    }
    return i - start;
  }

  private static boolean isOpeningBracket(@Nullable IElementType kind) {
    return kind == CbToken.OpenParen || kind == CbToken.OpenSquareBracket || kind == CbToken.OpenCurlyBrace;
  }

  private static boolean isClosingBracket(@Nullable IElementType kind) {
    return kind == CbToken.CloseParen || kind == CbToken.CloseSquareBracket || kind == CbToken.CloseCurlyBrace;
  }

  private static @NotNull IElementType closingFor(@NotNull IElementType opening) {
    if (opening == CbToken.OpenParen) return CbToken.CloseParen;
    if (opening == CbToken.OpenSquareBracket) return CbToken.CloseSquareBracket;
    return CbToken.CloseCurlyBrace;
  }

  private static @NotNull IElementType openingFor(@NotNull IElementType closing) {
    if (closing == CbToken.CloseParen) return CbToken.OpenParen;
    if (closing == CbToken.CloseSquareBracket) return CbToken.OpenSquareBracket;
    return CbToken.OpenCurlyBrace;
  }
}
