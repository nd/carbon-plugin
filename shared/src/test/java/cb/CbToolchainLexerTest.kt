package cb

import cb.psi.CbLexer
import cb.psi.CbToken
import com.intellij.openapi.util.io.FileUtil
import com.intellij.psi.tree.IElementType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Path
import kotlin.io.path.name

class CbToolchainLexerTest {

  @Test
  fun basic_syntax() {
    checkTokens("toolchain/lex/testdata/basic_syntax.carbon")
  }

  @Test
  fun keywords() {
    checkTokens("toolchain/lex/testdata/keywords.carbon")
  }

  @Test
  fun periods() {
    checkTokens("toolchain/lex/testdata/periods.carbon")
  }

  @Test
  fun printing_digit_padding() {
    checkTokens("toolchain/lex/testdata/printing_digit_padding.carbon")
  }

  @Test
  fun printing_integer_literal() {
    checkTokens(
      "toolchain/lex/testdata/printing_integer_literal.carbon",
      mapOf(CbToken.Number.kind to "IntLiteral")
    )
  }

  @Test
  fun printing_real_literal() {
    checkTokens(
      "toolchain/lex/testdata/printing_real_literal.carbon",
      mapOf(CbToken.Number.kind to "RealLiteral")
    )
  }

  fun checkTokens(
    carbonTestFile: String,
    kindMapping: Map<String, String> = mapOf(),
  ) {
    val carbonLangDir = "../../carbon-lang" // expect carbon-lang near the carbon-plugin
    val testFile = Path.of("$carbonLangDir/$carbonTestFile")
    val text = FileUtil.loadFile(testFile.toFile())

    val skipKinds = setOf("FileStart", "FileEnd")

    val lexer = CbLexer()
    lexer.start(text, 0, text.length)
    val tokens = ArrayDeque<Pair<IElementType, String>>()
    var token: IElementType?
    while (true) {
      token = lexer.tokenType
      if (token == null) {
        break
      }
      if (token == CbToken.Comment) {
        val commentText = lexer.tokenText
        val text = commentText.removePrefix("// CHECK:STDOUT:")
        if (text != commentText) { // comment was starting with the prefix
          val properties = parse(checkStdout = text)
          val expectedTokenKind = properties["kind"]
          if (expectedTokenKind != null && expectedTokenKind !in skipKinds) {
            val (token, text) = tokens.removeFirst()
            val kind = (token as CbToken).kind
            val actualKind = kindMapping[kind] ?: kind
            assertEquals(expectedTokenKind, actualKind)
            assertEquals(properties["spelling"], text)
          }
        }
      } else if (token !in CbToken.COMMENTS && token !in CbToken.WHITESPACES) {
        tokens.add(token to lexer.tokenText)
      }
      lexer.advance()
    }
  }

  fun parse(checkStdout: String): Map<String, Any> {
    var text = checkStdout.trimStart(' ', '-').trimEnd()
    if (!text.startsWith("{") || !text.endsWith("}")) {
      return emptyMap()
    }
    text = text.removePrefix("{").removeSuffix("}")
    val result = mutableMapOf<String, Any>()
    var idx = 0
    while (idx < text.length) {
      val colonIdx = text.indexOf(':', startIndex = idx)
      if (colonIdx == -1) {
        break
      }
      val propertyName = text.substring(idx, colonIdx).trim()

      // skip spaces
      idx = colonIdx + 1
      while (idx < text.length && text[idx] == ' ') {
        idx++
      }

      if (idx == text.length) {
        break
      }

      val c = text[idx]
      val propertyValue = if (c == 't') {
        assertTrue(text.substring(idx).startsWith("true"))
        idx += "true".length
        true
      }
      else if (c == 'f') {
        assertTrue(text.substring(idx).startsWith("false"))
        idx += "false".length
        false
      }
      else if (c in '0'..'9') {
        var endIdx = idx + 1
        while (endIdx < text.length && text[endIdx] in '0'..'9') {
          endIdx++
        }
        val value = Integer.parseInt(text.substring(idx, endIdx))
        idx = endIdx
        value
      }
      else if (c == '"') {
        var endIdx = idx+1
        while (endIdx < text.length) {
          if (text[endIdx] == '\\') {
            endIdx += 2
          }
          else if (text[endIdx] == '"') {
            break
          }
          else {
            endIdx += 1
          }
        }
        val value = text.substring(idx+1, endIdx)
        idx = endIdx+1
        value
      }
      else {
        var endIdx = idx+1
        while (endIdx < text.length) {
          if (text[endIdx] == ',') {
            break
          }
          else {
            endIdx++
          }
        }
        val value = text.substring(idx, endIdx)
        idx = endIdx+1
        value
      }

      if (propertyValue != null) {
        result[propertyName] = propertyValue
      }
      if (idx < text.length && text[idx] == ',') {
        idx++
      }
    }
    return result
  }
}
