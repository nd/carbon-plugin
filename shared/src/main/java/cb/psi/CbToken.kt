package cb.psi

import cb.CbLanguage
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.TokenSet

class CbToken(
  val name: String,
  val id: Int,
  val spelling: String? = null, // not null for tokens with fixed spelling, like keywords
  val kind: String = name,
) : IElementType(name, CbLanguage) {

  companion object {
    @JvmField val Whitespace = CbToken("Whitespace", CbTokenId.WHITESPACE)
    @JvmField val Newline = CbToken("Newline", CbTokenId.NEWLINE)
    @JvmField val Comment = CbToken("Comment", CbTokenId.COMMENT)
    @JvmField val Number = CbToken("Number", CbTokenId.NUMBER)

    @JvmField val GreaterGreaterEqual = CbToken("GreaterGreaterEqual", CbTokenId.GREATER_GREATER_EQUAL, ">>=")
    @JvmField val LessLessEqual = CbToken("LessLessEqual", CbTokenId.LESS_LESS_EQUAL, "<<=")
    @JvmField val AmpEqual = CbToken("AmpEqual", CbTokenId.AMP_EQUAL, "&=")
    @JvmField val CaretEqual = CbToken("CaretEqual", CbTokenId.CARET_EQUAL, "^=")
    @JvmField val ColonEqual = CbToken("ColonEqual", CbTokenId.COLON_EQUAL, ":=")
    @JvmField val ColonExclaim = CbToken("ColonExclaim", CbTokenId.COLON_EXCLAIM, ":!")
    @JvmField val EqualEqual = CbToken("EqualEqual", CbTokenId.EQUAL_EQUAL, "==")
    @JvmField val EqualGreater = CbToken("EqualGreater", CbTokenId.EQUAL_GREATER, "=>")
    @JvmField val ExclaimEqual = CbToken("ExclaimEqual", CbTokenId.EXCLAIM_EQUAL, "!=")
    @JvmField val GreaterEqual = CbToken("GreaterEqual", CbTokenId.GREATER_EQUAL, ">=")
    @JvmField val GreaterGreater = CbToken("GreaterGreater", CbTokenId.GREATER_GREATER, ">>")
    @JvmField val LessEqual = CbToken("LessEqual", CbTokenId.LESS_EQUAL, "<=")
    @JvmField val LessGreater = CbToken("LessGreater", CbTokenId.LESS_GREATER, "<>")
    @JvmField val LessLess = CbToken("LessLess", CbTokenId.LESS_LESS, "<<")
    @JvmField val LessMinus = CbToken("LessMinus", CbTokenId.LESS_MINUS, "<-")
    @JvmField val MinusEqual = CbToken("MinusEqual", CbTokenId.MINUS_EQUAL, "-=")
    @JvmField val MinusGreater = CbToken("MinusGreater", CbTokenId.MINUS_GREATER, "->")
    @JvmField val MinusMinus = CbToken("MinusMinus", CbTokenId.MINUS_MINUS, "--")
    @JvmField val PercentEqual = CbToken("PercentEqual", CbTokenId.PERCENT_EQUAL, "%=")
    @JvmField val PipeEqual = CbToken("PipeEqual", CbTokenId.PIPE_EQUAL, "|=")
    @JvmField val PlusEqual = CbToken("PlusEqual", CbTokenId.PLUS_EQUAL, "+=")
    @JvmField val PlusPlus = CbToken("PlusPlus", CbTokenId.PLUS_PLUS, "++")
    @JvmField val SlashEqual = CbToken("SlashEqual", CbTokenId.SLASH_EQUAL, "/=")
    @JvmField val StarEqual = CbToken("StarEqual", CbTokenId.STAR_EQUAL, "*=")
    @JvmField val TildeEqual = CbToken("TildeEqual", CbTokenId.TILDE_EQUAL, "~=")
    @JvmField val Amp = CbToken("Amp", CbTokenId.AMP, "&")
    @JvmField val Caret = CbToken("Caret", CbTokenId.CARET, "^")
    @JvmField val Colon = CbToken("Colon", CbTokenId.COLON, ":")
    @JvmField val Equal = CbToken("Equal", CbTokenId.EQUAL, "=")
    @JvmField val Exclaim = CbToken("Exclaim", CbTokenId.EXCLAIM, "!")
    @JvmField val Greater = CbToken("Greater", CbTokenId.GREATER, ">")
    @JvmField val Less = CbToken("Less", CbTokenId.LESS, "<")
    @JvmField val Minus = CbToken("Minus", CbTokenId.MINUS, "-")
    @JvmField val Percent = CbToken("Percent", CbTokenId.PERCENT, "%")
    @JvmField val Period = CbToken("Period", CbTokenId.PERIOD, ".")
    @JvmField val Pipe = CbToken("Pipe", CbTokenId.PIPE, "|")
    @JvmField val Plus = CbToken("Plus", CbTokenId.PLUS, "+")
    @JvmField val Question = CbToken("Question", CbTokenId.QUESTION, "?")
    @JvmField val Slash = CbToken("Slash", CbTokenId.SLASH, "/")
    @JvmField val Star = CbToken("Star", CbTokenId.STAR, "*")
    @JvmField val Tilde = CbToken("Tilde", CbTokenId.TILDE, "~")
    @JvmField val Comma = CbToken("Comma", CbTokenId.COMMA, ",")
    @JvmField val Semi = CbToken("Semi", CbTokenId.SEMI, ";")
    @JvmField val OpenSquareBracket = CbToken("OpenSquareBracket", CbTokenId.OPEN_SQUARE_BRACKET, "[")
    @JvmField val CloseSquareBracket = CbToken("CloseSquareBracket", CbTokenId.CLOSE_SQUARE_BRACKET, "]")
    @JvmField val OpenParen = CbToken("OpenParen", CbTokenId.OPEN_PAREN, "(")
    @JvmField val CloseParen = CbToken("CloseParen", CbTokenId.CLOSE_PAREN, ")")
    @JvmField val OpenCurlyBrace = CbToken("OpenCurlyBrace", CbTokenId.OPEN_CURLY_BRACE, "{")
    @JvmField val CloseCurlyBrace = CbToken("CloseCurlyBrace", CbTokenId.CLOSE_CURLY_BRACE, "}")

    @JvmField val Identifier = CbToken("Identifier", CbTokenId.IDENTIFIER)
    @JvmField val RawIdentifier = CbToken("RawIdentifier", CbTokenId.RAW_IDENTIFIER, kind = "Identifier")

    @JvmField val Abstract = CbToken("Abstract", CbTokenId.ABSTRACT, "abstract")
    @JvmField val Adapt = CbToken("Adapt", CbTokenId.ADAPT, "adapt")
    @JvmField val Alias = CbToken("Alias", CbTokenId.ALIAS, "alias")
    @JvmField val And = CbToken("And", CbTokenId.AND, "and")
    @JvmField val As = CbToken("As", CbTokenId.AS, "as")
    @JvmField val Auto = CbToken("Auto", CbTokenId.AUTO, "auto")
    @JvmField val Base = CbToken("Base", CbTokenId.BASE, "base")
    @JvmField val Break = CbToken("Break", CbTokenId.BREAK, "break")
    @JvmField val Core = CbToken("Core", CbTokenId.CORE, "Core")
    @JvmField val Case = CbToken("Case", CbTokenId.CASE, "case")
    @JvmField val Choice = CbToken("Choice", CbTokenId.CHOICE, "choice")
    @JvmField val Class = CbToken("Class", CbTokenId.CLASS, "class")
    @JvmField val Constraint = CbToken("Constraint", CbTokenId.CONSTRAINT, "constraint")
    @JvmField val Continue = CbToken("Continue", CbTokenId.CONTINUE, "continue")
    @JvmField val Default = CbToken("Default", CbTokenId.DEFAULT, "default")
    @JvmField val Else = CbToken("Else", CbTokenId.ELSE, "else")
    @JvmField val Export = CbToken("Export", CbTokenId.EXPORT, "export")
    @JvmField val Extend = CbToken("Extend", CbTokenId.EXTEND, "extend")
    @JvmField val Final = CbToken("Final", CbTokenId.FINAL, "final")
    @JvmField val Fn = CbToken("Fn", CbTokenId.FN, "fn")
    @JvmField val For = CbToken("For", CbTokenId.FOR, "for")
    @JvmField val Forall = CbToken("Forall", CbTokenId.FORALL, "forall")
    @JvmField val Friend = CbToken("Friend", CbTokenId.FRIEND, "friend")
    @JvmField val Generic = CbToken("Generic", CbTokenId.GENERIC, "generic")
    @JvmField val If = CbToken("If", CbTokenId.IF, "if")
    @JvmField val Impl = CbToken("Impl", CbTokenId.IMPL, "impl")
    @JvmField val Impls = CbToken("Impls", CbTokenId.IMPLS, "impls")
    @JvmField val Import = CbToken("Import", CbTokenId.IMPORT, "import")
    @JvmField val In = CbToken("In", CbTokenId.IN, "in")
    @JvmField val Interface = CbToken("Interface", CbTokenId.INTERFACE, "interface")
    @JvmField val Let = CbToken("Let", CbTokenId.LET, "let")
    @JvmField val Library = CbToken("Library", CbTokenId.LIBRARY, "library")
    @JvmField val Like = CbToken("Like", CbTokenId.LIKE, "like")
    @JvmField val Match = CbToken("Match", CbTokenId.MATCH, "match")
    @JvmField val Namespace = CbToken("Namespace", CbTokenId.NAMESPACE, "namespace")
    @JvmField val Not = CbToken("Not", CbTokenId.NOT, "not")
    @JvmField val Observe = CbToken("Observe", CbTokenId.OBSERVE, "observe")
    @JvmField val Or = CbToken("Or", CbTokenId.OR, "or")
    @JvmField val Override = CbToken("Override", CbTokenId.OVERRIDE, "override")
    @JvmField val Package = CbToken("Package", CbTokenId.PACKAGE, "package")
    @JvmField val Partial = CbToken("Partial", CbTokenId.PARTIAL, "partial")
    @JvmField val Private = CbToken("Private", CbTokenId.PRIVATE, "private")
    @JvmField val Protected = CbToken("Protected", CbTokenId.PROTECTED, "protected")
    @JvmField val Ref = CbToken("Ref", CbTokenId.REF, "ref")
    @JvmField val Require = CbToken("Require", CbTokenId.REQUIRE, "require")
    @JvmField val Return = CbToken("Return", CbTokenId.RETURN, "return")
    @JvmField val Returned = CbToken("Returned", CbTokenId.RETURNED, "returned")
    @JvmField val Runtime = CbToken("Runtime", CbTokenId.RUNTIME, "runtime")
    @JvmField val SelfValueIdentifier = CbToken("SelfValueIdentifier", CbTokenId.SELF_VALUE_IDENTIFIER, "self")
    @JvmField val SelfTypeIdentifier = CbToken("SelfTypeIdentifier", CbTokenId.SELF_TYPE_IDENTIFIER, "Self")
    @JvmField val Template = CbToken("Template", CbTokenId.TEMPLATE, "template")
    @JvmField val Then = CbToken("Then", CbTokenId.THEN, "then")
    @JvmField val Type = CbToken("Type", CbTokenId.TYPE, "type")
    @JvmField val Var = CbToken("Var", CbTokenId.VAR, "var")
    @JvmField val Virtual = CbToken("Virtual", CbTokenId.VIRTUAL, "virtual")
    @JvmField val Where = CbToken("Where", CbTokenId.WHERE, "where")
    @JvmField val While = CbToken("While", CbTokenId.WHILE, "while")

    @JvmField val NumericTypeLiteral = CbToken("NumericTypeLiteral", CbTokenId.NUMERIC_TYPE_LITERAL)
    @JvmField val StringLiteral = CbToken("StringLiteral", CbTokenId.STRING)
    @JvmField val RawStringLiteral = CbToken("RawStringLiteral", CbTokenId.RAW_STRING, kind = "StringLiteral")
    @JvmField val BlockStringLiteral = CbToken("BlockStringLiteral", CbTokenId.BLOCK_STRING, kind = "StringLiteral")
    @JvmField val RawBlockStringLiteral = CbToken("RawBlockStringLiteral", CbTokenId.RAW_BLOCK_STRING, kind = "StringLiteral")

    @JvmField val Array = CbToken("Array", CbTokenId.ARRAY, "array")
    @JvmField val Bool = CbToken("Bool", CbTokenId.BOOL, "bool")
    @JvmField val Char = CbToken("Char", CbTokenId.CHAR, "char")
    @JvmField val Const = CbToken("Const", CbTokenId.CONST, "const")
    @JvmField val Cpp = CbToken("Cpp", CbTokenId.CPP, "Cpp")
    @JvmField val Eval = CbToken("Eval", CbTokenId.EVAL, "eval")
    @JvmField val Expand = CbToken("Expand", CbTokenId.EXPAND, "expand")
    @JvmField val Extern = CbToken("Extern", CbTokenId.EXTERN, "extern")
    @JvmField val False = CbToken("False", CbTokenId.FALSE, "false")
    @JvmField val Form = CbToken("Form", CbTokenId.FORM, "form")
    @JvmField val Inline = CbToken("Inline", CbTokenId.INLINE, "inline")
    @JvmField val MatchFirst = CbToken("MatchFirst", CbTokenId.MATCH_FIRST, "match_first")
    @JvmField val MustEval = CbToken("MustEval", CbTokenId.MUST_EVAL, "musteval")
    @JvmField val Static = CbToken("Static", CbTokenId.STATIC, "static")
    @JvmField val Str = CbToken("Str", CbTokenId.STR, "str")
    @JvmField val True = CbToken("True", CbTokenId.TRUE, "true")
    @JvmField val TypeOf = CbToken("TypeOf", CbTokenId.TYPE_OF, "typeof")
    @JvmField val Underscore = CbToken("Underscore", CbTokenId.UNDERSCORE, "_")
    @JvmField val Unsafe = CbToken("Unsafe", CbTokenId.UNSAFE, "unsafe")
    @JvmField val Unused = CbToken("Unused", CbTokenId.UNUSED, "unused")
    @JvmField val Val = CbToken("Val", CbTokenId.VAL, "val")

    @JvmField val LessEqualGreater = CbToken("LessEqualGreater", CbTokenId.LESS_EQUAL_GREATER, "<=>")
    @JvmField val MinusGreaterQuestion = CbToken("MinusGreaterQuestion", CbTokenId.MINUS_GREATER_QUESTION, "->?")
    @JvmField val At = CbToken("At", CbTokenId.AT, "@")
    @JvmField val Backslash = CbToken("Backslash", CbTokenId.BACKSLASH, "\\")
    @JvmField val PeriodPeriodPeriod = CbToken("PeriodPeriodPeriod", CbTokenId.PERIOD_PERIOD_PERIOD, "...")
    @JvmField val ColonQuestion = CbToken("ColonQuestion", CbTokenId.COLON_QUESTION, ":?")

    @JvmField val CharLiteral = CbToken("CharLiteral", CbTokenId.CHAR_LITERAL)
    @JvmField val RawCharLiteral = CbToken("RawCharLiteral", CbTokenId.RAW_CHAR_LITERAL, kind = "CharLiteral")
    @JvmField val DollarIntLiteral = CbToken("DollarIntLiteral", CbTokenId.DOLLAR_INT_LITERAL)

    @JvmField
    val KEYWORDS = arrayOf(
      Abstract, Adapt, Alias, And, As, Auto, Base, Break, Core, Case, Choice, Class, Constraint, Continue, Default,
      Else, Export, Extend, Final, Fn, For, Forall, Friend, Generic, If, Impl, Impls, Import, In, Interface, Let, Library,
      Like, Match, Namespace, Not, Observe, Or, Override, Package, Partial, Private, Protected, Ref, Require, Return, Returned,
      Runtime, SelfValueIdentifier, SelfTypeIdentifier, Template, Then, Type, Var, Virtual, Where, While,
      Array, Bool, Char, Const, Cpp, Eval, Expand, Extern, False, Form, Inline, MatchFirst, MustEval, Static, Str, True, TypeOf, Underscore, Unsafe, Unused, Val,
    )

    @JvmField
    val OPERATORS = arrayOf(
      GreaterGreaterEqual, LessLessEqual, AmpEqual, CaretEqual, ColonEqual, ColonExclaim, EqualEqual,
      EqualGreater, ExclaimEqual, GreaterEqual, GreaterGreater, LessEqual, LessGreater, LessLess, LessMinus,
      MinusEqual, MinusGreater, MinusMinus, PercentEqual, PipeEqual, PlusEqual, PlusPlus, SlashEqual,
      StarEqual, TildeEqual, Amp, Caret, Colon, Equal, Exclaim, Greater, Less, Minus, Percent, Pipe, Plus, Question,
      Slash, Star, Tilde, LessEqualGreater, MinusGreaterQuestion, At, Backslash,
      PeriodPeriodPeriod, ColonQuestion,
    )

    @JvmField val WHITESPACES = TokenSet.create(Whitespace, Newline)
    @JvmField val IDENTIFIERS = TokenSet.create(Identifier, RawIdentifier)
    @JvmField val STRINGS = TokenSet.create(StringLiteral, RawStringLiteral, BlockStringLiteral, RawBlockStringLiteral)
    @JvmField val CHARS = TokenSet.create(CharLiteral, RawCharLiteral)
    @JvmField val STRING_AND_CHAR_LITERALS = TokenSet.orSet(STRINGS, CHARS)
    @JvmField val COMMENTS = TokenSet.create(Comment)

    @JvmField
    val WORDS = TokenSet.orSet(
      IDENTIFIERS,
      TokenSet.create(*KEYWORDS),
      TokenSet.create(NumericTypeLiteral),
    )
  }
}


