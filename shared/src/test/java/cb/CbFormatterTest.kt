package cb

import cb.fmt.CbFormattingModelBuilder
import cb.fmt.applyCarbonIndents
import cb.psi.CbParserDefinition
import com.intellij.lang.LanguageFormatting
import com.intellij.lang.LanguageParserDefinitions
import com.intellij.openapi.fileTypes.FileType
import com.intellij.psi.formatter.FormatterTestCase
import java.nio.file.Path

class CbFormatterTest : FormatterTestCase() {

  override fun setUp() {
    super.setUp()
    // The shared module's test sandbox has no plugin.xml, so the extensions from carbon.plugin.shared.xml
    // aren't registered: register the ones formatting needs.
    LanguageParserDefinitions.INSTANCE.addExplicitExtension(CbLanguage, CbParserDefinition(), testRootDisposable)
    LanguageFormatting.INSTANCE.addExplicitExtension(CbLanguage, CbFormattingModelBuilder(), testRootDisposable)
    // CbLanguageCodeStyleSettingsProvider isn't registered either: apply its indents. The test resets settings.
    applyCarbonIndents(settings.getIndentOptions(CbFileType.INSTANCE))
  }

  override fun getTestDataPath(): String {
    return Path.of("src/test/data").toAbsolutePath().toString()
  }

  override fun getBasePath(): String {
    return "formatter"
  }

  override fun getFileExtension(): String {
    return "carbon"
  }

  override fun getFileType(fileName: String): FileType {
    return CbFileType.INSTANCE
  }

  fun testSpacing() {
    doTest()
  }

  fun testOperators() {
    doTest()
  }

  fun testKeywords() {
    doTest()
  }

  fun testIndents() {
    doTest()
  }

  fun testImpl() {
    doTest()
  }

  fun testDeclarations() {
    doTest()
  }

  fun testContinuation() {
    doTest()
  }

  fun testParams() {
    doTest()
  }

  fun testBrackets() {
    doTest()
  }
}
