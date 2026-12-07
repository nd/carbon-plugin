package cb.psi.parse;

/**
 * Parser states, a port of carbon-lang/toolchain/parse/state.def.
 * <p>
 * Names are kept identical to Carbon's so that a state can be looked up in both code bases by name.
 * Only the states that are already ported are listed here; see state.def for the grammar comments
 * describing each state.
 */
public enum StateKind {

  // Handles a single declaration in a scope: modifiers, then the introducer which selects the next
  // state. The variants differ in which introducers are recognized: in an interface, `let` declares
  // an associated constant and `var` isn't allowed.
  //
  // (DeclAsClass and DeclAsInterface share this comment, as in Carbon.)
  //
  // abstract base class ...
  // ^~~~~~~~~~~~~~~~~~~
  //   1. TypeAfterIntroducerAsClass
  //
  // ;
  // ^
  //   (state done)
  //
  // <???> ;
  // ^~~~~~~
  //   (state done)
  DeclAsClass,
  DeclAsInterface,
  DeclAsRegular,

  // Handles the loop over declarations in a scope, ending at `}` or at the end of file.
  //
  // <decl> <decl> ... }
  // ^
  //   1. DeclAs(Class|Interface|Regular)
  //   2. DeclScopeLoopAs(Class|Interface|Regular)
  //
  // }
  // ^
  //   (state done)
  DeclScopeLoopAsClass,
  DeclScopeLoopAsInterface,
  DeclScopeLoopAsRegular,

  // Handles processing of a type after its introducer.
  //
  // class/interface/constraint <...>
  //                           ^
  //   1. DeclNameAndParams
  //   2. DeclOrDefinitionAs(Class|Interface|NamedConstraint)
  TypeAfterIntroducerAsClass,
  TypeAfterIntroducerAsInterface,
  TypeAfterIntroducerAsNamedConstraint,

  // Handles processing of a type after its optional parameters.
  //
  // class/impl/interface/constraint name ( <...> ) {
  //                                                ^
  //   1. DeclScopeLoopAs(Class|Interface|Regular)
  //   2. DeclDefinitionFinishAs(Class|Impl|Interface|NamedConstraint)
  //
  // class/impl/interface/constraint name ( <...> ) ;
  //                                                ^
  // class/impl/interface/constraint name ( <...> ) <???>
  //                                                ^
  //   (state done)
  //
  // Not ported yet: the Impl variant (`impl` needs expressions).
  DeclOrDefinitionAsClass,
  DeclOrDefinitionAsInterface,
  DeclOrDefinitionAsNamedConstraint,

  // Handles parsing after the declaration scope of a type.
  //
  // class/impl/interface/constraint <...> { <...> }
  //                                               ^
  //   (state done)
  DeclDefinitionFinishAsClass,
  DeclDefinitionFinishAsInterface,
  DeclDefinitionFinishAsNamedConstraint,

  // Handles a declaration name and parameters, such as `Foo[T: type](x: T)`.
  //
  // name . <...>
  // ^~~~~~
  //   1. DeclNameAndParams
  //
  // name [ <...> ]
  // ^~~~
  //   1. PatternListAsImplicit
  //   2. DeclNameAndParamsAfterImplicit
  //
  // name ( <...> )
  // ^~~~
  //   1. PatternListAsExplicit
  //   2. DeclNameAndParamsAfterParams
  //
  // name <...>
  // ^~~~
  //   (state done)
  //
  //  <???>
  // ^
  //   (state done)
  DeclNameAndParams,

  // Inside a declaration, conditionally starts explicit parameter handling. Only used after implicit
  // parameters.
  //
  // name [ <...> ] ( <...> )
  //               ^
  //   1. PatternListAsExplicit
  //   2. DeclNameAndParamsAfterParams
  //
  // name [ <...> ] <???>
  //               ^
  //   (state done)
  DeclNameAndParamsAfterImplicit,

  // Inside a declaration, conditionally starts another qualified name. Only used after regular
  // parameters.
  //
  // name [ <...> ] ( <...> ) .
  //                          ^
  //   1. DeclNameAndParams
  //
  // name [ <...> ] ( <...> ) <...>
  //                         ^
  //   (state done)
  DeclNameAndParamsAfterParams,

