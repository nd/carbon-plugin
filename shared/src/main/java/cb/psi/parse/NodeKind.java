package cb.psi.parse;

import cb.CbLanguage;
import cb.psi.CbToken;
import com.intellij.psi.tree.IElementType;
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

  // ---- Plugin-only ----

  /**
   * A declaration whose introducer is recognized but whose handler isn't ported yet. Its tokens are
   * skipped without an error. Removed once all declarations are ported.
   */
  public static final NodeKind UnportedDecl = new NodeKind("UnportedDecl");

  /**
   * A parameter list, `[...]` or `(...)`, which is skipped as a group because patterns aren't ported
   * yet. Stands for Carbon's ImplicitParamList or ExplicitParamList. Removed once patterns are ported.
   */
  public static final NodeKind UnportedParamList = new NodeKind("UnportedParamList");

  /**
   * An expression which is skipped because expressions aren't ported yet. Stands for any Carbon
   * expression subtree. Removed once expressions are ported.
   */
  public static final NodeKind UnportedExpr = new NodeKind("UnportedExpr");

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
  public static final NodeKind InlineImportBody = new NodeKind("InlineImportBody");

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
