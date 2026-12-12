package cb.psi.parse;

import cb.CbLanguage;
import cb.psi.CbToken;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import com.intellij.psi.tree.IFileElementType;

/**
 * Parse node kinds, a port of carbon-lang/toolchain/parse/node_kind.def.
 * <p>
 * Every Carbon node becomes a composite PSI node with the same name. A Carbon leaf node becomes a
 * composite wrapping its single token, or an empty composite when Carbon adds the leaf at a token
 * without consuming it (e.g. a missing {@code LibraryName}).
 * <p>
 * Carbon nodes which exist only to bracket a subtree in the postorder tree and don't own a token are
 * not created; the enclosing composite already marks the start. Currently: {@code Placeholder},
 * {@code InvalidParseStart}.
 * <p>
 * Like Carbon's NodeKind, this class is both the type and the list of its values: each node kind is
 * a constant here, and is the {@link IElementType} of its PSI nodes.
 */
public final class NodeKind extends IElementType {

  private NodeKind(@NotNull @NonNls String name) {
    super(name, CbLanguage.INSTANCE);
  }

  /** The element type of the file's root node. */
  public static final IFileElementType FileNodeType = new IFileElementType(CbLanguage.INSTANCE);

  // ---- Errors and recovery ----
  public static final NodeKind InvalidParse = new NodeKind("InvalidParse");
  public static final NodeKind InvalidParseSubtree = new NodeKind("InvalidParseSubtree");

  // ---- Match statements ----
  public static final NodeKind MatchIntroducer = new NodeKind("MatchIntroducer");
  public static final NodeKind MatchConditionStart = new NodeKind("MatchConditionStart");
  /** `(x)` after `match`: the MatchConditionStart, the expression and the `)`. */
  public static final NodeKind MatchCondition = new NodeKind("MatchCondition");
  /** `match (x) {`: the MatchIntroducer, the MatchCondition and the `{`. */
  public static final NodeKind MatchStatementStart = new NodeKind("MatchStatementStart");
  public static final NodeKind MatchCaseIntroducer = new NodeKind("MatchCaseIntroducer");
  public static final NodeKind MatchCaseGuardIntroducer = new NodeKind("MatchCaseGuardIntroducer");
  public static final NodeKind MatchCaseGuardStart = new NodeKind("MatchCaseGuardStart");
  /** `if (c)` in a case: the MatchCaseGuardIntroducer, the MatchCaseGuardStart, the condition and the `)`. */
  public static final NodeKind MatchCaseGuard = new NodeKind("MatchCaseGuard");
  /** `case p if (c) =>`: the MatchCaseIntroducer, the pattern, the optional MatchCaseGuard and the `=>`. */
  public static final NodeKind MatchCase = new NodeKind("MatchCase");
  public static final NodeKind MatchDefaultIntroducer = new NodeKind("MatchDefaultIntroducer");
  /** `default =>`: the MatchDefaultIntroducer and the `=>`. */
  public static final NodeKind MatchDefault = new NodeKind("MatchDefault");
  /** The MatchCase or MatchDefault, and the `{`. */
  public static final NodeKind MatchHandlerStart = new NodeKind("MatchHandlerStart");
  /** The MatchHandlerStart, the statements and the `}`. */
  public static final NodeKind MatchHandler = new NodeKind("MatchHandler");
  /** The MatchStatementStart, the MatchHandlers and the `}`. */
  public static final NodeKind MatchStatement = new NodeKind("MatchStatement");

  // ---- Declarations ----
  public static final NodeKind EmptyDecl = new NodeKind("EmptyDecl");

  // ---- Declaration names ----

  /** A name which can't be followed by parameters, e.g. `A` in `A.B`, or a name in `namespace A;`. */
  public static final NodeKind IdentifierNameNotBeforeSignature = new NodeKind("IdentifierNameNotBeforeSignature");
  /** A name followed by parameters or a return type, e.g. `F` in `fn F()`. */
  public static final NodeKind IdentifierNameMaybeBeforeSignature = new NodeKind("IdentifierNameMaybeBeforeSignature");
  /** A name qualifier with parameters, `A(T:! type).`: the name, its parameters and the `.`. */
  public static final NodeKind IdentifierNameQualifierWithParams = new NodeKind("IdentifierNameQualifierWithParams");
  /** A name qualifier without parameters, `A.`: the name and the `.`. */
  public static final NodeKind IdentifierNameQualifierWithoutParams = new NodeKind("IdentifierNameQualifierWithoutParams");

  // ---- Expressions ----

  // Names.
  public static final NodeKind IdentifierNameExpr = new NodeKind("IdentifierNameExpr");
  public static final NodeKind SelfValueNameExpr = new NodeKind("SelfValueNameExpr");
  public static final NodeKind SelfTypeNameExpr = new NodeKind("SelfTypeNameExpr");
  /** `base` as a member name: `x.base`. */
  public static final NodeKind BaseName = new NodeKind("BaseName");
  public static final NodeKind PackageExpr = new NodeKind("PackageExpr");
  public static final NodeKind CoreNameExpr = new NodeKind("CoreNameExpr");
  public static final NodeKind CppNameExpr = new NodeKind("CppNameExpr");
  /** `$0`. */
  public static final NodeKind PositionalParamExpr = new NodeKind("PositionalParamExpr");