  // Handles `alias` after the introducer.
  //
  // alias <name> = <expr> ;
  //      ^
  //   1. DeclNameAndParams
  //   2. AliasAfterName
  Alias,

  // Handles `alias` after the name.
  //
  // alias <name> = <expr> ;
  //              ^
  //   1. Expr
  //   2. AliasFinish
  //
  // alias <name> <???> ;
  //              ^~~~~~~
  //   (state done)
  AliasAfterName,

  // Handles `alias` at the end.
  //
  // alias <name> = <expr> ;
  //                       ^
  //   (state done)
  AliasFinish,

  // Handles processing of an expression.
  //
  // if <...>
  // ^~
  //   1. Expr
  //   2. IfExprCondition
  //   3. IfExprFinish
  //
  // <prefix operator> <...>
  // ^~~~~~~~~~~~~~~~~
  //   1. Expr
  //   2. ExprLoopForPrefix
  //
  //  <...>
  // ^
  //   1. ExprInPostfix
  //   2. ExprLoop
  //
  // Not ported yet: `if`, which ExprInPostfix skips as UnportedExpr.
  Expr,

  // Handles the initial part of postfix expressions, such as an identifier or
  // literal value, then proceeds to the loop.
  //
  // identifier
  // ^~~~~~~~~~
  // literal
  // ^~~~~~~
  // self
  // ^~~~
  // Self
  // ^~~~
  //   1. ExprInPostfixLoop
  //
  //  {
  // ^
  //   1. BraceExpr
  //   2. ExprInPostfixLoop
  //
  //  (
  // ^
  //   1. ParenExpr
  //   2. ExprInPostfixLoop
  //
  //  array
  // ^
  //   1. ArrayExpr
  //   2. ExprInPostfixLoop
  //
  //  form
  // ^
  //   1. FormExpr
  //   2. ExprInPostfixLoop
  //
  //  <???>
  // ^
  //   (state done)
  //
  // Not ported yet: `array`, `form`, `typeof`, `if` and lambdas, which are skipped as
  // UnportedExpr.
  ExprInPostfix,

  // Handles looping through elements following the initial postfix expression,
  // such as designators or parenthesized parameters.
  //
  // expr . <...>
  //     ^
  //   1. PeriodAsExpr
  //   2. ExprInPostfixLoop
  //
  // expr -> <...>
  //     ^
  //   1. ArrowExpr
  //   2. ExprInPostfixLoop
  //
  // expr ( <...> )
  //     ^
  //   1. CallExpr
  //   2. ExprInPostfixLoop
  //
  // expr [ <...> ]
  //     ^
  //   1. IndexExprStart
  //   2. ExprInPostfixLoop
  //
  //  <...>
  // ^
  //   (state done)
  ExprInPostfixLoop,

  // Handles processing of an expression.
  //
  // expr <infix operator> <...>
  //      ^~~~~~~~~~~~~~~~
  //   1. Expr
  //   2. ExprLoopForBinary
  //
  // expr <postfix operator>
  //      ^~~~~~~~~~~~~~~~~~
  //   1. ExprLoop
  //
  // expr <short circuit operator> <...>
  //      ^~~~~~~~~~~~~~~~~~~~~~~~
  //   1. Expr
  //   2. ExprLoopForShortCircuitOperator
  //
  // expr <...>
  //     ^
  //   (state done)
  //
  // Not ported yet: `where`, which skips the rest of the expression as UnportedExpr.
  ExprLoop,

  // Completes an ExprLoop pass by adding an infix operator, then goes back
  // to ExprLoop.
  //
  // expr <infix operator> expr <...>
  //                           ^
  //   1. ExprLoop
  ExprLoopForInfixOperator,

  // Completes an ExprLoop pass by adding a prefix operator, then goes back
  // to ExprLoop.
  //
  // <prefix operator> expr <...>
  //                       ^
  //   1. ExprLoop
  ExprLoopForPrefixOperator,

