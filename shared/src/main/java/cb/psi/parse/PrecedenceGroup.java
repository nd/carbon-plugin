package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A precedence group of operators: a port of carbon-lang/toolchain/parse/precedence.h and
 * precedence.cpp.
 */
enum PrecedenceGroup {
  // Sentinel representing the absence of any operator.
  Highest,
  // Terms.
  TermPrefix,
  // Numeric.
  IncrementDecrement,
  NumericPrefix,
  Modulo,
  Multiplicative,
  Additive,
  // Bitwise.
  BitwisePrefix,
  BitwiseAnd,
  BitwiseOr,
  BitwiseXor,
  BitShift,
  // Type formation.
  TypePrefix,
  TypePostfix,
  // `where` keyword.
  Where,
  // Casts.
  As,
  // Logical.
  LogicalPrefix,
  Relational,
  LogicalAnd,
  LogicalOr,
  // Conditional.
  If,
  // `ref`
  Ref,
  // Assignment.
  Assignment,
  // Sentinel representing a context in which any operator can appear.
  Lowest;

  /**
   * Given two operators `$` and `@`, and an expression `a $ b @ c`, how should the expression be
   * parsed?
   */
  enum OperatorPriority {
    // The left operator has higher precedence: `(a $ b) @ c`.
    LeftFirst,
    // The expression is ambiguous.
    Ambiguous,
    // The right operator has higher precedence: `a $ (b @ c)`.
    RightFirst,
  }

  /** Precedence information for a trailing operator. */
  record Trailing(@NotNull PrecedenceGroup level, boolean isBinary) {
  }

  /**
   * Get the sentinel precedence level for a postfix expression. All operators have lower precedence
   * than this.
   */
  static @NotNull PrecedenceGroup forPostfixExpr() {
    return Highest;
  }

  /**
   * Get the precedence level for a top-level or parenthesized expression. All expression operators
   * have higher precedence than this.
   */
  static @NotNull PrecedenceGroup forTopLevelExpr() {
    return If;
  }

  /**
   * Get the sentinel precedence level for a statement context. All operators, including statement
   * operators like `=` and `++`, have higher precedence than this.
   */
  static @NotNull PrecedenceGroup forExprStatement() {
    return Lowest;
  }

  /**
   * Get the precedence level at which to parse a type expression. All type operators have higher
   * precedence than this.
   */
  static @NotNull PrecedenceGroup forType() {
    return forTopLevelExpr();
  }

  /** Get the precedence level at which to parse the type expression between `impl` and `as`. */
  static @NotNull PrecedenceGroup forImplAs() {
    return As;
  }

  /**
   * Get the precedence level at which to parse expressions in requirements after `where`,
   * `require`, or `observe`.
   */
  static @NotNull PrecedenceGroup forRequirements() {
    return Where;
  }

  /**
   * Get the precedence level for a pattern that is not nested within another (eg, tuple or struct)
   * pattern.
   */
  static @NotNull PrecedenceGroup forTopLevelPattern() {
    return Relational;
  }

  /** Look up the operator information of the given prefix operator token, or null if it isn't one. */
  static @Nullable PrecedenceGroup forLeading(@Nullable IElementType kind) {
    if (kind == CbToken.Star || kind == CbToken.Amp || kind == CbToken.Expand) return TermPrefix;
    if (kind == CbToken.Not) return LogicalPrefix;
    if (kind == CbToken.Minus) return NumericPrefix;
    if (kind == CbToken.MinusMinus || kind == CbToken.PlusPlus) return IncrementDecrement;
    if (kind == CbToken.Caret) return BitwisePrefix;
    if (kind == CbToken.If) return If;
    if (kind == CbToken.Ref) return Ref;
    if (kind == CbToken.Const || kind == CbToken.Partial) return TypePrefix;
    return null;
  }

