package cb

import cb.psi.CbParserDefinition
import cb.psi.CbQuoteHandler
import com.intellij.lang.LanguageParserDefinitions
import com.intellij.lang.LanguageQuoteHandling
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.fileTypes.LanguageSyntaxHighlighters
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class CbQuoteHandlerTest : BasePlatformTestCase() {

  override fun setUp() {
    super.setUp()
    LanguageParserDefinitions.INSTANCE.addExplicitExtension(CbLanguage, CbParserDefinition(), testRootDisposable)
    LanguageSyntaxHighlighters.getInstance().addExplicitExtension(CbLanguage, CbSyntaxHighlighter(), testRootDisposable)
    LanguageQuoteHandling.INSTANCE.addExplicitExtension(CbLanguage, CbQuoteHandler(), testRootDisposable)
  }

  fun testOpeningQuoteAddsClosing() {
    doTypeTest("var s: str = <caret>", "\"", "var s: str = \"<caret>\"")
  }

  fun testOpeningQuoteBeforeSemicolon() {
    doTypeTest("var s: str = <caret>;", "\"", "var s: str = \"<caret>\";")
  }

  fun testClosingQuoteIsTypedOver() {
    doTypeTest("var s: str = \"abc<caret>\";", "\"", "var s: str = \"abc\"<caret>;")
  }

  fun testTypeWholeString() {
    doTypeTest("var s: str = <caret>;", "\"abc\"", "var s: str = \"abc\"<caret>;")
  }

  fun testEscapedQuoteIsInserted() {
    doTypeTest("var s: str = \"a\\<caret>\";", "\"", "var s: str = \"a\\\"<caret>\";")
  }

  fun testClosingUnterminatedString() {
    doTypeTest("var s: str = \"abc<caret>", "\"", "var s: str = \"abc\"<caret>")
  }

  fun testNoPairBeforeLiteralOnSameLine() {
    // Another string on the line is unterminated: the typed quote closes it instead of opening a pair.
    doTypeTest("var s: str = <caret>abc\";", "\"", "var s: str = \"<caret>abc\";")
  }

  fun testRawStringGetsClosingHash() {
    doTypeTest("var s: str = #<caret>;", "\"", "var s: str = #\"<caret>\"#;")
  }

  fun testRawStringGetsClosingHashes() {
    doTypeTest("var s: str = ##<caret>;", "\"", "var s: str = ##\"<caret>\"##;")
  }

  fun testRawStringAtEndOfLine() {
    doTypeTest("var s: str = #<caret>\nvar t: i32 = 1;", "\"", "var s: str = #\"<caret>\"#\nvar t: i32 = 1;")
  }

  fun testRawStringAtEndOfFile() {
    doTypeTest("var s: str = #<caret>", "\"", "var s: str = #\"<caret>\"#")
  }

  fun testQuoteInsideRawStringIsInserted() {
    // A `"` without `#` doesn't end a raw string.
    doTypeTest("var s: str = #\"abc<caret>\"#;", "\"", "var s: str = #\"abc\"<caret>\"#;")
  }

  fun testClosingRawString() {
    doTypeTest("var s: str = #\"abc<caret>", "\"", "var s: str = #\"abc\"<caret>")
  }

  fun testClosedRawStringOnLine() {
    // `#"abc"#` is closed: the new string gets its closing quote.
    doTypeTest("var s: str = #\"abc\"# + <caret>;", "\"", "var s: str = #\"abc\"# + \"<caret>\";")
  }

  fun testCharGetsClosingQuote() {
    doTypeTest("var c: char = <caret>;", "'", "var c: char = '<caret>';")
  }

  fun testTypeWholeChar() {
    doTypeTest("var c: char = <caret>;", "'a'", "var c: char = 'a'<caret>;")
  }

  fun testEscapedCharQuoteIsInserted() {
    doTypeTest("var c: char = '\\<caret>';", "'", "var c: char = '\\'<caret>';")
  }

  fun testCharBeforeIdentifierIsNotPaired() {
    doTypeTest("var c: char = <caret>a;", "'", "var c: char = '<caret>a;")
  }

  fun testRawCharGetsClosingHash() {
    doTypeTest("var c: char = #<caret>;", "'", "var c: char = #'<caret>'#;")
  }

  fun testClosedCharOnLine() {
    doTypeTest("var s: bool = 'a' == <caret>;", "'", "var s: bool = 'a' == '<caret>';")
  }

  fun testBlockStringGetsClosingQuotes() {
    doTypeTest("var s: str = <caret>;", "'''", "var s: str = '''<caret>''';")
  }

  fun testRawBlockStringGetsClosingQuotes() {
    doTypeTest("var s: str = #<caret>;", "'''", "var s: str = #'''<caret>'''#;")
  }

  fun testBlockStringThenEnter() {
    doTypeTest("var s: str = <caret>;", "'''\n", "var s: str = '''\n<caret>''';")
  }

  fun testBackspaceDeletesCharPair() {
    myFixture.configureByText(CbFileType.INSTANCE, "var c: char = '<caret>';")
    myFixture.performEditorAction(IdeActions.ACTION_EDITOR_BACKSPACE)
    assertEquals("var c: char = <caret>;", textWithCaret())
  }

  fun testBackspaceDeletesPair() {
    myFixture.configureByText(CbFileType.INSTANCE, "var s: str = \"<caret>\";")
    myFixture.performEditorAction(IdeActions.ACTION_EDITOR_BACKSPACE)
    assertEquals("var s: str = <caret>;", textWithCaret())
  }

  fun testBackspaceKeepsClosingQuoteOfNonEmptyString() {
    myFixture.configureByText(CbFileType.INSTANCE, "var s: str = \"a<caret>\";")
    myFixture.performEditorAction(IdeActions.ACTION_EDITOR_BACKSPACE)
    assertEquals("var s: str = \"<caret>\";", textWithCaret())
  }

  private fun doTypeTest(before: String, typed: String, after: String) {
    myFixture.configureByText(CbFileType.INSTANCE, before)
    myFixture.type(typed)
    assertEquals(after, textWithCaret())
  }

  // Compare the text with the caret marker: checkResult's failure doesn't show the actual text in Gradle's output.
  private fun textWithCaret(): String {
    val text = myFixture.editor.document.text
    val caret = myFixture.editor.caretModel.offset
    return text.substring(0, caret) + "<caret>" + text.substring(caret)
  }
}
