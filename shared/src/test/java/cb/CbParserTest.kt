package cb

import cb.psi.CbParserDefinition
import com.intellij.testFramework.ParsingTestCase
import java.nio.file.Path

class CbParserTest : ParsingTestCase("parser", "carbon", CbParserDefinition()) {

  override fun getTestDataPath(): String {
    return Path.of("src/test/data").toAbsolutePath().toString()
  }

  override fun getTestName(lowercaseFirstLetter: Boolean): String {
    return super.getTestName(true)
  }

  fun doTest() {
    doTest(true)
  }

  fun testLibrary() {
    doTest()
  }

  fun testPackage() {
    doTest()
  }

  fun testImport() {
    doTest()
  }

  fun testImportRecovery() {
    doTest()
  }

  fun testClass() {
    doTest()
  }

  fun testExpressions() {
    doTest()
  }

  fun testOperators() {
    doTest()
  }

  fun testBrackets() {
    doTest()
  }

  fun testStruct() {
    doTest()
  }

  fun testFunctions() {
    doTest()
  }

  fun testIfWhere() {
    doTest()
  }

  fun testStatements() {
    doTest()
  }

  fun testImpl() {
    doTest()
  }

  fun testOtherDecls() {
    doTest()
  }

  fun testPrimaryExprs() {
    doTest()
  }

  fun testStructPatterns() {
    doTest()
  }

  fun testMatch() {
    doTest()
  }

  fun testPatterns() {
    doTest()
  }

  fun testAlias() {
    doTest()
  }

  fun testExport() {
    doTest()
  }

  fun testNamespace() {
    doTest()
  }

  fun testDeclarations() {
    doTest()
  }

  fun testModifierAtEof() {
    doTest()
  }

  fun testUnmatchedCloseBrace() {
    doTest()
  }
}