  // Completes an ExprLoop pass by adding a short circuit operator, then goes back
  // to ExprLoop.
  //
  // expr <short circuit operator> expr <...>
  //                                   ^
  //   1. ExprLoop
  ExprLoopForShortCircuitOperatorAsAnd,
  ExprLoopForShortCircuitOperatorAsOr,

  // Handles `.name` or `->name` expressions.
  //
  // . name
  // ^~~~~~
  // -> name
  // ^~~~~~~
  //   (state done)
  //
  // . <???>  (<???> consumed if it is a keyword)
  // ^
  // -> <???>  (<???> consumed if it is a keyword)
  // ^~
  //   (state done)
  //
  // expr . ( <...> )
  //      ^
  //   1. OnlyParenExpr
  //   2. CompoundMemberAccess
  //
  // expr -> ( <...> )
  //      ^~
  //   1. OnlyParenExpr
  //   2. CompoundPointerMemberAccess
  //
  PeriodAsExpr,
  PeriodAsStruct,

  // Handles the `{` of a brace expression.
  //
  // {}
  // ^
  //   1. BraceExprFinishAsUnknown
  //
  // { <...> }
  // ^
  //   1. BraceExprParamAsUnknown
  //   2. BraceExprFinishAsUnknown
  BraceExpr,

  // Handles a brace expression parameter. Note this will always start as unknown,
  // but should be known after the first valid parameter. All later inconsistent
  // parameters are invalid.
  //
  // { .foo <...> }
  //  ^
  //   1. PeriodAsStruct
  //   2. BraceExprParamAfterDesignatorAs(Type|Value|Unknown)
  //
  // { <???>
  //  ^
  //   1. BraceExprParamFinishAs(Type|Value|Unknown)
  BraceExprParamAsType,
  BraceExprParamAsValue,
  BraceExprParamAsUnknown,

  // Handles a brace expression parameter after the initial designator. This
  // should be at a `:` or `=`, depending on whether it's a type or value literal.
  //
  // { .foo = bar <...> }
  //        ^
  //   1. Expr
  //   2. BraceExprParamFinishAsValue
  //
  // { .foo: bar <...> }
  //       ^
  //   1. Expr
  //   2. BraceExprParamFinishAsType
  //
  // { .foo <???>
  //       ^
  //   1. BraceExprParamFinishAs(Type|Value|Unknown)
  BraceExprParamAfterDesignatorAsType,
  BraceExprParamAfterDesignatorAsValue,
  BraceExprParamAfterDesignatorAsUnknown,

  // Handles the end of a brace expression parameter.
  //
  // { <...> }
  //        ^
  //   (state done)
  //
  // { .foo = bar, <...> }
  //             ^
  //   1. BraceExprParamAsValue
  //
  // { .foo: bar, <...> }
  //            ^
  //   1. BraceExprParamAsType
  //
  // { <???> , <...> }
  //         ^
  //   1. BraceExprParamAsUnknown
  BraceExprParamFinishAsType,
  BraceExprParamFinishAsValue,
  BraceExprParamFinishAsUnknown,

  // Handles the `}` of a brace expression.
  //
  // { <...> }
  //         ^
  //   (state done)
  BraceExprFinishAsType,
  BraceExprFinishAsValue,
  BraceExprFinishAsUnknown,

  // Handles compound member access `(` after `->` or `.`
  //
  // ( <...> )
  // ^
  //   1. Expr
  //   2. OnlyParenExprFinish
  OnlyParenExpr,

  // Handles the `)` after `->(` <...> or `.(` <...>
  //
  // ( <...> )
  //         ^
  OnlyParenExprFinish,

  // Handles the `(` of an expression that's presumed to be a parenthesized
  // single expression, but may later be reclassified as a tuple literal.
  //
  // ( )
  // ^
  //   1. TupleLiteralFinish
  //
  // ( <...> )
  // ^
  //   1. Expr
  //   2. ExprAfterOpenParenFinish
  //   3. ParenExprFinish             (SPECIAL: may be replaced)
  ParenExpr,

  // Handles the `)` of a tuple literal.
  //
  // ( <...> )
  //         ^
  //   (state done)
  TupleLiteralFinish,

