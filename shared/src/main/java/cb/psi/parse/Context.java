package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import com.intellij.lang.WhitespacesBinders;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;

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
   */
  public record State(@NotNull StateKind kind, boolean hasError, int token, @Nullable PsiBuilder.Marker subtreeStart) {

    public @NotNull State withKind(@NotNull StateKind kind) {
      return new State(kind, hasError, token, subtreeStart);
    }

    public @NotNull State withError() {
      return hasError ? this : new State(kind, true, token, subtreeStart);
    }

    public @NotNull State withSubtreeStart(@NotNull PsiBuilder.Marker subtreeStart) {
      return new State(kind, hasError, token, subtreeStart);
    }

    @Override
    public String toString() {
      return kind + " @" + token + " hasError=" + hasError;
    }
  }

  private final PsiBuilder myBuilder;
  private final ArrayList<State> myStateStack = new ArrayList<>();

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

  private static @NotNull IElementType openingFor(@NotNull IElementType closing) {
    if (closing == CbToken.CloseParen) return CbToken.OpenParen;
    if (closing == CbToken.CloseSquareBracket) return CbToken.OpenSquareBracket;
    return CbToken.OpenCurlyBrace;
  }
}