  // Literals. Carbon: CARBON_PARSE_NODE_KIND_TOKEN_LITERAL and the literal expressions.
  public static final NodeKind BoolLiteralFalse = new NodeKind("BoolLiteralFalse");
  public static final NodeKind BoolLiteralTrue = new NodeKind("BoolLiteralTrue");
  public static final NodeKind IntLiteral = new NodeKind("IntLiteral");
  public static final NodeKind RealLiteral = new NodeKind("RealLiteral");
  public static final NodeKind CharLiteral = new NodeKind("CharLiteral");
  public static final NodeKind StringLiteral = new NodeKind("StringLiteral");
  public static final NodeKind AutoTypeLiteral = new NodeKind("AutoTypeLiteral");
  public static final NodeKind BoolTypeLiteral = new NodeKind("BoolTypeLiteral");
  public static final NodeKind CharTypeLiteral = new NodeKind("CharTypeLiteral");
  public static final NodeKind FloatTypeLiteral = new NodeKind("FloatTypeLiteral");
  public static final NodeKind IntTypeLiteral = new NodeKind("IntTypeLiteral");
  public static final NodeKind StringTypeLiteral = new NodeKind("StringTypeLiteral");
  public static final NodeKind TypeTypeLiteral = new NodeKind("TypeTypeLiteral");
  public static final NodeKind UnsignedIntTypeLiteral = new NodeKind("UnsignedIntTypeLiteral");

  // Member access.
  /** `x.name`: the object expression, the `.`, and the name. */
  public static final NodeKind MemberAccessExpr = new NodeKind("MemberAccessExpr");
  /** `p->name`: the pointer expression, the `->`, and the name. */
  public static final NodeKind PointerMemberAccessExpr = new NodeKind("PointerMemberAccessExpr");

  // Parentheses, tuples, calls and indexing.
  /** The `(` of a parenthesized expression. */
  public static final NodeKind ParenExprStart = new NodeKind("ParenExprStart");
  /** `(expr)`: the ParenExprStart, the expression and the `)`. */
  public static final NodeKind ParenExpr = new NodeKind("ParenExpr");
  /** The `(` of a tuple literal. */
  public static final NodeKind TupleLiteralStart = new NodeKind("TupleLiteralStart");
  /** A `,` in a tuple literal or call arguments. */
  public static final NodeKind TupleLiteralComma = new NodeKind("TupleLiteralComma");
  /** `(a, b)`: the TupleLiteralStart, the elements and commas, and the `)`. */
  public static final NodeKind TupleLiteral = new NodeKind("TupleLiteral");
  /** The callee and the `(` of a call. */
  public static final NodeKind CallExprStart = new NodeKind("CallExprStart");
  /** `f(a, b)`: the CallExprStart, the arguments and commas, and the `)`. */
  public static final NodeKind CallExpr = new NodeKind("CallExpr");
  /** The indexed expression and the `[` of an index expression. */
  public static final NodeKind IndexExprStart = new NodeKind("IndexExprStart");
  /** `a[i]`: the IndexExprStart, the index and the `]`. */
  public static final NodeKind IndexExpr = new NodeKind("IndexExpr");
  // Struct literals.
  /** `.name` in a struct literal or struct type literal: the `.` and the name. */
  public static final NodeKind StructFieldDesignator = new NodeKind("StructFieldDesignator");
  /** The `{` of a struct literal, or of an empty `{}`. */
  public static final NodeKind StructLiteralStart = new NodeKind("StructLiteralStart");
  /** `.name = value`: the StructFieldDesignator, the `=` and the value. */
  public static final NodeKind StructLiteralField = new NodeKind("StructLiteralField");
  public static final NodeKind StructLiteralComma = new NodeKind("StructLiteralComma");
  /** `{.a = 1, .b = 2}`: the StructLiteralStart, the fields and commas, and the `}`. */
  public static final NodeKind StructLiteral = new NodeKind("StructLiteral");
  /** The `{` of a struct type literal. */
  public static final NodeKind StructTypeLiteralStart = new NodeKind("StructTypeLiteralStart");
  /** `.name: type`: the StructFieldDesignator, the `:` and the type. */
  public static final NodeKind StructTypeLiteralField = new NodeKind("StructTypeLiteralField");
  public static final NodeKind StructTypeLiteralComma = new NodeKind("StructTypeLiteralComma");
  /** `{.a: i32, .b: i32}`: the StructTypeLiteralStart, the fields and commas, and the `}`. */
  public static final NodeKind StructTypeLiteral = new NodeKind("StructTypeLiteral");

  /** `.name` or `.Self` without an object, e.g. in `where .Self impls I`: the `.` and the name. */
  public static final NodeKind DesignatorExpr = new NodeKind("DesignatorExpr");
  /** `Self` in a designator `.Self`. */
  public static final NodeKind SelfTypeName = new NodeKind("SelfTypeName");