class CbTokenId {
  companion object {
    const val WHITESPACE = 1
    const val NEWLINE = 2
    const val COMMENT = 3
    const val NUMBER = 4
    const val GREATER_GREATER_EQUAL = 5
    const val LESS_LESS_EQUAL = 6
    const val AMP_EQUAL = 7
    const val CARET_EQUAL = 8
    const val COLON_EQUAL = 9
    const val COLON_EXCLAIM = 10
    const val EQUAL_EQUAL = 11
    const val EQUAL_GREATER = 12
    const val EXCLAIM_EQUAL = 13
    const val GREATER_EQUAL = 14
    const val GREATER_GREATER = 15
    const val LESS_EQUAL = 16
    const val LESS_GREATER = 17
    const val LESS_LESS = 18
    const val LESS_MINUS = 19
    const val MINUS_EQUAL = 20
    const val MINUS_GREATER = 21
    const val MINUS_MINUS = 22
    const val PERCENT_EQUAL = 23
    const val PIPE_EQUAL = 24
    const val PLUS_EQUAL = 25
    const val PLUS_PLUS = 26
    const val SLASH_EQUAL = 27
    const val STAR_EQUAL = 28
    const val TILDE_EQUAL = 29
    const val AMP = 30
    const val CARET = 31
    const val COLON = 32
    const val EQUAL = 33
    const val EXCLAIM = 34
    const val GREATER = 35
    const val LESS = 36
    const val MINUS = 37
    const val PERCENT = 38
    const val PERIOD = 39
    const val PIPE = 40
    const val PLUS = 41
    const val QUESTION = 42
    const val SLASH = 43
    const val STAR = 44
    const val TILDE = 45
    const val COMMA = 46
    const val SEMI = 47
    const val OPEN_SQUARE_BRACKET = 48
    const val CLOSE_SQUARE_BRACKET = 49
    const val OPEN_PAREN = 50
    const val CLOSE_PAREN = 51
    const val OPEN_CURLY_BRACE = 52
    const val CLOSE_CURLY_BRACE = 53
    const val IDENTIFIER = 54
    const val RAW_IDENTIFIER = 55
    const val ABSTRACT = 56
    const val ADAPT = 57
    const val ALIAS = 58
    const val AND = 59
    const val AS = 60
    const val AUTO = 61
    const val BASE = 62
    const val BREAK = 63
    const val CORE = 64
    const val CASE = 65
    const val CHOICE = 66
    const val CLASS = 67
    const val CONSTRAINT = 68
    const val CONTINUE = 69
    const val DEFAULT = 70
    const val ELSE = 72
    const val EXPORT = 73
    const val EXTEND = 74
    const val FINAL = 75
    const val FN = 76
    const val FOR = 77
    const val FORALL = 78
    const val FRIEND = 79
    const val GENERIC = 80
    const val IF = 81
    const val IMPL = 82
    const val IMPLS = 83
    const val IMPORT = 84
    const val IN = 85
    const val INTERFACE = 86
    const val LET = 87
    const val LIBRARY = 88
    const val LIKE = 89
    const val MATCH = 90
    const val NAMESPACE = 91
    const val NOT = 92
    const val OBSERVE = 93
    const val OR = 94
    const val OVERRIDE = 95
    const val PACKAGE = 96
    const val PARTIAL = 97
    const val PRIVATE = 98
    const val PROTECTED = 99
    const val REF = 100
    const val REQUIRE = 101
    const val RETURN = 102
    const val RETURNED = 103
    const val RUNTIME = 104
    const val SELF_VALUE_IDENTIFIER = 105
    const val SELF_TYPE_IDENTIFIER = 106
    const val TEMPLATE = 107
    const val THEN = 108
    const val TYPE = 109
    const val VAR = 110
    const val VIRTUAL = 111
    const val WHERE = 112
    const val WHILE = 113
    const val NUMERIC_TYPE_LITERAL = 114
    const val STRING = 115
    const val RAW_STRING = 116
    const val BLOCK_STRING = 117
    const val RAW_BLOCK_STRING = 118
    const val ARRAY = 119
    const val BOOL = 120
    const val CHAR = 121
    const val CONST = 122
    const val CPP = 123
    const val EVAL = 124
    const val EXPAND = 125
    const val EXTERN = 126
    const val FALSE = 127
    const val FORM = 128
    const val INLINE = 129
    const val MATCH_FIRST = 130
    const val MUST_EVAL = 131
    const val STATIC = 132
    const val STR = 133
    const val TRUE = 134
    const val TYPE_OF = 135
    const val UNDERSCORE = 136
    const val UNSAFE = 137
    const val UNUSED = 138
    const val VAL = 139
    const val LESS_EQUAL_GREATER = 140
    const val MINUS_GREATER_QUESTION = 141
    const val AT = 142
    const val BACKSLASH = 143
    const val CHAR_LITERAL = 144
    const val RAW_CHAR_LITERAL = 145
    const val DOLLAR_INT_LITERAL = 146
    const val PERIOD_PERIOD_PERIOD = 147
    const val COLON_QUESTION = 148
  }
}

