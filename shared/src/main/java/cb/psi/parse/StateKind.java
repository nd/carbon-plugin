package cb.psi.parse;

/**
 * Parser states, a port of carbon-lang/toolchain/parse/state.def.
 * <p>
 * Names are kept identical to Carbon's so that a state can be looked up in both code bases by name.
 * Only the states that are already ported are listed here; see state.def for the grammar comments
 * describing each state.
 */
public enum StateKind {

  // Handles a single declaration in a regular (non-class, non-interface) scope: modifiers, then the
  // introducer which selects the next state.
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
  DeclAsRegular,

  // Handles the loop over declarations in a regular scope, ending at `}` or at the end of file.
  //
  // <decl> <decl> ... }
  // ^
  //   1. DeclAsRegular
  //   2. DeclScopeLoopAsRegular
  //
  // }
  // ^
  //   (state done)
  DeclScopeLoopAsRegular,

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
  // Not ported yet: handled by Unported.handleUnportedExpr, which skips the expression.
  Expr,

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