  // Operators. Carbon: CARBON_PARSE_NODE_KIND_PREFIX_OPERATOR, CARBON_PARSE_NODE_KIND_INFIX_OPERATOR
  // and CARBON_PARSE_NODE_KIND_POSTFIX_OPERATOR. A prefix operator node contains the operator and its
  // operand; an infix one, both operands and the operator between them; a postfix one, the operand and
  // the operator.
  public static final NodeKind PrefixOperatorAmp = new NodeKind("PrefixOperatorAmp");
  public static final NodeKind PrefixOperatorCaret = new NodeKind("PrefixOperatorCaret");
  public static final NodeKind PrefixOperatorConst = new NodeKind("PrefixOperatorConst");
  public static final NodeKind PrefixOperatorExpand = new NodeKind("PrefixOperatorExpand");
  public static final NodeKind PrefixOperatorNot = new NodeKind("PrefixOperatorNot");
  public static final NodeKind PrefixOperatorMinus = new NodeKind("PrefixOperatorMinus");
  public static final NodeKind PrefixOperatorMinusMinus = new NodeKind("PrefixOperatorMinusMinus");
  public static final NodeKind PrefixOperatorPartial = new NodeKind("PrefixOperatorPartial");
  public static final NodeKind PrefixOperatorPlusPlus = new NodeKind("PrefixOperatorPlusPlus");
  public static final NodeKind PrefixOperatorRef = new NodeKind("PrefixOperatorRef");
  public static final NodeKind PrefixOperatorStar = new NodeKind("PrefixOperatorStar");
  public static final NodeKind InfixOperatorAmp = new NodeKind("InfixOperatorAmp");
  public static final NodeKind InfixOperatorAmpEqual = new NodeKind("InfixOperatorAmpEqual");
  public static final NodeKind InfixOperatorAs = new NodeKind("InfixOperatorAs");
  public static final NodeKind InfixOperatorCaret = new NodeKind("InfixOperatorCaret");
  public static final NodeKind InfixOperatorCaretEqual = new NodeKind("InfixOperatorCaretEqual");
  public static final NodeKind InfixOperatorEqual = new NodeKind("InfixOperatorEqual");
  public static final NodeKind InfixOperatorEqualEqual = new NodeKind("InfixOperatorEqualEqual");
  public static final NodeKind InfixOperatorExclaimEqual = new NodeKind("InfixOperatorExclaimEqual");
  public static final NodeKind InfixOperatorGreater = new NodeKind("InfixOperatorGreater");
  public static final NodeKind InfixOperatorGreaterEqual = new NodeKind("InfixOperatorGreaterEqual");
  public static final NodeKind InfixOperatorGreaterGreater = new NodeKind("InfixOperatorGreaterGreater");
  public static final NodeKind InfixOperatorGreaterGreaterEqual = new NodeKind("InfixOperatorGreaterGreaterEqual");
  public static final NodeKind InfixOperatorLess = new NodeKind("InfixOperatorLess");
  public static final NodeKind InfixOperatorLessEqual = new NodeKind("InfixOperatorLessEqual");
  public static final NodeKind InfixOperatorLessEqualGreater = new NodeKind("InfixOperatorLessEqualGreater");
  public static final NodeKind InfixOperatorLessLess = new NodeKind("InfixOperatorLessLess");
  public static final NodeKind InfixOperatorLessLessEqual = new NodeKind("InfixOperatorLessLessEqual");
  public static final NodeKind InfixOperatorMinus = new NodeKind("InfixOperatorMinus");
  public static final NodeKind InfixOperatorMinusEqual = new NodeKind("InfixOperatorMinusEqual");
  public static final NodeKind InfixOperatorPercent = new NodeKind("InfixOperatorPercent");
  public static final NodeKind InfixOperatorPercentEqual = new NodeKind("InfixOperatorPercentEqual");
  public static final NodeKind InfixOperatorPipe = new NodeKind("InfixOperatorPipe");
  public static final NodeKind InfixOperatorPipeEqual = new NodeKind("InfixOperatorPipeEqual");
  public static final NodeKind InfixOperatorPlus = new NodeKind("InfixOperatorPlus");
  public static final NodeKind InfixOperatorPlusEqual = new NodeKind("InfixOperatorPlusEqual");
  public static final NodeKind InfixOperatorSlash = new NodeKind("InfixOperatorSlash");
  public static final NodeKind InfixOperatorSlashEqual = new NodeKind("InfixOperatorSlashEqual");
  public static final NodeKind InfixOperatorStar = new NodeKind("InfixOperatorStar");
  public static final NodeKind InfixOperatorStarEqual = new NodeKind("InfixOperatorStarEqual");
  public static final NodeKind PostfixOperatorStar = new NodeKind("PostfixOperatorStar");

  /**
   * The first operand of `and`. Carbon adds it so that checking can insert control flow between the
   * operands. Contains the operand, but not the `and`.
   */
  public static final NodeKind ShortCircuitOperandAnd = new NodeKind("ShortCircuitOperandAnd");
  /** The first operand of `or`, like {@link #ShortCircuitOperandAnd}. */
  public static final NodeKind ShortCircuitOperandOr = new NodeKind("ShortCircuitOperandOr");
  /** `a and b`: the ShortCircuitOperandAnd, the `and`, and the second operand. */
  public static final NodeKind ShortCircuitOperatorAnd = new NodeKind("ShortCircuitOperatorAnd");
  /** `a or b`: the ShortCircuitOperandOr, the `or`, and the second operand. */
  public static final NodeKind ShortCircuitOperatorOr = new NodeKind("ShortCircuitOperatorOr");
  /** `unsafe` before an operator, `a unsafe as T`: the first operand and the `unsafe`. */
  public static final NodeKind UnsafeModifier = new NodeKind("UnsafeModifier");

  // ---- Patterns ----

