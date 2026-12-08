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
  DeclOrDefinitionAsClass,
  DeclOrDefinitionAsImpl,
  DeclOrDefinitionAsInterface,
  DeclOrDefinitionAsNamedConstraint,

  // Handles parsing after the declaration scope of a type.
  //
  // class/impl/interface/constraint <...> { <...> }
  //                                               ^
  //   (state done)
  DeclDefinitionFinishAsClass,
  DeclDefinitionFinishAsImpl,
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

  // Handles the start of a `let`.
  //
  // let <...>
  //    ^
  //   1. Pattern
  //   2. LetAfterPattern
  //   3. LetFinish
  Let,

  // Handles `let` after the pattern, optionally followed by an initializer. The
  // initializer is required except in an associated constant declaration, but
  // that is enforced by check.
  //
  // let <...> = <...>
  //           ^
  // let <...> <???> = <...>
  //           ^~~~~~~
  //   1. Expr
  //
  // let <...> ;
  //          ^
  // let <...> <???> ;
  //           ^~~~~
  //   (state done)
  LetAfterPatternAsRegular,
  LetAfterPatternAsAssociatedConstant,

  // Handles `let` parsing at the end.
  //
  // let <...> ;
  //           ^
  // let <...> <???> ;
  //           ^~~~~~~
  //   (state done)
  LetFinishAsRegular,
  LetFinishAsAssociatedConstant,

  // Handles the start of an associated constant declaration (`let` in an
  // interface context).
  //
  // let name :! <...>
  //     ^~~~~~~
  //   1. AssociatedConstantFinish
  // let <???> ;
  //     ^~~~~~~
  // let name <???> ;
  //     ^~~~~~~~~~~~
  //   (state done)
  AssociatedConstant,

  // Handles the start of a `var` or `returned var` in a non-class context.
  //
  // var <...>           (variant is Regular)
  //    ^
  //   1. Pattern
  //   2. VarAfterPattern
  //   3. VarFinish
  //
  // returned var <...>  (variant is Returned)
  // ^~~~~~~~~~~~
  //   1. Pattern
  //   2. VarAfterPattern
  //   3. VarFinish
  //
  // returned <???> ;    (variant is Returned)
  // ^~~~~~~~~~~~~~~~
  //   (state done)
  VarAsRegular,
  VarAsReturned,

  // Handles `var` after the pattern, either followed by an initializer or the
  // semicolon.
  //
  // var <...> = <...>
  //           ^
  // var <...> <???> = <...>
  //           ^~~~~~~
  //   1. Expr
  //
  // var <...> <...>
  //          ^
  //   (state done)
  VarAfterPattern,

  // Handles `var` parsing at the end.
  //
  // var <...> ;
  //           ^
  // var <...> <???> ;
  //           ^~~~~~~
  //   (state done)
  VarFinish,

  // Handles `var` in a pattern context.
  //
  // var <...>
  // ^~~
  //   1. Pattern
  //   2. FinishVariablePattern
  VariablePattern,

  // Finishes `var` in a pattern context.
  //
  // var <...>
  //          ^
  //   (state done)
  FinishVariablePattern,

  // Handles processing of a pattern.
  //
  //  ( <...> )
  // ^
  //   1. PatternListAsTuple
  //
  //  var <...>
  // ^
  //
  //   1. VariablePattern
  //
  //  unused <...>
  // ^
  //   1. UnusedPattern
  //
  //  [identifier|self] [:|:?]
  // ^
  //  template <...>
  // ^
  //  ref <...>
  // ^
  //   1. BindingPattern
  //
  //  <...>
  // ^
  //   1. Expr
  //   2. ExprPattern
  Pattern,

  // Tracks that we are parsing an expression as an expression pattern.
  //
  //  <...>
  // ^
  //   (state done)
  ExprPattern,

  // Handles the initial part of a binding pattern, enqueuing type expression
  // processing.
  //
  // TODO: treat `ref` as a unary pattern operator in order to avoid ambiguity
  // with `ref` in expression patterns. See issue #6342.
  //
  // name: <...>        (not contextually a generic parameter)
  // ^~~~~
  // _: <...>           (not contextually a generic parameter)
  // ^~
  // ref name: <...>    (not contextually a generic parameter)
  // ^~~~~~~~~
  // ref _: <...>       (not contextually a generic parameter)
  // ^~~~~~
  // runtime [ref] name: <...>
  // ^~~~~~~~~~~~~~~~~~~
  // runtime [ref] _: <...>
  // ^~~~~~~~~~~~~~~~
  // [runtime] [ref] self: <...>
  // ^~~~~~~~~~~~~~~~~~~~~
  //   1. Expr
  //   2. BindingPatternFinishAsRegular
  //
  // name: <...>        (contextually a generic parameter)
  // ^~~~~
  // _: <...>           (contextually a generic parameter)
  // ^~
  // template/generic name: <...>
  // ^~~~~~~~~~~~~~~~~~~~~~
  // template/generic _: <...>
  // ^~~~~~~~~~~~~~~~~~~
  // template/generic self: <...>
  // ^~~~~~~~~~~~~~~~~~~~~~
  //   1. Expr
  //   2. BindingPatternFinishAsGeneric
  //
  // name:? <...>
  // ^~~~~~
  // self:? <...>
  // ^~~~~~
  // _:? <...>
  // ^~~
  //   1. Expr
  //   2. BindingPatternFinishAsForm
  //
  // [ref] self         (not followed by `:` or `:?`)
  // ^~~~~~~~~~
  //   1. (state done)
  //
  //  <???>
  // ^
  //   1. BindingPatternFinishAsRegular
  BindingPattern,

  // Finishes binding pattern processing.
  //
  // name: type
  //           ^
  //   (state done)
  BindingPatternFinishAsGeneric,
  BindingPatternFinishAsRegular,
  BindingPatternFinishAsForm,

  // Handles `unused` in a pattern context.
  //
  // unused <...>
  // ^~~~~~
  //   1. Pattern
  //   2. FinishUnusedPattern
  UnusedPattern,

  // Finishes `unused` in a pattern context.
  //
  // unused <...>
  //             ^
  //   (state done)
  FinishUnusedPattern,

  // Handles processing of a tuple pattern (parentheses), implicit parameter
  // list (square brackets) or struct pattern (braces).
  //
  // ( )        (variant is Tuple or Explicit)
  // ^
  // [ ]        (variant is Implicit)
  // ^
  // { }        (variant is Struct)
  // ^
  //   1. PatternListFinishAs(Tuple|Struct|Explicit|Implicit)
  //
  // ( <...> )  (variant is Explicit)
  // ^
  // [ <...> ]  (variant is Implicit)
  // ^
  //   1. PatternListElementAs(Explicit|Implicit)
  //   2. PatternListFinishAs(Explicit|Implicit)
  //
  // ( <...> )  (variant is Tuple)
  // ^
  //   1. PatternListElementAsTuple
  //   2. PatternListFinishAsParen             (SPECIAL: may be replaced)
  //
  // { <...> }  (variant is Struct)
  // ^
  //   1. PatternListElementAsStruct
  //   2. PatternListFinishAsStruct
  PatternListAsTuple,
  PatternListAsStruct,
  PatternListAsExplicit,
  PatternListAsImplicit,

  // Starts parsing a pattern in a comma-separated list. The variants mark
  // whether it is part of an implicit parameter list, struct pattern or a tuple
  // pattern.
  //
  //  <...>
  // ^
  //   1. Pattern
  //   2. PatternListElementCheckForDefaultValue
  //   2. PatternListElementFinishAs(Tuple|Struct|Explicit|Implicit)
  //
  //  .foo = <...> (variant is Struct)
  // ^
  //   1. PeriodAsStruct
  //   2. StructPatternFieldAfterDesignator
  //   3. PatternListElementCheckForDefaultValue
  //   4. PatternListElementFinishAsStruct
  //
  //  _ <...> (variant is Struct)
  // ^
  //  1. StructPatternUnderscore
  //  2. PatternListElementFinishAsStruct
  PatternListElementAsTuple,
  PatternListElementAsStruct,
  PatternListElementAsExplicit,
  PatternListElementAsImplicit,

  // Some pattern list elements support optional default value expressions,
  // this state checks for the `=` and if present parses it before moving on
  // to finish the list element.
  //
  // <...> = <...>
  //       ^
  //   1. Expr
  //   2. PatternListElementFinishDefaultValue
  //
  //  <...>
  //        ^
  //   (state done)
  PatternListElementCheckForDefaultValue,

  // After parsing the default value Expr this state attaches that Expr
  // as a default value to the pattern.
  //
  // <...> = <...>
  //               ^
  //   (state done)
  PatternListElementFinishDefaultValue,

  // Finishes parsing a pattern in a comma-separated list, including the
  // optional trailing `,`. If there are more patterns, enqueues another
  // pattern parsing state.
  //
  // <...> , )  (variant is Tuple)
  //       ^
  //   (state done)
  //   SPECIAL: parent becomes PatternListFinishAsTuple
  //
  // <...> , }  (variant is Struct)
  //       ^
  //   (state done)
  //
  // <...> , ]  (variant is Implicit)
  //       ^
  //   (state done)
  //
  // <...> , <...>
  //       ^
  //   1. PatternListElementAs(Tuple|Struct|Explicit|Implicit)
  //   SPECIAL (variant is Tuple): parent becomes PatternListFinishAsTuple
  //
  // <...>
  //      ^
  //   (state done)
  PatternListElementFinishAsTuple,
  PatternListElementFinishAsStruct,
  PatternListElementFinishAsExplicit,
  PatternListElementFinishAsImplicit,

  // Handles processing of a parameter list `]`, `)` or `}`.
  //
  // ( <...> )  (variant is Paren, Tuple or Explicit)
  //         ^
  // [ <...> ]  (variant is Implicit)
  //         ^
  // { <...> }  (variant is Struct)
  //         ^
  //   (state done)
  PatternListFinishAsParen,
  PatternListFinishAsTuple,
  PatternListFinishAsStruct,
  PatternListFinishAsExplicit,
  PatternListFinishAsImplicit,


  //
  // <...> ,
  //      ^
  //   (state done)
  //
  // <...> }
  //      ^
  //   (state done)
  StructPatternDesignatedFieldFinish,

  // Handles a struct pattern parameter after the initial designator.
  // .foo = <...>
  //      ^
  //   1. Pattern
  //   2. StructPatternDesignatedFieldFinish
  //
  // .foo <???> = <...>
  //      ^~~~~~~
  //   1. Pattern
  //   2. StructPatternDesignatedFieldFinish
  //
  // .foo <???> , <...>
  //      ^~~~~~
  //   1. StructPatternDesignatedFieldFinish
  //
  // .foo <???> } <...>
  //      ^~~~~~
  //   1. StructPatternDesignatedFieldFinish
  StructPatternFieldAfterDesignator,

  // Handles the processing of an '_' element in a struct pattern
  //  _ }
  //  ^
  //   (state done)
  //
  //  _ : <???>
  // ^
  // 1. BindingPattern
  //
  //  _ :? <???>
  // ^
  // 1. BindingPattern
  StructPatternUnderscore,


  // ---- If expressions (handle_if_expr.cpp) ----

  // Completes the condition of an `if` expression and handles the `then` token.
  //
  // if expr then <...>
  //         ^~~~
  //   1. Expr
  //   2. IfExprFinishThen
  //
  // if expr <???>
  //        ^
  //  (state done)
  IfExprFinishCondition,

  // Completes the first alternative in an `if` expression and handles the `else`
  // token.
  //
  // if expr then expr else <...>
  //                   ^~~~
  //   1. Expr
  //   2. IfExprFinishElse
  //
  // if expr then expr <???>
  //                  ^
  //  (state done)
  IfExprFinishThen,

  // Completes the second alternative in an `if` expression.
  //
  // if expr then expr else expr
  //                            ^
  //  (state done)
  IfExprFinishElse,

  // Completes an IfExpr.
  //
  // if expr then expr else expr
  //                            ^
  // if <???>
  //         ^
  //   (state done)
  IfExprFinish,


  // ---- Where expressions (handle_requirement.cpp) ----

  // Handles the beginning of a requirement expression after a `where` operator in
  // an expression.
  // TODO: Also a `require` declaration?
  //
  // expr where .designator = <...>
  //            ^~~~~~~~~~~~~
  //   1. Expr
  //   2. RequirementOperatorFinish
  // expr where <...>
  //           ^
  //   1. Expr
  //   2. RequirementOperator
  RequirementBegin,

  // Handles a requirement operator in a `where` expression.
  //
  // expr where expr impls <...>
  //                 ^~~~
  // expr where expr = <...>
  //                 ^
  // expr where expr == <...>
  //                 ^~
  //   1. Expr
  //   2. RequirementOperatorFinish
  RequirementOperator,

  // Finishes a requirement operator in a `where` expression.
  //
  // expr where expr impls expr
  //                           ^
  // expr where expr = expr
  //                       ^
  // expr where expr == expr
  //                        ^
  //   (state done)
  // expr where expr impls expr and
  //                            ^~~
  // expr where expr = expr and
  //                        ^~~
  // expr where expr == expr and
  //                         ^~~
  //   1. RequirementBegin
  RequirementOperatorFinish,

  // Finishes an `where` expression.
  //
  // expr where requirement
  //                       ^
  //   (state done)
  WhereFinish,


  // ---- Where assignments (handle_where.cpp) ----

  // Handles a `where` assignment decl after the introducer.
  //
  // where <identifier> = <...>
  //       ^~~~~~~~~~~~~~
  //   1. Expr
  //   2. WhereAssignmentDecl
  //
  // where <???> ;
  //       ^~~~~~~
  //   (state done)
  WhereAssignment,

  // Handles the end of a `where` assignment decl.
  //
  // where <...> ;
  //             ^
  // where <???> ;
  //       ^~~~~~~
  //   (state done)
  WhereAssignmentDecl,


  // ---- Statements (handle_statement.cpp, handle_code_block.cpp, handle_paren_condition.cpp) ----
  //
  // IDE-specific: StatementForHeaderFinish is pushed before StatementForHeaderIn, not by it, so that
  // it can hold the marker of the ForHeader node while StatementForHeaderIn holds the ForIn one.

  // Handles processing at the `{` on a typical code block.
  //
  // if (cond) {
  //           ^
  //   1. StatementScopeLoop
  //   2. CodeBlockFinish
  //
  // if (cond) <???>
  //          ^
  //   1. Statement
  //   2. CodeBlockFinish
  CodeBlock,

  // Handles processing at the `}` on a typical code block, after a statement
  // scope is done.
  //
  // if (cond) { <...> }
  //                   ^
  //   (state done)
  CodeBlockFinish,

  // Handles the `;` for an expression statement, which is different from most
  // keyword statements.
  //
  // expr ;
  //      ^
  // expr <???> ;
  //      ^~~~~~~
  //   (state done)
  ExprStatementFinish,

  // Handles the processing of a `(condition)` up through the expression.
  //
  // if/while/match {    (invalid)
  //               ^
  //   1. ParenConditionAs(If|While|Match)Finish
  //
  // if/while/match ( <...> )
  //                ^
  // if/while/match <???>
  //               ^
  //   1. Expr
  //   2. ParenConditionAs(If|While|Match)Finish
  ParenConditionAsIf,
  ParenConditionAsWhile,
  ParenConditionAsMatch,

  // Finishes the processing of a `(condition)` after the expression.
  //
  // if/while/match ( expr )
  //                       ^
  // if/while/match {
  //               ^
  // if/while/match <???> {
  //                     ^
  //   (state done)
  ParenConditionFinishAsIf,
  ParenConditionFinishAsWhile,
  ParenConditionFinishAsMatch,

  // Handles a single statement. While typically within a statement block, this
  // can also be used for error recovery where we expect a statement block and
  // are missing braces.
  //
  // break <...>
  // ^~~~~
  //   1. StatementBreakFinish
  //
  // continue <...>
  // ^~~~~~~~
  //   1. StatementContinueFinish
  //
  // for <...>
  // ^~~
  //   1. StatementForHeader
  //   2. StatementForFinish
  //
  //  if <...>
  // ^
  //   1. StatementIf
  //
  //  return <...>
  // ^
  //   1. StatementReturn
  //
  //  returned <...>
  // ^
  //   1. VarAsReturned
  //
  //  while <...>
  // ^
  //   1. StatementWhile
  //
  //  <...>
  // ^
  //   1. Expr
  //   2. ExprStatementFinish
  //
  //  match <...>
  // ^
  //   1. MatchIntroducer
  //
  // ... <...>
  // ^~~
  //   1. Statement
  //   2. StatementPackExpansionFinish
  //
  //  <decl introducer or modifier>
  // ^
  //   1. Decl
  Statement,

  // Handles `break` processing at the `;`.
  //
  // break ;
  //       ^
  //   (state done)
  StatementBreakFinish,

  // Handles `continue` processing at the `;`.
  //
  // continue ;
  //          ^
  //   (state done)
  StatementContinueFinish,

  // Handles `for` processing of `(`, proceeding to a pattern before continuing.
  //
  // for ( <...> )
  //     ^
  // for <???>
  //    ^
  //   1. Pattern
  //   2. StatementForHeaderIn
  StatementForHeader,

  // Handles `for` processing of `in`, proceeding to an expression before
  // continuing.
  //
  // for ( <...> in <...> )
  //             ^~
  // for ( <...> : <...> )
  //             ^
  // for ( <...> <???> )
  //            ^
  //   1. Expr
  //   2. StatementForHeaderFinish
  StatementForHeaderIn,

  // Handles `for` processing of `)`, proceeding to the statement block.
  //
  // for ( <...> ) <...>
  //             ^
  //   1. CodeBlock
  StatementForHeaderFinish,

  // Handles `for` processing after the final `}`.
  //
  // for ( <...> ) { <...> }
  //                        ^
  //   (state done)
  StatementForFinish,

  // Handles `if` processing at the start.
  //
  // if <...>
  // ^~
  //   1. ParenConditionAsIf
  //   2. StatementIfConditionFinish
  StatementIf,

  // Handles `if` processing between the condition and start of the first code
  // block.
  //
  // if ( <...> ) <...>
  //             ^
  //   1. CodeBlock
  //   2. StatementIfThenBlockFinish
  StatementIfConditionFinish,

  // Handles `if` processing after the end of the first code block, with the
  // optional `else`.
  //
  // if ( <...> ) { <...> } else if <...>
  //                        ^~~~
  //   1. StatementIf
  //   2. StatementIfElseBlockFinish
  //
  // if ( <...> ) { <...> } else <...>
  //                        ^~~~
  //   1. CodeBlock
  //   2. StatementIfElseBlockFinish
  //
  // if ( <...> ) { <...> } <...>
  //   (state done)
  StatementIfThenBlockFinish,

  // Handles `if` processing after a provided `else` code block.
  //
  // if ( <...> ) { <...> } else { <...> }
  //                                      ^
  //   (state done)
  StatementIfElseBlockFinish,

  // Handles `return` processing.
  //
  // return ;
  // ^~~~~~
  //   1. StatementReturnFinish
  //
  // return var <...>
  // ^~~~~~~~~~
  //   1. StatementReturnFinish
  //
  // return <...>
  // ^~~~~~
  //   1. Expr
  //   2. StatementReturnFinish
  StatementReturn,

  // Handles `return` processing at the `;`.
  //
  // return <...> ;
  //              ^
  //   (state done)
  StatementReturnFinish,

  // Handles a pack expansion statement after its body.
  //
  // ... <statement>
  //                ^
  //   (state done)
  StatementPackExpansionFinish,

  // Handles `while` processing.
  //
  // while <...>
  // ^~~~~
  //   1. ParenConditionAsWhile
  //   2. StatementWhileConditionFinish
  StatementWhile,

  // Handles `while` processing between the condition and start of the code block.
  //
  // while ( <...> ) <...>
  //                ^
  //   1. CodeBlock
  //   2. StatementWhileBlockFinish
  StatementWhileConditionFinish,

  // Handles `while` processing after the end of the code block.
  //
  // while ( <...> ) { <...> }
  //                          ^
  //   (state done)
  StatementWhileBlockFinish,


  // Handles `match` introducer.
  //
  // match <...>
  // ^~~~~
  //   1. ParenConditionAsMatch
  //   2. MatchConditionFinish
  MatchIntroducer,


  // Handles `match` cases block start after the condition.
  //
  // match (<...>) { <...> }
  //               ^
  //   1. MatchCaseLoop
  //   2. MatchStatementFinish
  //
  // match (<...>) <???>
  //               ^
  //   (state done)
  MatchConditionFinish,

  // Handles `match` cases.
  //
  // match (<...>) { case <...>}
  //                ^
  //   1. MatchCaseIntroducer
  //   2. MatchCaseLoop
  // match (<...>) { default <...>}
  //                ^
  //   1. MatchDefaultIntroducer
  //   2. MatchCaseLoopAfterDefault
  MatchCaseLoop,

  // Handles `match` cases after the `default` case.
  //
  // match (<...>) { default => {<...>} case <...> }
  //                                    ^~~~
  //   1. MatchCaseLoopAfterDefault
  //
  // match (<...>) { default => {<...>} default <...> }
  //                                    ^~~~~~~
  //   1. MatchCaseLoopAfterDefault
  //
  // match (<...>) { default => {<...>} }
  //                                    ^
  //   (state done)
  MatchCaseLoopAfterDefault,

  // Handles `match` `case` introducer.
  //
  // match (<...>) { case <...>}
  //                 ^~~~
  //   1. Pattern
  //   2. MatchCaseAfterPattern
  MatchCaseIntroducer,

  // Handles `match` case after pattern.
  //
  // match (<...>) { case <...> => <...> }
  //                           ^
  //   1. MatchCaseStart
  // match (<...>) { case <...> if (<...>) }
  //                            ^~~~
  //   1. Expr
  //   2. MatchCaseGuardFinish
  //   3. MatchCaseStart
  MatchCaseAfterPattern,

  // Handles `match` case guard closing parenthesis.
  //
  // match (<...>) { case <...> if (<...>) => <...> }
  //                                     ^
  //   (state done)
  MatchCaseGuardFinish,

  // Handles `match` case `=>` and `{` opening statements block.
  //
  // match (<...>) { case <...> => {<...>} }
  //                            ^~~~
  //   1. StatementScopeLoop
  //   2. MatchHandlerFinish
  //
  // match (<...>) { case <...> <???> }
  //                            ^
  //   (state done)
  //
  // match (<...>) { case <...> => <???> }
  //                               ^
  //   (state done)
  MatchCaseStart,

  // Handles `match` default introducer, `=>` and `{` opening statements block.
  //
  // match (<...>) { default => {<...>} }
  //                 ^~~~~~~~~~~~
  //   1. StatementScopeLoop
  //   2. MatchHandlerFinish
  //
  // match (<...>) { default <???> }
  //                         ^
  //   (state done)
  //
  // match (<...>) { default => <???> }
  //                            ^
  //   (state done)
  MatchDefaultIntroducer,

  // Handles `match` handler block closing `}`.
  //
  // match (<...>) { case <...> => {<...>} }
  //                                     ^
  //   (state done)
  //
  // match (<...>) { default => {<...>} }
  //                                  ^
  //   (state done)
  MatchHandlerFinish,

  // Finishes `match` statement.
  //
  // match (<...>) {<...>}
  //                     ^
  //   (state done)
  MatchStatementFinish,

  // ---- Impl (handle_impl.cpp) ----

  // Handles processing of an `impl...as` declaration after the introducer.
  //
  // impl forall [ <...>
  //      ^~~~~~
  //   1. PatternListAsImplicit
  //   2. ImplAfterForall
  //   3. DeclOrDefinitionAsImpl
  // impl as <...>
  //      ^~
  //   1. Expr
  //   2. DeclOrDefinitionAsImpl
  // impl TypeExpression as <...>
  //     ^
  //   1. Expr
  //   2. ImplBeforeAs
  //   3. DeclOrDefinitionAsImpl
  ImplAfterIntroducer,

  // Handles processing of an `impl forall` declaration after the implicit
  // parameter list.
  //
  // impl forall [ <...> ] as <...>
  //                       ^~
  //   1. Expr
  // impl forall [ <...> ] TypeExpression as <...>
  //                      ^
  //   1. Expr
  //   2. ImplBeforeAs
  ImplAfterForall,

  // Handles processing of the `as` in an `impl` declaration after the type
  // expression.
  //
  // impl TypeExpression as <...>
  //                     ^~
  //   1. Expr
  ImplBeforeAs,


  // ---- Other declarations (handle_adapt.cpp, handle_base.cpp, handle_choice.cpp, handle_friend.cpp,
  // handle_inline_decl.cpp, handle_match_first.cpp, handle_observe.cpp, handle_require.cpp) ----
  //
  // IDE-specific: ObserveDecl is pushed by ObserveAfterIntroducer, below the ObserveOperator loop,
  // not by ObserveFinishOperator; see HandleObserve.

  // Handles processing of an `adapt T` declaration after the introducer.
  //
  // adapt T ;
  //      ^
  //   1. Expr
  //   2. AdaptDecl
  AdaptAfterIntroducer,

  // Handles processing of a completed `adapt T` declaration.
  //
  // adapt T ;
  //         ^
  // adapt T <???> ;
  //         ^~~~~~~
  //   (state done)
  AdaptDecl,

  // Handles processing of a `base: B` after the introducer.
  //
  // base: B ;
  //     ^
  //   1. Expr
  //   2. BaseDecl
  // base <???> ;
  //      ^~~~~
  //   (state done)
  BaseAfterIntroducer,

  // Handles processing of a completed `base: B` declaration.
  //
  // base: B ;
  //         ^
  // base: B <???> ;
  //         ^~~~~~~
  //   (state done)
  BaseDecl,

  // Handles a choice's introducer.
  //
  // choice <...>
  // ^~~~~~
  //   1. DeclNameAndParams
  //   2. ChoiceDefinitionStart
  //   3. ChoiceDefinitionFinish
  ChoiceIntroducer,

  // Handles processing of a choice after its optional parameters.
  //
  // choice name <...> {}
  //                   ^
  //   (state done)
  //
  // choice name <...> { <...> }
  //                   ^
  //   1. ChoiceAlternative
  //
  // choice name <...> <???>
  //                   ^
  //   (state done)
  ChoiceDefinitionStart,

  // Starts alternative parsing.
  //
  //  name( <...> )
  //  ^~~~
  //   1. ParamListAsRegular
  //   2. ChoiceAlternativeFinish
  //  name <...>
  //  ^~~~
  //   1. ChoiceAlternativeFinish
  ChoiceAlternative,

  // Finishes parsing a choice's alternative, including the optional trailing `,`.
  // If there are more alternatives, enqueues another alternative parsing state.
  //
  // <...> , }
  //       ^
  //   (state done)
  //
  // <...> , <...>
  //       ^
  //   1. ChoiceAlternative
  //
  // <...>
  //      ^
  //   (state done)
  ChoiceAlternativeFinish,

  // Finishes a choice definition.
  //
  // choice <...> }
  //              ^
  //   (state done)
  ChoiceDefinitionFinish,

  // Handles a `friend` declaration.
  //
  // friend <identifier> ;
  //        ^~~~~~~~~~~~~~
  // friend <???> ;
  //        ^~~~~~~
  //   (state done)
  FriendDecl,

  // Handles processing of an inline declaration.
  //
  // inline Cpp "..." ;
  //        ^~~~~~~~~~~
  //   (state done)
  InlineDeclAfterIntroducer,

  // Handles `match_first` and opens the block.
  //
  // match_first { <...>
  // ^~~~~~~~~~~~~
  //   1. DeclScopeLoopAsRegular
  //   2. MatchFirstFinish
  MatchFirst,

  // Handles closing the `match_first` block.
  //
  // match_first { <...> }
  //                     ^
  //   (state done)
  MatchFirstFinish,

  // Handles processing of an `observe` declaration after the introducer.
  //
  // observe TypeExpression <...>
  //        ^
  //   1. Expr
  //   2. ObserveOperator
  ObserveAfterIntroducer,

  // Handles processing of an operator in an `observe` declaration.
  //
  // observe TypeExpression == TypeExpression <...>
  //                        ^~
  //   1. Expr
  //   2. ObserveFinishOperator
  // observe TypeExpression impls <...>
  //                        ^~~~~
  //   1. Expr
  //   2. ObserveFinishOperator
  ObserveOperator,

  // Finishes an operator in an `observe` declaration.
  //
  // observe TypeExpression == TypeExpression <...>
  //                                         ^
  //   1. ObserveOperator
  // observe TypeExpression == TypeExpression ;
  //                                         ^
  //   1. ObserveDecl
  ObserveFinishOperator,

  // Handles processing of a completed `observe` declaration.
  //
  // observe <...> ;
  //               ^
  //   (state done)
  ObserveDecl,

  // Handles processing of a `require...impls` declaration after the introducer.
  //
  // require impls <...>
  //         ^~~~~
  //   1. Expr
  //   2. RequireDecl
  // require TypeExpression impls <...>
  //        ^
  //   1. Expr
  //   2. RequireBeforeImpls
  //   3. RequireDecl
  RequireAfterIntroducer,

  // Handles processing of the `impls` in a `require` declaration after the type
  // expression.
  //
  // require TypeExpression impls <...>
  //                        ^~~~~
  //   1. Expr
  RequireBeforeImpls,

  // Handles processing of a completed `require` declaration.
  //
  // require TypeExpression impls FacetTypeExpression ;
  //                                                  ^
  //   (state done)
  RequireDecl,


  // ---- Array, typeof, form literal and lambda expressions (handle_array_expr.cpp,
  // handle_typeof_expr.cpp, handle_form_literal.cpp, handle_lambda.cpp) ----

  // Handles the array keyword and opening paren in an array expression.
  //
  // array(T, N)
  // ^~~~~~
  //   1. Expr
  //   2. ArrayExprComma
  ArrayExpr,

  // Handles ',' in an array expression.
  //
  // array(T, N)
  //        ^
  //   1. Expr
  //   2. ArrayExprFinish
  ArrayExprComma,

  // Handles finishing the array expression.
  //
  // array(T, N)
  //           ^
  //   (state done)
  ArrayExprFinish,

  // Handles the `typeof` keyword and opening paren in a `typeof` expression.
  //
  // typeof(x)
  // ^~~~~~~
  //   1. Expr
  //   2. TypeOfExprFinish
  TypeOfExpr,

  // Handles finishing the `typeof` expression.
  //
  // typeof(x)
  //         ^
  //   (state done)
  TypeOfExprFinish,

  // Handles the start of a form literal.
  //
  // form ( <...>
  // ^~~~~~
  //   1. PrimitiveForm
  //   2. FormLiteralFinish
  //
  // form <???>
  // ^~~~
  //   1. FormLiteralFinish
  FormLiteral,

  // Handles the category modifier and type of a form literal.
  //
  // form ( val <...>
  //        ^~~
  // form ( var <...>
  //        ^~~
  // form ( ref <...>
  //        ^~~
  // form ( <???>
  //       ^
  //   1. Expr
  //   2. PrimitiveFormFinish
  PrimitiveForm,

  // Handles the end of a form literal.
  //
  // form ( <...> )
  //              ^
  // form ( <???> )
  //        ^~~~~~~
  // form <???>
  //     ^
  //   (state done)
  FormLiteralFinish,

  // Handles a lambda's introducer.
  //
  // fn <...>
  //   ^
  //   1. LambdaIntroducer
  //   2. LambdaAfterIntroducer
  LambdaIntroducer,

  // Handles processing of a lambda after the introducer.
  //
  // fn [ <...> ] <...>
  //    ^
  //   1. PatternListAsImplicit
  //   2. LambdaAfterImplicitParams
  //
  // fn ( <...> ) <...>
  //    ^
  //   1. PatternListAsExplicit
  //   2. LambdaAfterParams
  //
  // fn <...>
  //   ^
  //   1. LambdaAfterParams
  LambdaAfterIntroducer,

  // Handles processing of a lambda after implicit parameters.
  //
  // fn [ <...> ] ( <...> ) <...>
  //              ^
  //   1. PatternListAsExplicit
  //   2. LambdaAfterParams
  //
  // fn [ <...> ] <...>
  //             ^
  //   1. LambdaAfterParams
  LambdaAfterImplicitParams,

  // Handles processing of a lambda after optional parameters.
  //
  // fn <...> -> <...>
  //          ^
  //   1. ReturnTypeOrFormExpr  (Reused)
  //   2. FunctionReturnTypeFinish
  //   3. LambdaBody
  //
  // fn <...> ->? <...>
  //          ^
  //   1. FunctionReturnFormFinish
  //   2. LambdaBody
  //
  // fn <...> => <...>
  //          ^
  //   1. Expr
  //   2. LambdaTerseBodyFinish
  //
  // fn <...> { <...> }
  //          ^
  //   1. StatementScopeLoop
  //   2. LambdaBodyFinish
  LambdaAfterParams,

  // Handles processing of a lambda body.
  //
  // fn <...> -> <...> { <...> }
  //                   ^
  //   1. StatementScopeLoop
  //   2. LambdaBodyFinish
  //
  // fn <...> -> <...> => <...>
  //                   ^
  //   1. Expr
  //   2. LambdaTerseBodyFinish
  LambdaBody,

  // Finishes a lambda expression.
  //
  // fn <...> }
  //           ^
  //   (state done)
  LambdaBodyFinish,

  // Finishes a lambda expression with a terse body.
  //
  // fn <...> => expr
  //                 ^
  //   (state done)
  LambdaTerseBodyFinish,


  // ---- Functions (handle_function.cpp) ----

  // Handles a function's introducer.
  //
  // fn <...>
  //   ^
  //   1. DeclNameAndParams
  //   2. FunctionAfterParams
  FunctionIntroducer,

  // Handles processing of a function's syntax after `)`, primarily the
  // possibility a `->` return type is there. Always enqueues signature finish
  // handling.
  //
  // fn F(<...>) -> <...>
  //             ^~
  //   1. Expr
  //
  // fn F(...) -> ...
  //           ^~
  //   1. ReturnTypeOrFormExpr
  //   2. FunctionReturnTypeFinish
  //   3. FunctionSignatureFinish
  //
  // fn F(<...>) ->? <...>
  //             ^~~
  //   1. Expr
  //   2. FunctionReturnFormFinish
  //   3. FunctionSignatureFinish
  //
  // fn F(<...>) <...>
  //            ^
  //   1. FunctionSignatureFinish
  FunctionAfterParams,

  // Handles the expression following a `->` in a function or lambda, which may
  // begin with `val`, `ref`, or `var` to specify a primitive return form.
  //
  // -> val expr ...
  //    ^~~
  // -> ref expr ...
  //    ^~~
  // -> var expr ...
  //    ^~~
  //   1. Expr
  //   2. PrimitiveFormFinish
  //
  // -> expr ...
  //    ^
  //   1. Expr
  ReturnTypeOrFormExpr,

  // Finishes handling of PrimitiveForm.
  //
  // form ( <...> )
  //             ^
  // form <???>
  //           ^
  PrimitiveFormFinish,

  // Finishes a function return type.
  //
  // fn F(<...>) -> expr <...>
  //                    ^
  //   (state done)
  FunctionReturnTypeFinish,

  // Finishes a function return form.
  //
  // fn F(<...>) ->? expr <...>
  //                    ^
  //   (state done)
  FunctionReturnFormFinish,

  // Finishes a function signature. If it's a declaration, the function is done;
  // otherwise, this also starts definition processing.
  //
  // fn <...> ;
  //          ^
  //   (state done)
  //
  // fn <...> {
  //          ^
  //   1. StatementScopeLoop
  //   2. FunctionDefinitionFinish
  //
  // fn <...> <???> ;
  //          ^~~~~~~
  //   (state done)
  FunctionSignatureFinish,

  // Finishes a function definition.
  //
  // fn <...> }
  //           ^
  // fn <...> ;
  //           ^
  //   (state done)
  FunctionDefinitionFinish,

  // Finishes a function with a terse body.
  //
  // fn <...> => expr ;
  //                  ^
  //   (state done)
  FunctionTerseBodyFinish,

  // Handles processing of statements within a scope.
  //
  // { <...> }
  //        ^
  //   (state done)
  //
  // { <...> <...> }
  //        ^
  //   1. Statement
  //   2. StatementScopeLoop
  StatementScopeLoop,
}
