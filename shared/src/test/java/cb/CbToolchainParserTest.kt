package cb

import cb.psi.CbParserDefinition
import cb.psi.parse.NodeKind
import com.intellij.lang.ASTNode
import com.intellij.openapi.util.io.FileUtil
import com.intellij.psi.PsiErrorElement
import com.intellij.testFramework.ParsingTestCase
import java.io.File

/**
 * Compares the plugin's parse trees with the expected trees in Carbon's own parser tests,
 * carbon-lang/toolchain/parse/testdata.
 *
 * Each Carbon test file has the source followed by the expected tree as `// CHECK:STDOUT:` lines.
 * The tree is printed in postorder, with indentation giving the depth:
 * ```
 * // CHECK:STDOUT:   ╭─FileStart ''
 * // CHECK:STDOUT:   │ ╭─ImportIntroducer 'import'
 * // CHECK:STDOUT:   │ ├─IdentifierPackageName 'Geometry'
 * // CHECK:STDOUT:   ├─ImportDecl ';'
 * ```
 * A file may contain several sources, each starting with `// --- name.carbon`.
 *
 * Both trees are reduced to node kinds only (no tokens, no `has_error`) and normalized, see
 * [normalizeExpected] and [normalizeActual]. Then every source must produce exactly the same tree,
 * except for the sources in [KNOWN_DIFFERENCES], where the plugin deliberately differs from Carbon.
 * Those must still produce the same top-level nodes, unless the difference is in the top-level nodes
 * themselves. And they must still differ: an entry which no longer differs fails the test, so the
 * list can't go stale.
 *
 * A node for unported syntax (`UnportedDecl`, `UnportedPattern`, `UnportedExpr`) matches any node at
 * its position. `UnportedStatements` matches any number of nodes: the statements of a function body.
 *
 * Each test compares one directory. All sources of the directory are rendered into one text per
 * side, so a failure shows as a single diff.
 */
class CbToolchainParserTest : ParsingTestCase("", "carbon", CbParserDefinition()) {

  // Required by ParsingTestCase; the Carbon test files are read from CARBON_LANG_DIR instead.
  override fun getTestDataPath(): String = File("src/test/data").absolutePath

  fun testPackages() = checkDirectory("packages")
  fun testPackagesImport() = checkDirectory("packages/import")
  fun testPackagesLibrary() = checkDirectory("packages/library")
  fun testPackagesPackage() = checkDirectory("packages/package")
  fun testNamespace() = checkDirectory("namespace")
  fun testAlias() = checkDirectory("alias")
  fun testClass() = checkDirectory("class")
  fun testInterface() = checkDirectory("generics/interface")
  fun testNamedConstraint() = checkDirectory("generics/named_constraint")
  fun testLet() = checkDirectory("let")
  fun testVar() = checkDirectory("var")
  fun testStruct() = checkDirectory("struct")
  fun testTuple() = checkDirectory("tuple")
  fun testTupleAccess() = checkDirectory("tuple/access")
  fun testBasics() = checkDirectory("basics")
  fun testPointer() = checkDirectory("pointer")
  fun testAuto() = checkDirectory("auto")
  fun testGenericsDeducedParams() = checkDirectory("generics/deduced_params")
  fun testGenericsGenericParams() = checkDirectory("generics/generic_params")
  fun testGenericsParams() = checkDirectory("generics/params")
  fun testOperators() = checkDirectory("operators")
  fun testMemberAccess() = checkDirectory("member_access")
  fun testIndex() = checkDirectory("index")
  fun testPackageExpr() = checkDirectory("package_expr")
  fun testArray() = checkDirectory("array")
  fun testTypeof() = checkDirectory("typeof")
  fun testWhereExpr() = checkDirectory("where_expr")
  fun testIfExpr() = checkDirectory("if_expr")
  fun testVariadics() = checkDirectory("variadics")
  fun testChoice() = checkDirectory("choice")
  fun testFunction() = checkDirectory("function")
  fun testFor() = checkDirectory("for")
  fun testMatch() = checkDirectory("match")
  fun testReturn() = checkDirectory("return")
  fun testWhile() = checkDirectory("while")
  fun testLambda() = checkDirectory("lambda")
  fun testObserve() = checkDirectory("observe")
  fun testWhereAssignment() = checkDirectory("where_assignment")
  fun testIf() = checkDirectory("if")

  private class Node(val kind: String, val children: List<Node>)

  private class Source(val name: String, val text: String)