  // Binding names.
  /** `self` as a binding name. */
  public static final NodeKind SelfValueName = new NodeKind("SelfValueName");
  /** `_` as a binding name. */
  public static final NodeKind UnderscoreName = new NodeKind("UnderscoreName");
  /** `template` and the binding name, `template T`. */
  public static final NodeKind TemplateBindingName = new NodeKind("TemplateBindingName");
  /** `ref` and the binding name, `ref x`. */
  public static final NodeKind RefBindingName = new NodeKind("RefBindingName");
  /** `runtime` and the binding name, `runtime x`. */
  public static final NodeKind RuntimeBindingName = new NodeKind("RuntimeBindingName");

  // Binding patterns: the name, the type start (`:`, `:!` or `:?`) and the type.
  /** The `:` before the type of a runtime or form binding. */
  public static final NodeKind BindingPatternTypeStart = new NodeKind("BindingPatternTypeStart");
  /** The `:` before the type of a compile-time binding. */
  public static final NodeKind CompileTimeBindingPatternTypeStart = new NodeKind("CompileTimeBindingPatternTypeStart");
  /** `x: T`, a runtime binding. */
  public static final NodeKind LetBindingPattern = new NodeKind("LetBindingPattern");
  /** `x: T` inside a `var` pattern. */
  public static final NodeKind VarBindingPattern = new NodeKind("VarBindingPattern");
  /** `T: type` where it's generic by context, or `generic T: type`. */
  public static final NodeKind CompileTimeBindingPattern = new NodeKind("CompileTimeBindingPattern");
  /** `x:? T`, a form binding. */
  public static final NodeKind FormBindingPattern = new NodeKind("FormBindingPattern");
  /** `self` without a type. */
  public static final NodeKind SelfBindingPattern = new NodeKind("SelfBindingPattern");
  /** The `{` of a struct pattern. */
  public static final NodeKind StructPatternStart = new NodeKind("StructPatternStart");
  /** `.a = pattern`: the StructFieldDesignator, the `=` and the pattern. */
  public static final NodeKind StructPatternDesignatedField = new NodeKind("StructPatternDesignatedField");
  /** A `_` field in a struct pattern, `{.a = x, _}`. */
  public static final NodeKind PatternListUnderscoreField = new NodeKind("PatternListUnderscoreField");
  /** `{.a = x, b: i32}`: the StructPatternStart, the fields and commas, and the `}`. */
  public static final NodeKind StructPattern = new NodeKind("StructPattern");
  public static final NodeKind StructPatternFieldLetBindingPattern = new NodeKind("StructPatternFieldLetBindingPattern");
  public static final NodeKind StructPatternFieldVarBindingPattern = new NodeKind("StructPatternFieldVarBindingPattern");

  // Pattern modifiers.
  /** `var` and the pattern after it, inside a pattern; or the pattern of a `var` declaration. */
  public static final NodeKind VariablePattern = new NodeKind("VariablePattern");
  /** `unused` and the pattern after it. */
  public static final NodeKind UnusedPattern = new NodeKind("UnusedPattern");

  // Pattern lists.
  /** The `(` of a tuple pattern or parenthesized pattern. */
  public static final NodeKind TuplePatternStart = new NodeKind("TuplePatternStart");
  /** A `,` in a pattern list. */
  public static final NodeKind PatternListComma = new NodeKind("PatternListComma");
  /** `(a: i32, b: i32)`: the TuplePatternStart, the elements and commas, and the `)`. */
  public static final NodeKind TuplePattern = new NodeKind("TuplePattern");
  /** `(a: i32)`: the TuplePatternStart, the pattern and the `)`. */
  public static final NodeKind ParenPattern = new NodeKind("ParenPattern");
  /** The `(` of explicit parameters. */
  public static final NodeKind ExplicitParamListStart = new NodeKind("ExplicitParamListStart");
  /** `(x: i32)`: explicit parameters. */
  public static final NodeKind ExplicitParamList = new NodeKind("ExplicitParamList");
  /** The `[` of implicit parameters. */
  public static final NodeKind ImplicitParamListStart = new NodeKind("ImplicitParamListStart");
  /** `[T:! type]`: implicit (deduced) parameters. */
  public static final NodeKind ImplicitParamList = new NodeKind("ImplicitParamList");
  /** The `=` before a default value. */
  public static final NodeKind DefaultValueExprStart = new NodeKind("DefaultValueExprStart");
  /** `_` as a default value: unspecified. */
  public static final NodeKind DefaultValueUnspecified = new NodeKind("DefaultValueUnspecified");
  /** A pattern with a default value, `x: i32 = 0`: the pattern, the DefaultValueExprStart and the value. */
  public static final NodeKind DefaultValuePattern = new NodeKind("DefaultValuePattern");

  // ---- Let and var ----
  public static final NodeKind LetIntroducer = new NodeKind("LetIntroducer");
  /** The `=` of a `let`. */
  public static final NodeKind LetInitializer = new NodeKind("LetInitializer");
  public static final NodeKind LetDecl = new NodeKind("LetDecl");
  public static final NodeKind VariableIntroducer = new NodeKind("VariableIntroducer");
  /** The `=` of a `var`. */
  public static final NodeKind VariableInitializer = new NodeKind("VariableInitializer");
  public static final NodeKind VariableDecl = new NodeKind("VariableDecl");
  /** `let` in an interface. */
  public static final NodeKind AssociatedConstantIntroducer = new NodeKind("AssociatedConstantIntroducer");
  /** `N: T` of an associated constant: the name, the `:` and the type. */
  public static final NodeKind AssociatedConstantNameAndType = new NodeKind("AssociatedConstantNameAndType");
  /** The `=` of an associated constant's default value. */
  public static final NodeKind AssociatedConstantInitializer = new NodeKind("AssociatedConstantInitializer");
  public static final NodeKind AssociatedConstantDecl = new NodeKind("AssociatedConstantDecl");

