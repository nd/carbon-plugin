package cb.fmt

import cb.CbLanguage
import com.intellij.application.options.CodeStyleAbstractConfigurable
import com.intellij.application.options.CodeStyleAbstractPanel
import com.intellij.application.options.IndentOptionsEditor
import com.intellij.application.options.SmartIndentOptionsEditor
import com.intellij.application.options.TabbedLanguageCodeStylePanel
import com.intellij.lang.Language
import com.intellij.psi.codeStyle.CodeStyleConfigurable
import com.intellij.psi.codeStyle.CodeStyleSettings
import com.intellij.psi.codeStyle.CommonCodeStyleSettings
import com.intellij.psi.codeStyle.LanguageCodeStyleSettingsProvider

class CbCodeStyleSettingsProvider : LanguageCodeStyleSettingsProvider() {

  override fun getLanguage(): Language = CbLanguage

  override fun customizeDefaults(
    commonSettings: CommonCodeStyleSettings,
    indentOptions: CommonCodeStyleSettings.IndentOptions,
  ) {
    applyCarbonIndents(indentOptions)
  }

  override fun getIndentOptionsEditor(): IndentOptionsEditor = SmartIndentOptionsEditor()

  override fun getCodeSample(settingsType: SettingsType): String = CODE_SAMPLE

  override fun createConfigurable(baseSettings: CodeStyleSettings, modelSettings: CodeStyleSettings): CodeStyleConfigurable {
    return object : CodeStyleAbstractConfigurable(baseSettings, modelSettings, configurableDisplayName) {
      override fun createPanel(settings: CodeStyleSettings): CodeStyleAbstractPanel {
        return object : TabbedLanguageCodeStylePanel(CbLanguage, currentSettings, settings) {
          // The formatter only uses indent options: the spaces, wrapping and blank lines tabs would be empty.
          override fun initTabs(settings: CodeStyleSettings) {
            addIndentOptionsTab(settings)
          }
        }
      }
    }
  }
}

/** Carbon's defaults: its formatter (`toolchain/format`) indents blocks by 2. */
fun applyCarbonIndents(indentOptions: CommonCodeStyleSettings.IndentOptions) {
  indentOptions.INDENT_SIZE = 2
  indentOptions.CONTINUATION_INDENT_SIZE = 4
  indentOptions.TAB_SIZE = 2
}

private val CODE_SAMPLE = """
  class Point {
    var x: i32;
    var y: i32;
  }

  fn Abs(n: i32) -> i32 {
    if (n < 0) {
      return -n;
    }
    return n;
  }
""".trimIndent()