  /**
   * A deliberate difference from Carbon's tree. If [topLevelMatches], the top-level nodes are still
   * compared; otherwise only the [reason] is rendered on both sides.
   */
  private class KnownDifference(val reason: String, val topLevelMatches: Boolean)

  /** @param relativePath a directory relative to [TESTDATA_DIR]. */
  private fun checkDirectory(relativePath: String) {
    val dir = File("$CARBON_LANG_DIR/$TESTDATA_DIR/$relativePath")
    val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".carbon") }!!.sortedBy { it.name }
    assertTrue("No test files in $dir", files.isNotEmpty())

    val expected = StringBuilder()
    val actual = StringBuilder()
    val staleKnownDifferences = KNOWN_DIFFERENCES.keys.filter { it.substringBefore(" / ").substringBeforeLast('/') == relativePath }.toMutableSet()
    for (file in files) {
      val text = FileUtil.loadFile(file)
      val expectedTrees = parseExpectedTrees(text)
      for (source in splitSources(file.name, text)) {
        val expectedTree = normalizeExpected(expectedTrees[source.name]
                                             ?: error("No expected tree for ${source.name} in ${file.name}"))
        val actualTree = normalizeActual(parseActual(source))
        val key = "$relativePath/${file.name}" + (if (source.name != file.name) " / ${source.name}" else "")
        val knownDifference = KNOWN_DIFFERENCES[key]
        val header = "=== $key" + (if (knownDifference != null) " (known difference: ${knownDifference.reason})" else "") + "\n"
        val (e, a) = when {
          knownDifference == null -> renderPair(expectedTree, actualTree, topLevelOnly = false)
          knownDifference.topLevelMatches -> renderPair(expectedTree, actualTree, topLevelOnly = true)
          else -> "" to ""
        }
        expected.append(header).append(e)
        actual.append(header).append(a)
        if (knownDifference != null) {
          val (fullE, fullA) = renderPair(expectedTree, actualTree, topLevelOnly = false)
          if (fullE != fullA) staleKnownDifferences.remove(key)
        }
      }
    }
    assertEquals(expected.toString(), actual.toString())
    assertTrue("These known differences don't differ any more (or don't exist), remove them from KNOWN_DIFFERENCES: $staleKnownDifferences",
               staleKnownDifferences.isEmpty())
  }

  // ---- Carbon test file format ----

  /** Splits a test file into its sources. Without `// --- ` markers, the whole file is one source. */
  private fun splitSources(fileName: String, text: String): List<Source> {
    val lines = text.lines()
    val markers = lines.indices.filter { lines[it].startsWith("// --- ") }
    if (markers.isEmpty()) {
      return listOf(Source(fileName, text))
    }
    val result = mutableListOf<Source>()
    for ((i, start) in markers.withIndex()) {
      val name = lines[start].removePrefix("// --- ").trim()
      if (name == "AUTOUPDATE-SPLIT") break
      val end = if (i + 1 < markers.size) markers[i + 1] else lines.size
      result.add(Source(name, lines.subList(start + 1, end).joinToString("\n")))
    }
    return result
  }

  /** Reads the expected trees, keyed by source name, from the `// CHECK:STDOUT:` lines. */
  private fun parseExpectedTrees(text: String): Map<String, List<Node>> {
    val result = mutableMapOf<String, List<Node>>()
    var name: String? = null
    var nodeLines = mutableListOf<Pair<Int, String>>()

    fun finish() {
      name?.let { result[it] = buildPostorderTree(nodeLines) }
      nodeLines = mutableListOf()
    }

    for (line in text.lines()) {
      if (!line.startsWith(STDOUT_PREFIX)) continue
      val content = line.removePrefix(STDOUT_PREFIX)
      val filename = FILENAME.matchEntire(content)
      if (filename != null) {
        finish()
        name = filename.groupValues[1]
        continue
      }
      // Lines which don't match are "(root)" and the continuation lines of multi-line tokens.
      val node = NODE.find(content) ?: continue
      nodeLines.add(node.groupValues[1].length to node.groupValues[2])
    }
    finish()
    return result
  }

  /**
   * Builds the tree from postorder (indent, kind) pairs: a node's children are the nodes one level
   * deeper which were printed since the previous node at its own level.
   */
  private fun buildPostorderTree(nodeLines: List<Pair<Int, String>>): List<Node> {
    if (nodeLines.isEmpty()) return emptyList()
    val minIndent = nodeLines.minOf { it.first }
    val pending = mutableMapOf<Int, MutableList<Node>>()
    for ((indent, kind) in nodeLines) {
      val depth = (indent - minIndent) / 2
      val children = pending.remove(depth + 1) ?: emptyList()
      pending.getOrPut(depth) { mutableListOf() }.add(Node(kind, children))
    }
    return pending[0] ?: emptyList()
  }

  // ---- Plugin tree ----

  private fun parseActual(source: Source): List<Node> {
    val file = createPsiFile(source.name.removeSuffix(".carbon"), source.text)
    return collect(file.node)
  }

  /** Collects parse nodes; tokens are dropped and error elements are transparent. */
  private fun collect(parent: ASTNode): List<Node> {
    val result = mutableListOf<Node>()
    var child = parent.firstChildNode
    while (child != null) {
      val type = child.elementType
      when {
        type is NodeKind -> result.add(Node(type.debugName, collect(child)))
        child.psi is PsiErrorElement -> result.addAll(collect(child))
      }
      child = child.treeNext
    }
    return result
  }

  // ---- Normalization ----

  /**
   * Removes nodes which the plugin doesn't create (see [NodeKind]): FileStart and FileEnd, and the
   * leaf nodes which only bracket a subtree in Carbon's postorder tree.
   */
  private fun normalizeExpected(nodes: List<Node>): List<Node> =
    nodes.filter { it.kind !in EXPECTED_ONLY }.map { Node(it.kind, normalizeExpected(it.children)) }

  /**
   * Carbon puts a declaration's introducer where the declaration starts, before the modifiers,
   * because it replaces the placeholder node added there. In PSI the introducer is at its token,
   * after the modifiers. This moves it back.
   */
  private fun normalizeActual(nodes: List<Node>): List<Node> {
    val children = nodes.map { Node(it.kind, normalizeActual(it.children)) }.toMutableList()
    val modifierCount = children.takeWhile { isModifier(it.kind) }.size
    if (modifierCount > 0 && modifierCount < children.size) {
      children.add(0, children.removeAt(modifierCount))
    }
    return children
  }

  private fun isModifier(kind: String) = kind.endsWith("Modifier") || kind == "ExternModifierWithLibrary"

  // ---- Rendering ----

  /**
   * Renders both trees, walking them side by side. Where the plugin has a node for unported syntax
   * (`UnportedDecl`, `UnportedPattern`), the expected node at the same position is rendered with
   * the same name and without children, so it doesn't show as a difference.
   */
  private fun renderPair(expected: List<Node>, actual: List<Node>, topLevelOnly: Boolean): Pair<String, String> {
    val e = StringBuilder()
    val a = StringBuilder()
    renderAligned(expected, actual, 0, topLevelOnly, e, a)
    return e.toString() to a.toString()
  }

  private fun renderAligned(expected: List<Node>, actual: List<Node>, depth: Int, topLevelOnly: Boolean,
                            e: StringBuilder, a: StringBuilder) {
    val indent = "  ".repeat(depth)
    var ei = 0
    var ai = 0
    while (ei < expected.size || ai < actual.size) {
      val exp = expected.getOrNull(ei)
      val act = actual.getOrNull(ai)
      if (act?.kind == UNPORTED_STATEMENTS) {
        // Matches the expected nodes up to those aligned with the actual nodes after it.
        val matched = maxOf(0, (expected.size - ei) - (actual.size - ai - 1))
        if (matched > 0) e.append(indent).append(act.kind).append('\n')
        a.append(indent).append(act.kind).append('\n')
        ei += matched
        ai++
        continue
      }
      when {
        exp != null && act != null && act.kind in UNPORTED -> {
          e.append(indent).append(act.kind).append('\n')
          a.append(indent).append(act.kind).append('\n')
        }
        exp != null && act != null && exp.kind == act.kind -> {
          e.append(indent).append(exp.kind).append('\n')
          a.append(indent).append(act.kind).append('\n')
          if (!topLevelOnly) renderAligned(exp.children, act.children, depth + 1, false, e, a)
        }
        else -> {
          exp?.let { render(it, depth, topLevelOnly, e) }
          act?.let { render(it, depth, topLevelOnly, a) }
        }
      }
      ei++
      ai++
    }
  }

  private fun render(node: Node, depth: Int, topLevelOnly: Boolean, out: StringBuilder) {
    out.append("  ".repeat(depth)).append(node.kind).append('\n')
    if (!topLevelOnly) {
      node.children.forEach { render(it, depth + 1, false, out) }
    }
  }

  companion object {
    private const val CARBON_LANG_DIR = "../../carbon-lang" // expect carbon-lang near the carbon-plugin
    private const val TESTDATA_DIR = "toolchain/parse/testdata"

    private const val PLACEMENT_NOT_PORTED =
      "placement check not ported, the misplaced declaration is parsed in full instead of skipped"

    private const val NO_SKIP_INTO_NEXT_LINE =
      "IDE recovery doesn't skip into a next line which starts a new declaration (Context.skipPastLikelyEnd)"

    private const val IF_EXPR_NOT_PORTED =
      "`if` expressions not ported: the skipped UnportedExpr takes the `{ ... }` body after a return type"

    private const val WHERE_NOT_PORTED =
      "`where` not ported: the skipped UnportedExpr takes the `= ...` default value after an invalid rewrite"

    /** The difference is inside a top-level node. */
    private fun inside(reason: String) = KnownDifference(reason, topLevelMatches = true)

    /** The difference is in the top-level nodes themselves. */
    private fun atTopLevel(reason: String) = KnownDifference(reason, topLevelMatches = false)

    /**
     * Sources where the plugin's tree deliberately differs from Carbon's, with the reason. Keys are
     * `<path relative to TESTDATA_DIR>[ / <source name>]`, as in the `===` headers of a failure.
     */
    private val KNOWN_DIFFERENCES = mapOf(
      "packages/export.carbon / fail_before_import.carbon" to inside(PLACEMENT_NOT_PORTED),
      "packages/import/export.carbon / fail_order.carbon" to inside(PLACEMENT_NOT_PORTED),
      "packages/import/fail_after_decl.carbon" to inside(PLACEMENT_NOT_PORTED),
      "packages/import/fail_after_decl_repeated.carbon" to inside(PLACEMENT_NOT_PORTED),
      "packages/library/fail_semi_before.carbon" to inside(PLACEMENT_NOT_PORTED),
      "packages/library/fail_too_late.carbon" to inside(PLACEMENT_NOT_PORTED),
      "packages/package/fail_after_decl.carbon" to inside(PLACEMENT_NOT_PORTED),
      "packages/package/fail_after_import.carbon" to inside(PLACEMENT_NOT_PORTED),
      "packages/package/fail_after_package.carbon" to inside(PLACEMENT_NOT_PORTED),
      "packages/package/fail_semi_before.carbon" to inside(PLACEMENT_NOT_PORTED),
      "namespace/fail_modifiers.carbon" to atTopLevel(NO_SKIP_INTO_NEXT_LINE),
      "packages/import/fail_in_nested_scope.carbon" to inside(PLACEMENT_NOT_PORTED),
      "packages/library/fail_in_nested_scope.carbon" to inside(PLACEMENT_NOT_PORTED),
      "packages/package/fail_in_nested_scope.carbon" to inside(PLACEMENT_NOT_PORTED),
      // Carbon's test says "We should resume parsing here after the previous error": the IDE does.
      "class/fail_base.carbon" to inside(NO_SKIP_INTO_NEXT_LINE),
      "basics/fail_missing_token_locations.carbon / fail_semi_before_comment.carbon" to atTopLevel(NO_SKIP_INTO_NEXT_LINE),
      "if_expr/in_type.carbon" to atTopLevel(IF_EXPR_NOT_PORTED),
      "where_expr/fail_rewrite.carbon / fail_after_and.carbon" to inside(WHERE_NOT_PORTED),
      "where_expr/fail_rewrite.carbon / fail_binary_op_after_designator.carbon" to inside(WHERE_NOT_PORTED),
      "where_expr/fail_rewrite.carbon / fail_designator_in_parens.carbon" to inside(WHERE_NOT_PORTED),
      "where_expr/fail_rewrite.carbon / fail_dot_keyword.carbon" to inside(WHERE_NOT_PORTED),
      "where_expr/fail_rewrite.carbon / fail_dot_self.carbon" to inside(WHERE_NOT_PORTED),
      "where_expr/fail_rewrite.carbon / fail_not_designator.carbon" to inside(WHERE_NOT_PORTED),
      "where_expr/fail_rewrite.carbon / fail_postfix_after_designator.carbon" to inside(WHERE_NOT_PORTED),
    )
    private const val STDOUT_PREFIX = "// CHECK:STDOUT:"
    private val FILENAME = Regex("""\s*- filename: (\S+)""")
    private val NODE = Regex("""^([ │]*)[╭├]─(\w+) '""")
    private val UNPORTED_STATEMENTS = NodeKind.UnportedStatements.debugName
    private val UNPORTED = setOf(NodeKind.UnportedDecl.debugName, NodeKind.UnportedPattern.debugName, NodeKind.UnportedExpr.debugName)
    private val EXPECTED_ONLY = setOf("FileStart", "FileEnd", "Placeholder", "InvalidParseStart")
  }
}