  // ---- If expressions ----
  public static final NodeKind IfExprIf = new NodeKind("IfExprIf");
  public static final NodeKind IfExprThen = new NodeKind("IfExprThen");
  public static final NodeKind IfExprElse = new NodeKind("IfExprElse");

  // ---- Where expressions and where assignments ----
  public static final NodeKind RewriteDesignatorExpr = new NodeKind("RewriteDesignatorExpr");
  public static final NodeKind RequirementAnd = new NodeKind("RequirementAnd");
  public static final NodeKind RequirementEqual = new NodeKind("RequirementEqual");
  public static final NodeKind RequirementEqualEqual = new NodeKind("RequirementEqualEqual");
  public static final NodeKind RequirementImpls = new NodeKind("RequirementImpls");
  public static final NodeKind WhereExpr = new NodeKind("WhereExpr");
  public static final NodeKind WhereOperand = new NodeKind("WhereOperand");
  public static final NodeKind WhereAssignmentIntroducer = new NodeKind("WhereAssignmentIntroducer");
  public static final NodeKind WhereAssignmentOperator = new NodeKind("WhereAssignmentOperator");
  public static final NodeKind WhereAssignmentDecl = new NodeKind("WhereAssignmentDecl");

  // ---- Statements ----
  public static final NodeKind CodeBlockStart = new NodeKind("CodeBlockStart");
  public static final NodeKind CodeBlock = new NodeKind("CodeBlock");
  public static final NodeKind ExprStatement = new NodeKind("ExprStatement");
  public static final NodeKind BreakStatementStart = new NodeKind("BreakStatementStart");
  public static final NodeKind BreakStatement = new NodeKind("BreakStatement");
  public static final NodeKind ContinueStatementStart = new NodeKind("ContinueStatementStart");
  public static final NodeKind ContinueStatement = new NodeKind("ContinueStatement");
  public static final NodeKind ReturnStatementStart = new NodeKind("ReturnStatementStart");
  public static final NodeKind ReturnVarModifier = new NodeKind("ReturnVarModifier");
  public static final NodeKind ReturnStatement = new NodeKind("ReturnStatement");
  public static final NodeKind ForHeaderStart = new NodeKind("ForHeaderStart");
  public static final NodeKind ForIn = new NodeKind("ForIn");
  public static final NodeKind ForHeader = new NodeKind("ForHeader");
  public static final NodeKind ForStatement = new NodeKind("ForStatement");
  public static final NodeKind IfConditionStart = new NodeKind("IfConditionStart");
  public static final NodeKind IfCondition = new NodeKind("IfCondition");
  public static final NodeKind IfStatementElse = new NodeKind("IfStatementElse");
  public static final NodeKind IfStatement = new NodeKind("IfStatement");
  public static final NodeKind WhileConditionStart = new NodeKind("WhileConditionStart");
  public static final NodeKind WhileCondition = new NodeKind("WhileCondition");
  public static final NodeKind WhileStatement = new NodeKind("WhileStatement");
  public static final NodeKind PackExpansionStart = new NodeKind("PackExpansionStart");
  public static final NodeKind PackExpansionStatement = new NodeKind("PackExpansionStatement");
  public static final NodeKind ReturnedModifier = new NodeKind("ReturnedModifier");

  // ---- Impl ----
  public static final NodeKind ImplIntroducer = new NodeKind("ImplIntroducer");
  public static final NodeKind ImplDefinitionStart = new NodeKind("ImplDefinitionStart");
  public static final NodeKind ImplDefinition = new NodeKind("ImplDefinition");
  public static final NodeKind ImplDecl = new NodeKind("ImplDecl");
  public static final NodeKind Forall = new NodeKind("Forall");
  public static final NodeKind ImplTypeAs = new NodeKind("ImplTypeAs");
  public static final NodeKind ImplDefaultSelfAs = new NodeKind("ImplDefaultSelfAs");

  // ---- Other declarations ----
  public static final NodeKind AdaptIntroducer = new NodeKind("AdaptIntroducer");
  public static final NodeKind AdaptDecl = new NodeKind("AdaptDecl");
  public static final NodeKind BaseIntroducer = new NodeKind("BaseIntroducer");
  public static final NodeKind BaseColon = new NodeKind("BaseColon");
  public static final NodeKind BaseDecl = new NodeKind("BaseDecl");
  public static final NodeKind ChoiceIntroducer = new NodeKind("ChoiceIntroducer");
  public static final NodeKind ChoiceDefinitionStart = new NodeKind("ChoiceDefinitionStart");
  public static final NodeKind ChoiceDefinition = new NodeKind("ChoiceDefinition");
  public static final NodeKind ChoiceAlternativeListComma = new NodeKind("ChoiceAlternativeListComma");
  public static final NodeKind FriendIntroducer = new NodeKind("FriendIntroducer");
  public static final NodeKind FriendDecl = new NodeKind("FriendDecl");
  public static final NodeKind InlineIntroducer = new NodeKind("InlineIntroducer");
  public static final NodeKind InlineImportBody = new NodeKind("InlineImportBody");
  public static final NodeKind InlineCppDecl = new NodeKind("InlineCppDecl");
  public static final NodeKind MatchFirstIntroducer = new NodeKind("MatchFirstIntroducer");
  public static final NodeKind MatchFirstDefinitionStart = new NodeKind("MatchFirstDefinitionStart");
  public static final NodeKind MatchFirst = new NodeKind("MatchFirst");
  public static final NodeKind ObserveIntroducer = new NodeKind("ObserveIntroducer");
  public static final NodeKind ObserveEqualEqual = new NodeKind("ObserveEqualEqual");
  public static final NodeKind ObserveImpls = new NodeKind("ObserveImpls");
  public static final NodeKind ObserveDecl = new NodeKind("ObserveDecl");
  public static final NodeKind RequireIntroducer = new NodeKind("RequireIntroducer");
  public static final NodeKind RequireTypeImpls = new NodeKind("RequireTypeImpls");
  public static final NodeKind RequireDefaultSelfImpls = new NodeKind("RequireDefaultSelfImpls");
  public static final NodeKind RequireDecl = new NodeKind("RequireDecl");