  /**
   * Look up the operator information of the given infix or postfix operator token, or null if it
   * isn't one. {@code infix} indicates whether this is a valid infix operator, but is only considered
   * if the same operator symbol is available as both infix and postfix.
   */
  static @Nullable Trailing forTrailing(@Nullable IElementType kind, boolean infix) {
    // Assignment operators.
    if (kind == CbToken.Equal || kind == CbToken.PlusEqual || kind == CbToken.MinusEqual ||
        kind == CbToken.StarEqual || kind == CbToken.SlashEqual || kind == CbToken.PercentEqual ||
        kind == CbToken.AmpEqual || kind == CbToken.PipeEqual || kind == CbToken.CaretEqual ||
        kind == CbToken.GreaterGreaterEqual || kind == CbToken.LessLessEqual) {
      return new Trailing(Assignment, true);
    }

    // Logical operators.
    if (kind == CbToken.And) return new Trailing(LogicalAnd, true);
    if (kind == CbToken.Or) return new Trailing(LogicalOr, true);

    // Bitwise operators.
    if (kind == CbToken.Amp) return new Trailing(BitwiseAnd, true);
    if (kind == CbToken.Pipe) return new Trailing(BitwiseOr, true);
    if (kind == CbToken.Caret) return new Trailing(BitwiseXor, true);
    if (kind == CbToken.GreaterGreater || kind == CbToken.LessLess) return new Trailing(BitShift, true);

    // Relational operators.
    if (kind == CbToken.EqualEqual || kind == CbToken.ExclaimEqual || kind == CbToken.Less ||
        kind == CbToken.LessEqual || kind == CbToken.Greater || kind == CbToken.GreaterEqual ||
        kind == CbToken.LessEqualGreater) {
      return new Trailing(Relational, true);
    }

    // Additive operators.
    if (kind == CbToken.Plus || kind == CbToken.Minus) return new Trailing(Additive, true);

    // Multiplicative operators.
    if (kind == CbToken.Slash) return new Trailing(Multiplicative, true);
    if (kind == CbToken.Percent) return new Trailing(Modulo, true);

    // `*` could be multiplication or pointer type formation.
    if (kind == CbToken.Star) {
      return infix ? new Trailing(Multiplicative, true) : new Trailing(TypePostfix, false);
    }

    // Cast operator.
    if (kind == CbToken.As) return new Trailing(As, true);

    // Requirement operator.
    if (kind == CbToken.Where) return new Trailing(Where, true);

    // Prefix-only operators, operators reserved for future use, and symbolic tokens that aren't
    // operators.
    return null;
  }

  /**
   * Compare the precedence levels for two adjacent operators: how {@code a $ b @ c} parses, where
   * {@code $} is in {@code left} and {@code @} in {@code right}.
   */
  static @NotNull OperatorPriority getPriority(@NotNull PrecedenceGroup left, @NotNull PrecedenceGroup right) {
    return TABLE[left.ordinal()][right.ordinal()];
  }

  /** Get the associativity of this precedence group. Carbon: GetAssociativity. */
  @NotNull OperatorPriority getAssociativity() {
    return getPriority(this, this);
  }

  /**
   * A precomputed lookup table determining the relative precedence of two precedence groups. Carbon:
   * OperatorPriorityTable, which is computed at compile time.
   */
  private static final OperatorPriority[][] TABLE = buildTable();

  private static OperatorPriority @NotNull [] @NotNull [] buildTable() {
    int n = values().length;
    OperatorPriority[][] table = new OperatorPriority[n][n];
    for (OperatorPriority[] row : table) {
      java.util.Arrays.fill(row, OperatorPriority.Ambiguous);
    }

    // Start with a list of <higher precedence>, <lower precedence>
    // relationships.
    markHigherThan(table, new PrecedenceGroup[]{Highest}, new PrecedenceGroup[]{TermPrefix, LogicalPrefix});
    markHigherThan(table, new PrecedenceGroup[]{TermPrefix},
                   new PrecedenceGroup[]{NumericPrefix, BitwisePrefix, IncrementDecrement});
    markHigherThan(table, new PrecedenceGroup[]{NumericPrefix, BitwisePrefix, TypePostfix},
                   new PrecedenceGroup[]{As, Multiplicative, Modulo, BitwiseAnd, BitwiseOr, BitwiseXor, BitShift});
    markHigherThan(table, new PrecedenceGroup[]{Multiplicative}, new PrecedenceGroup[]{Additive});
    markHigherThan(table, new PrecedenceGroup[]{Additive, Modulo, BitwiseAnd, BitwiseOr, BitwiseXor, BitShift},
                   new PrecedenceGroup[]{Relational, Where});
    markHigherThan(table, new PrecedenceGroup[]{Relational, LogicalPrefix}, new PrecedenceGroup[]{LogicalAnd, LogicalOr});
    markHigherThan(table, new PrecedenceGroup[]{As, LogicalAnd, LogicalOr, Where}, new PrecedenceGroup[]{Ref});
    markHigherThan(table, new PrecedenceGroup[]{Ref}, new PrecedenceGroup[]{If});
    markHigherThan(table, new PrecedenceGroup[]{If}, new PrecedenceGroup[]{Assignment});
    markHigherThan(table, new PrecedenceGroup[]{Assignment, IncrementDecrement}, new PrecedenceGroup[]{Lowest});

    // Types are mostly a separate precedence graph.
    markHigherThan(table, new PrecedenceGroup[]{Highest}, new PrecedenceGroup[]{TypePrefix});
    markHigherThan(table, new PrecedenceGroup[]{TypePrefix}, new PrecedenceGroup[]{TypePostfix});

    // Compute the transitive closure of the above relationships: if we parse
    // `a $ b @ c` as `(a $ b) @ c` and parse `b @ c % d` as `(b @ c) % d`,
    // then we will parse `a $ b @ c % d` as `((a $ b) @ c) % d` and should
    // also parse `a $ bc % d` as `(a $ bc) % d`.
    makeTransitivelyClosed(table);

    // Make the relation symmetric. If we parse `a $ b @ c` as `(a $ b) @ c`
    // then we want to parse `a @ b $ c` as `a @ (b $ c)`.
    makeSymmetric(table);

    // Fill in the diagonal, which represents operator associativity.
    addAssociativityRules(table);

    consistencyCheck(table);
    return table;
  }

