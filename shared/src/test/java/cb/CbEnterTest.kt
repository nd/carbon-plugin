package cb

import cb.fmt.CbFormattingModelBuilder
import cb.fmt.applyCarbonIndents
import cb.psi.CbParserDefinition
import cb.fmt.CbLineIndentProvider
import com.intellij.application.options.CodeStyle
import com.intellij.openapi.fileTypes.LanguageSyntaxHighlighters
import com.intellij.openapi.extensions.ExtensionPointName
import com.intellij.psi.codeStyle.lineIndent.LineIndentProvider
import com.intellij.lang.LanguageFormatting
import com.intellij.lang.LanguageParserDefinitions
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/** The indent of a new line typed with Enter, from the formatter's `getChildAttributes`. `<caret>` marks the caret. */
class CbEnterTest : BasePlatformTestCase() {

  override fun setUp() {
    super.setUp()
    // The shared module's test sandbox has no plugin.xml: register the extensions the formatter needs.
    LanguageParserDefinitions.INSTANCE.addExplicitExtension(CbLanguage, CbParserDefinition(), testRootDisposable)
    LanguageFormatting.INSTANCE.addExplicitExtension(CbLanguage, CbFormattingModelBuilder(), testRootDisposable)
    applyCarbonIndents(CodeStyle.getSettings(project).getIndentOptions(CbFileType.INSTANCE))
    // The line indent provider reads the editor highlighter's tokens.
    LanguageSyntaxHighlighters.getInstance().addExplicitExtension(CbLanguage, CbSyntaxHighlighter(), testRootDisposable)
    ExtensionPointName.create<LineIndentProvider>("com.intellij.lineIndentProvider").point
      .registerExtension(CbLineIndentProvider(), testRootDisposable)
  }

  /** The line indent provider gives the indent on Enter itself, instead of the formatter after a commit. */
  fun testLineIndentProvider() {
    checkProviderIndent(
      """
        |fn F() {
        |<caret>
      """.trimMargin(),
      "  ",
    )
    checkProviderIndent(
      """
        |fn F() {
        |  if (true) {
        |<caret>
      """.trimMargin(),
      "    ",
    )
    checkProviderIndent(
      """
        |fn F() {
        |  return;
        |<caret>
      """.trimMargin(),
      "  ",
    )
    checkProviderIndent(
      """
        |fn F() {
        |  if (true) {
        |  }
        |<caret>
      """.trimMargin(),
      "  ",
    )
    checkProviderIndent(
      """
        |fn F() {
        |  var x: i32 =
        |      1;
        |<caret>
      """.trimMargin(),
      "  ",
    )
    checkProviderIndent(
      """
        |fn F() {
        |<caret>}
      """.trimMargin(),
      "",
    )
    // Left to the formatter.
    checkProviderIndent(
      """
        |fn F(
        |<caret>
      """.trimMargin(),
      null,
    )
    checkProviderIndent(
      """
        |fn F() {
        |  return
        |<caret>
      """.trimMargin(),
      null,
    )
  }

  private fun checkProviderIndent(text: String, expected: String?) {
    myFixture.configureByText(CbFileType.INSTANCE, text)
    val indent = CbLineIndentProvider().getLineIndent(project, myFixture.editor, CbLanguage, myFixture.caretOffset)
    assertEquals(text, expected, indent)
  }

  fun testFunctionBody() {
    doTest(
      "fn F() {<caret>}",
      """
        |fn F() {
        |  <caret>
        |}
      """.trimMargin(),
    )
  }

  fun testAfterStatement() {
    doTest(
      """
        |fn F() {
        |  return;<caret>
        |}
      """.trimMargin(),
      """
        |fn F() {
        |  return;
        |  <caret>
        |}
      """.trimMargin(),
    )
  }

  fun testNestedBlock() {
    doTest(
      """
        |fn F() {
        |  if (true) {<caret>}
        |}
      """.trimMargin(),
      """
        |fn F() {
        |  if (true) {
        |    <caret>
        |  }
        |}
      """.trimMargin(),
    )
  }

  fun testClassBody() {
    doTest(
      "class C {<caret>}",
      """
        |class C {
        |  <caret>
        |}
      """.trimMargin(),
    )
  }

  fun testCallArguments() {
    doTest(
      """
        |fn F() {
        |  G(
        |    1,<caret>
        |  );
        |}
      """.trimMargin(),
      """
        |fn F() {
        |  G(
        |    1,
        |    <caret>
        |  );
        |}
      """.trimMargin(),
    )
  }

  fun testParams() {
    doTest(
      """
        |fn F(
        |  a: i32,<caret>
        |) {}
      """.trimMargin(),
      """
        |fn F(
        |  a: i32,
        |  <caret>
        |) {}
      """.trimMargin(),
    )
  }

  fun testContinuation() {
    doTest(
      """
        |fn F() {
        |  return<caret>
        |      1;
        |}
      """.trimMargin(),
      """
        |fn F() {
        |  return
        |      <caret>
        |      1;
        |}
      """.trimMargin(),
    )
  }

  fun testTopLevel() {
    doTest(
      "fn F() {}<caret>",
      """
        |fn F() {}
        |<caret>
      """.trimMargin(),
    )
  }

  fun testUnclosedBody() {
    doTest(
      "fn F() {<caret>",
      """
        |fn F() {
        |  <caret>
      """.trimMargin(),
    )
  }

  fun testUnclosedBodyAfterStatement() {
    doTest(
      """
        |fn F() {
        |  return;<caret>
      """.trimMargin(),
      """
        |fn F() {
        |  return;
        |  <caret>
      """.trimMargin(),
    )
  }

  fun testUnclosedNestedBlock() {
    doTest(
      """
        |fn F() {
        |  if (true) {<caret>
      """.trimMargin(),
      """
        |fn F() {
        |  if (true) {
        |    <caret>
      """.trimMargin(),
    )
  }

  fun testUnclosedParams() {
    doTest(
      "fn F(a: i32,<caret>",
      """
        |fn F(a: i32,
        |  <caret>
      """.trimMargin(),
    )
  }

  private fun doTest(before: String, after: String) {
    myFixture.configureByText(CbFileType.INSTANCE, before)
    assertEquals(CbLanguage, myFixture.file.language)
    myFixture.performEditorAction(IdeActions.ACTION_EDITOR_ENTER)
    // Compare the text with the caret marker: checkResult's failure doesn't show the actual text in Gradle's output.
    val text = myFixture.editor.document.text
    val caret = myFixture.editor.caretModel.offset
    assertEquals(after, text.substring(0, caret) + "<caret>" + text.substring(caret))
  }
}