  // ---- Array, typeof, form literal and lambda expressions ----
  public static final NodeKind ArrayExprKeyword = new NodeKind("ArrayExprKeyword");
  public static final NodeKind ArrayExprOpenParen = new NodeKind("ArrayExprOpenParen");
  public static final NodeKind ArrayExprComma = new NodeKind("ArrayExprComma");
  public static final NodeKind ArrayExpr = new NodeKind("ArrayExpr");
  public static final NodeKind TypeOfExprKeyword = new NodeKind("TypeOfExprKeyword");
  public static final NodeKind TypeOfExprOpenParen = new NodeKind("TypeOfExprOpenParen");
  public static final NodeKind TypeOfExpr = new NodeKind("TypeOfExpr");
  public static final NodeKind FormLiteralKeyword = new NodeKind("FormLiteralKeyword");
  public static final NodeKind FormLiteralOpenParen = new NodeKind("FormLiteralOpenParen");
  public static final NodeKind FormLiteral = new NodeKind("FormLiteral");
  public static final NodeKind LambdaIntroducer = new NodeKind("LambdaIntroducer");
  public static final NodeKind LambdaDefinitionStart = new NodeKind("LambdaDefinitionStart");
  public static final NodeKind Lambda = new NodeKind("Lambda");
  public static final NodeKind LambdaTerseDefinitionStart = new NodeKind("LambdaTerseDefinitionStart");
  public static final NodeKind LambdaTerseDefinition = new NodeKind("LambdaTerseDefinition");

  // ---- Functions ----
  public static final NodeKind FunctionIntroducer = new NodeKind("FunctionIntroducer");
  public static final NodeKind ReturnType = new NodeKind("ReturnType");
  public static final NodeKind ReturnForm = new NodeKind("ReturnForm");
  public static final NodeKind FunctionDefinitionStart = new NodeKind("FunctionDefinitionStart");
  public static final NodeKind FunctionDefinition = new NodeKind("FunctionDefinition");
  public static final NodeKind FunctionTerseDefinitionStart = new NodeKind("FunctionTerseDefinitionStart");
  public static final NodeKind FunctionTerseDefinition = new NodeKind("FunctionTerseDefinition");
  public static final NodeKind FunctionDecl = new NodeKind("FunctionDecl");
  public static final NodeKind BuiltinFunctionDefinitionStart = new NodeKind("BuiltinFunctionDefinitionStart");
  public static final NodeKind BuiltinName = new NodeKind("BuiltinName");
  public static final NodeKind BuiltinFunctionDefinition = new NodeKind("BuiltinFunctionDefinition");

  // ---- Primitive forms (`-> ref T`); the rest of form literals isn't ported ----
  public static final NodeKind RefPrimitiveForm = new NodeKind("RefPrimitiveForm");
  public static final NodeKind VarPrimitiveForm = new NodeKind("VarPrimitiveForm");
  public static final NodeKind ValPrimitiveForm = new NodeKind("ValPrimitiveForm");

  // ---- Alias ----
  public static final NodeKind AliasIntroducer = new NodeKind("AliasIntroducer");
  public static final NodeKind AliasInitializer = new NodeKind("AliasInitializer");
  public static final NodeKind Alias = new NodeKind("Alias");

  // ---- Types: class, interface, constraint ----
  public static final NodeKind ClassIntroducer = new NodeKind("ClassIntroducer");
  public static final NodeKind ClassDefinitionStart = new NodeKind("ClassDefinitionStart");
  public static final NodeKind ClassDefinition = new NodeKind("ClassDefinition");
  public static final NodeKind ClassDecl = new NodeKind("ClassDecl");

  public static final NodeKind InterfaceIntroducer = new NodeKind("InterfaceIntroducer");
  public static final NodeKind InterfaceDefinitionStart = new NodeKind("InterfaceDefinitionStart");
  public static final NodeKind InterfaceDefinition = new NodeKind("InterfaceDefinition");
  public static final NodeKind InterfaceDecl = new NodeKind("InterfaceDecl");

  public static final NodeKind NamedConstraintIntroducer = new NodeKind("NamedConstraintIntroducer");
  public static final NodeKind NamedConstraintDefinitionStart = new NodeKind("NamedConstraintDefinitionStart");
  public static final NodeKind NamedConstraintDefinition = new NodeKind("NamedConstraintDefinition");
  public static final NodeKind NamedConstraintDecl = new NodeKind("NamedConstraintDecl");