  // Handles the end of an expression following an open parenthesis.
  //
  // ( <...> , )
  //         ^
  //   (state done)
  //   SPECIAL: parent becomes TupleLiteralFinish
  //
  // ( <...> , <...> )
  //         ^
  //   1. Expr
  //   2. TupleLiteralElementFinish
  //   SPECIAL: parent becomes TupleLiteralFinish
  //
  // ( <...> )
  //        ^
  //   (state done)
  ExprAfterOpenParenFinish,

  // Handles the end of an expression that is known to be an element of a tuple
  // literal expression.
  //
  // ( <...> , )
  //         ^
  //   (state done)
  //
  // ( <...> , <...> )
  //         ^
  //   1. Expr
  //   2. TupleLiteralElementFinish
  //
  // ( <...> )
  //        ^
  //   (state done)
  TupleLiteralElementFinish,

  // Handles the `)` of a parenthesized single expression.
  //
  // ( <...> )
  //         ^
  //   (state done)
  ParenExprFinish,

  // Handles a call expression `(...)`.
  //
  // F()
  //  ^
  //   1. CallExprFinish
  //
  // F( <...>
  //  ^
  //   1. Expr
  //   2. TupleLiteralElementFinish
  //   3. CallExprFinish
  CallExpr,

  // Handles finishing the call expression.
  //
  // F(a, b)
  //       ^
  //   (state done)
  CallExprFinish,

  // Handles an index expression:
  //
  // a[0]
  //  ^
  //   1. Expr
  //   2. IndexExprFinish
  IndexExpr,

  // Handles finishing the index expression.
  //
  // a[0]
  //    ^
  //   (state done)
  IndexExprFinish,

  // Handles a compound member access after we parse the name expression.
  //
  // expr . ( expr )
  //                ^
  CompoundMemberAccess,

  // Handles a compound pointer member access after we parse the name expression.
  //
  // expr -> ( expr )
  //                 ^
  CompoundPointerMemberAccess,

  // Handles `->name` expressions. Identical to PeriodAsExpr except for the
  // leading token.
  //
  // -> name
  // ^~~~~~~
  //   (state done)
  //
  // -> <???>  (<???> consumed if it is a keyword)
  // ^~
  //   (state done)
  ArrowExpr,

  // Handles `export <name>`, after the introducer and modifiers.
  //
  // export <name> ;
  //       ^
  //   1. DeclNameAndParams
  //   2. ExportNameFinish
  ExportName,

  // Handles `export <name>` after the name.
  //
  // export <name> ;
  //               ^
  //   (state done)
  ExportNameFinish,

  // Handles `import`, after the introducer and modifiers.
  //
  // import pkgname [library "libname"] ;
  //        ^~~~~~~~~~~~~~~~~~~~~~~~~~~~~
  //   (state done)
  Import,

  // Handles `library`, after the introducer and modifiers.
  //
  // library "libname" ;
  //         ^~~~~~~~~~~
  //   (state done)
  Library,

  // Handles `package`, after the introducer and modifiers.
  //
  // package pkgname [library "libname"] ;
  //         ^~~~~~~~~~~~~~~~~~~~~~~~~~~~~
  //   (state done)
  Package,

  // Handles `namespace`.
  //
  // namespace <name> ;
  //          ^
  //   1. DeclNameAndParams
  //   2. NamespaceFinish
  Namespace,

  // Handles `namespace` after the name.
  //
  // namespace <name> ;
  //                  ^
  //   (state done)
  NamespaceFinish,

  // Handles a list of parameters, `[...]` (AsImplicit) or `(...)` (AsExplicit).
  //
  // Not ported yet, patterns are needed first. Both are handled by Unported.handleUnportedPatternList,
  // which skips the group.
  PatternListAsImplicit,
  PatternListAsExplicit,

  // Plugin-only: a declaration whose introducer is recognized but whose handler isn't ported yet.
  // Skips to the likely end of the declaration without an error.
  //
  // fn F() { ... }
  //    ^~~~~~~~~~~
  //   (state done)
  UnportedDecl,
}