  private static void markHigherThan(OperatorPriority[][] table, PrecedenceGroup[] higherGroup, PrecedenceGroup[] lowerGroup) {
    for (PrecedenceGroup higher : higherGroup) {
      for (PrecedenceGroup lower : lowerGroup) {
        table[higher.ordinal()][lower.ordinal()] = OperatorPriority.LeftFirst;
      }
    }
  }

  private static void makeTransitivelyClosed(OperatorPriority[][] table) {
    int n = table.length;
    boolean changed;
    do {
      changed = false;
      for (int a = 0; a != n; ++a) {
        for (int b = 0; b != n; ++b) {
          if (table[a][b] == OperatorPriority.LeftFirst) {
            for (int c = 0; c != n; ++c) {
              if (table[b][c] == OperatorPriority.LeftFirst && table[a][c] != OperatorPriority.LeftFirst) {
                table[a][c] = OperatorPriority.LeftFirst;
                changed = true;
              }
            }
          }
        }
      }
    }
    while (changed);
  }

  private static void makeSymmetric(OperatorPriority[][] table) {
    int n = table.length;
    for (int a = 0; a != n; ++a) {
      for (int b = 0; b != n; ++b) {
        if (table[a][b] == OperatorPriority.LeftFirst) {
          if (table[b][a] == OperatorPriority.LeftFirst) {
            throw new IllegalStateException("inconsistent lookup table entries");
          }
          table[b][a] = OperatorPriority.RightFirst;
        }
      }
    }
  }

  private static void addAssociativityRules(OperatorPriority[][] table) {
    // Associativity rules occupy the diagonal

    // For prefix operators, RightFirst would mean `@@x` is `@(@x)` and
    // Ambiguous would mean it's an error. LeftFirst is meaningless.
    for (PrecedenceGroup prefix : new PrecedenceGroup[]{TermPrefix, If}) {
      table[prefix.ordinal()][prefix.ordinal()] = OperatorPriority.RightFirst;
    }

    // Postfix operators are symmetric with prefix operators.
    for (PrecedenceGroup postfix : new PrecedenceGroup[]{TypePostfix}) {
      table[postfix.ordinal()][postfix.ordinal()] = OperatorPriority.LeftFirst;
    }

    // Traditionally-associative operators are given left-to-right
    // associativity.
    for (PrecedenceGroup assoc : new PrecedenceGroup[]{Multiplicative, Additive, BitwiseAnd, BitwiseOr, BitwiseXor,
      LogicalAnd, LogicalOr}) {
      table[assoc.ordinal()][assoc.ordinal()] = OperatorPriority.LeftFirst;
    }

    // For other operators, we require explicit parentheses.
  }

  private static void consistencyCheck(OperatorPriority[][] table) {
    int highest = Highest.ordinal();
    int lowest = Lowest.ordinal();
    for (int level = 0; level != table.length; ++level) {
      if (level != highest &&
          !(table[highest][level] == OperatorPriority.LeftFirst && table[level][highest] == OperatorPriority.RightFirst)) {
        throw new IllegalStateException("Highest is not highest priority");
      }
      if (level != lowest &&
          !(table[lowest][level] == OperatorPriority.RightFirst && table[level][lowest] == OperatorPriority.LeftFirst)) {
        throw new IllegalStateException("Lowest is not lowest priority");
      }
    }
  }
}