  // ---- Namespace ----
  public static final NodeKind NamespaceStart = new NodeKind("NamespaceStart");
  public static final NodeKind Namespace = new NodeKind("Namespace");

  // ---- Packaging ----
  public static final NodeKind IdentifierPackageName = new NodeKind("IdentifierPackageName");
  public static final NodeKind CorePackageName = new NodeKind("CorePackageName");
  public static final NodeKind CppPackageName = new NodeKind("CppPackageName");
  public static final NodeKind LibraryName = new NodeKind("LibraryName");

  public static final NodeKind PackageIntroducer = new NodeKind("PackageIntroducer");
  public static final NodeKind PackageDecl = new NodeKind("PackageDecl");

  public static final NodeKind ImportIntroducer = new NodeKind("ImportIntroducer");
  public static final NodeKind ImportDecl = new NodeKind("ImportDecl");

  public static final NodeKind DefaultLibrary = new NodeKind("DefaultLibrary");
  public static final NodeKind LibraryIntroducer = new NodeKind("LibraryIntroducer");
  public static final NodeKind LibraryDecl = new NodeKind("LibraryDecl");

  public static final NodeKind LibrarySpecifier = new NodeKind("LibrarySpecifier");

  public static final NodeKind ExportIntroducer = new NodeKind("ExportIntroducer");
  public static final NodeKind ExportDecl = new NodeKind("ExportDecl");

  public static final NodeKind InlineImportSpecifier = new NodeKind("InlineImportSpecifier");

  // ---- Modifiers ----
  public static final NodeKind ExternModifierWithLibrary = new NodeKind("ExternModifierWithLibrary");
  public static final NodeKind ExternModifier = new NodeKind("ExternModifier");

  // CARBON_PARSE_NODE_KIND_TOKEN_MODIFIER(Name): the node kind is Name##Modifier.
  public static final NodeKind AbstractModifier = new NodeKind("AbstractModifier");
  public static final NodeKind BaseModifier = new NodeKind("BaseModifier");
  public static final NodeKind DefaultModifier = new NodeKind("DefaultModifier");
  public static final NodeKind EvalModifier = new NodeKind("EvalModifier");
  public static final NodeKind ExportModifier = new NodeKind("ExportModifier");
  public static final NodeKind ExtendModifier = new NodeKind("ExtendModifier");
  public static final NodeKind FinalModifier = new NodeKind("FinalModifier");
  public static final NodeKind ImplModifier = new NodeKind("ImplModifier");
  public static final NodeKind MustEvalModifier = new NodeKind("MustEvalModifier");
  public static final NodeKind OverrideModifier = new NodeKind("OverrideModifier");
  public static final NodeKind PrivateModifier = new NodeKind("PrivateModifier");
  public static final NodeKind ProtectedModifier = new NodeKind("ProtectedModifier");
  public static final NodeKind StaticModifier = new NodeKind("StaticModifier");
  public static final NodeKind VirtualModifier = new NodeKind("VirtualModifier");

  /** The tokens listed with CARBON_PARSE_NODE_KIND_PREFIX_OPERATOR, mapped to their node kinds. */
  private static final Map<IElementType, NodeKind> PREFIX_OPERATORS = Map.ofEntries(
    Map.entry(CbToken.Amp, PrefixOperatorAmp),
    Map.entry(CbToken.Caret, PrefixOperatorCaret),
    Map.entry(CbToken.Const, PrefixOperatorConst),
    Map.entry(CbToken.Expand, PrefixOperatorExpand),
    Map.entry(CbToken.Not, PrefixOperatorNot),
    Map.entry(CbToken.Minus, PrefixOperatorMinus),
    Map.entry(CbToken.MinusMinus, PrefixOperatorMinusMinus),
    Map.entry(CbToken.Partial, PrefixOperatorPartial),
    Map.entry(CbToken.PlusPlus, PrefixOperatorPlusPlus),
    Map.entry(CbToken.Ref, PrefixOperatorRef),
    Map.entry(CbToken.Star, PrefixOperatorStar)
  );

  /** The tokens listed with CARBON_PARSE_NODE_KIND_INFIX_OPERATOR, mapped to their node kinds. */
  private static final Map<IElementType, NodeKind> INFIX_OPERATORS = Map.ofEntries(
    Map.entry(CbToken.Amp, InfixOperatorAmp),
    Map.entry(CbToken.AmpEqual, InfixOperatorAmpEqual),
    Map.entry(CbToken.As, InfixOperatorAs),
    Map.entry(CbToken.Caret, InfixOperatorCaret),
    Map.entry(CbToken.CaretEqual, InfixOperatorCaretEqual),
    Map.entry(CbToken.Equal, InfixOperatorEqual),
    Map.entry(CbToken.EqualEqual, InfixOperatorEqualEqual),
    Map.entry(CbToken.ExclaimEqual, InfixOperatorExclaimEqual),
    Map.entry(CbToken.Greater, InfixOperatorGreater),
    Map.entry(CbToken.GreaterEqual, InfixOperatorGreaterEqual),
    Map.entry(CbToken.GreaterGreater, InfixOperatorGreaterGreater),
    Map.entry(CbToken.GreaterGreaterEqual, InfixOperatorGreaterGreaterEqual),
    Map.entry(CbToken.Less, InfixOperatorLess),
    Map.entry(CbToken.LessEqual, InfixOperatorLessEqual),
    Map.entry(CbToken.LessEqualGreater, InfixOperatorLessEqualGreater),
    Map.entry(CbToken.LessLess, InfixOperatorLessLess),
    Map.entry(CbToken.LessLessEqual, InfixOperatorLessLessEqual),
    Map.entry(CbToken.Minus, InfixOperatorMinus),
    Map.entry(CbToken.MinusEqual, InfixOperatorMinusEqual),
    Map.entry(CbToken.Percent, InfixOperatorPercent),
    Map.entry(CbToken.PercentEqual, InfixOperatorPercentEqual),
    Map.entry(CbToken.Pipe, InfixOperatorPipe),
    Map.entry(CbToken.PipeEqual, InfixOperatorPipeEqual),
    Map.entry(CbToken.Plus, InfixOperatorPlus),
    Map.entry(CbToken.PlusEqual, InfixOperatorPlusEqual),
    Map.entry(CbToken.Slash, InfixOperatorSlash),
    Map.entry(CbToken.SlashEqual, InfixOperatorSlashEqual),
    Map.entry(CbToken.Star, InfixOperatorStar),
    Map.entry(CbToken.StarEqual, InfixOperatorStarEqual)
  );

