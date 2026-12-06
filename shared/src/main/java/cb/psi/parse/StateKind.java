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

  // Plugin-only: a declaration whose introducer is recognized but whose handler isn't ported yet.
  // Skips to the likely end of the declaration without an error.
  //
  // fn F() { ... }
  //    ^~~~~~~~~~~
  //   (state done)
  UnportedDecl,
}