  /** The tokens listed with CARBON_PARSE_NODE_KIND_POSTFIX_OPERATOR, mapped to their node kinds. */
  private static final Map<IElementType, NodeKind> POSTFIX_OPERATORS = Map.ofEntries(
    Map.entry(CbToken.Star, PostfixOperatorStar)
  );

  // IDE-specific: token and node kind sets of the operators above, for the formatter.
  public static final TokenSet PREFIX_OPERATOR_TOKENS = TokenSet.create(PREFIX_OPERATORS.keySet().toArray(IElementType[]::new));
  public static final TokenSet PREFIX_OPERATOR_KINDS = TokenSet.create(PREFIX_OPERATORS.values().toArray(IElementType[]::new));
  public static final TokenSet INFIX_OPERATOR_TOKENS = TokenSet.create(INFIX_OPERATORS.keySet().toArray(IElementType[]::new));
  public static final TokenSet INFIX_OPERATOR_KINDS = TokenSet.create(INFIX_OPERATORS.values().toArray(IElementType[]::new));
  public static final TokenSet POSTFIX_OPERATOR_KINDS = TokenSet.create(POSTFIX_OPERATORS.values().toArray(IElementType[]::new));
  public static final TokenSet SHORT_CIRCUIT_OPERATOR_TOKENS = TokenSet.create(CbToken.And, CbToken.Or);
  public static final TokenSet SHORT_CIRCUIT_OPERATOR_KINDS = TokenSet.create(ShortCircuitOperatorAnd, ShortCircuitOperatorOr);

  /** The node kind of a prefix operator token. Carbon: the switch in HandleExprLoopForPrefixOperator. */
  public static @NotNull NodeKind prefixOperator(@Nullable IElementType token) {
    return operator(PREFIX_OPERATORS, token, "prefix");
  }

  /** The node kind of an infix operator token. Carbon: the switch in HandleExprLoopForInfixOperator. */
  public static @NotNull NodeKind infixOperator(@Nullable IElementType token) {
    return operator(INFIX_OPERATORS, token, "infix");
  }

  /** The node kind of a postfix operator token. Carbon: the switch in HandleExprLoop. */
  public static @NotNull NodeKind postfixOperator(@Nullable IElementType token) {
    return operator(POSTFIX_OPERATORS, token, "postfix");
  }

  private static @NotNull NodeKind operator(@NotNull Map<IElementType, NodeKind> table, @Nullable IElementType token,
                                            @NotNull String fixity) {
    NodeKind kind = token == null ? null : table.get(token);
    if (kind == null) {
      throw new IllegalStateException("Unexpected token kind for " + fixity + " operator: " + token);
    }
    return kind;
  }

  /**
   * The tokens listed with CARBON_PARSE_NODE_KIND_TOKEN_MODIFIER, mapped to their node kinds.
   */
  private static final Map<IElementType, NodeKind> TOKEN_MODIFIERS = Map.ofEntries(
    Map.entry(CbToken.Abstract, AbstractModifier),
    Map.entry(CbToken.Base, BaseModifier),
    Map.entry(CbToken.Default, DefaultModifier),
    Map.entry(CbToken.Eval, EvalModifier),
    Map.entry(CbToken.Export, ExportModifier),
    Map.entry(CbToken.Extend, ExtendModifier),
    Map.entry(CbToken.Final, FinalModifier),
    Map.entry(CbToken.Impl, ImplModifier),
    Map.entry(CbToken.MustEval, MustEvalModifier),
    Map.entry(CbToken.Override, OverrideModifier),
    Map.entry(CbToken.Private, PrivateModifier),
    Map.entry(CbToken.Protected, ProtectedModifier),
    Map.entry(CbToken.Static, StaticModifier),
    Map.entry(CbToken.Virtual, VirtualModifier)
  );

  /** For a token listed with CARBON_PARSE_NODE_KIND_TOKEN_MODIFIER, its node kind; null otherwise. */
  static @Nullable NodeKind tokenModifier(@Nullable IElementType token) {
    // The token is null at the end of file, and Map.ofEntries maps reject null keys.
    return token == null ? null : TOKEN_MODIFIERS.get(token);
  }

  static boolean isTokenModifier(@Nullable IElementType token) {
    return tokenModifier(token) != null;
  }
}
