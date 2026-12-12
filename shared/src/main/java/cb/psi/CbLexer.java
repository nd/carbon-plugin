package cb.psi;

import com.intellij.lexer.LexerBase;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class CbLexer extends LexerBase {

  private static final boolean[] validBin = new boolean[256];
  private static final boolean[] validDec = new boolean[256];
  private static final boolean[] validHex = new boolean[256];
  private static final boolean[] validWordStart = new boolean[256];
  private static final boolean[] validWordMiddle = new boolean[256];

  private static final long initialHash = -3750763034362895579L;
  public static final long KEYWORD_HASH_MUL = 392095L;
  public static final int KEYWORD_HASH_SHIFT = 14;
  private static final long[] keywordHashes = new long[256];
  private static final CbToken[] keywords = new CbToken[256];

  static {
    validBin['_'] = true;
    validDec['_'] = true;
    validHex['_'] = true;
    validWordStart['_'] = true;
    validWordMiddle['_'] = true;

    for (int i = '0'; i <= '1'; i++) {
      validBin[i] = true;
    }

    for (int i = '0'; i <= '9'; i++) {
      validDec[i] = true;
      validHex[i] = true;
      validWordMiddle[i] = true;
    }

    for (int i = 'A'; i <= 'F'; i++) {
      validHex[i] = true;
    }

    for (int i = 'a'; i <= 'z'; i++) {
      validWordStart[i] = true;
      validWordMiddle[i] = true;
    }
    for (int i = 'A'; i <= 'Z'; i++) {
      validWordStart[i] = true;
      validWordMiddle[i] = true;
    }

    for (CbToken keyword : CbToken.KEYWORDS) {
      hashKeyword(keyword);
    }
  }


  private CharSequence myBuffer;
  private int myOffset;
  private int myEndOffset;
  private int myState;

  private IElementType myToken;
  private int myTokenStart;
  private int myTokenEnd;


  @Override
  public void start(@NotNull CharSequence buffer, int startOffset, int endOffset, int initialState) {
    myBuffer = buffer;
    myOffset = startOffset;
    myEndOffset = endOffset;
    myState = initialState;
    advance();
  }

  @Override
  public void advance() {
    if (myOffset >= myEndOffset) {
      myToken = null;
      myTokenStart = myEndOffset;
      myTokenEnd = myEndOffset;
      return;
    }
    char c = myBuffer.charAt(myOffset);
    switch (c) {
      case '0', '1', '2', '3', '4', '5', '6', '7', '8', '9' -> readNumber();
      case ' ', '\t' -> readWhitespace();
      case '\n' -> readToken(CbToken.Newline);
      case '/' -> readCommentOrSlash();
      case '.' -> readPeriod();
      case '(' -> readToken(CbToken.OpenParen);
      case ')' -> readToken(CbToken.CloseParen);
      case '[' -> readToken(CbToken.OpenSquareBracket);
      case ']' -> readToken(CbToken.CloseSquareBracket);
      case '{' -> readToken(CbToken.OpenCurlyBrace);
      case '}' -> readToken(CbToken.CloseCurlyBrace);
      case ';' -> readToken(CbToken.Semi);
      case ',' -> readToken(CbToken.Comma);
      case '?' -> readToken(CbToken.Question);
      case '@' -> readToken(CbToken.At);
      case '\\' -> readToken(CbToken.Backslash);
      case '$' -> readDollarIntLiteral();
      case '%' -> readTokenEq(CbToken.Percent, CbToken.PercentEqual);
      case '&' -> readTokenEq(CbToken.Amp, CbToken.AmpEqual);
      case '^' -> readTokenEq(CbToken.Caret, CbToken.CaretEqual);
      case '*' -> readTokenEq(CbToken.Star, CbToken.StarEqual);
      case '~' -> readTokenEq(CbToken.Tilde, CbToken.TildeEqual);
      case '|' -> readTokenEq(CbToken.Pipe, CbToken.PipeEqual);
      case '!' -> readTokenEq(CbToken.Exclaim, CbToken.ExclaimEqual);
      case '+' -> readTokenEq(CbToken.Plus, CbToken.PlusEqual, '+', CbToken.PlusPlus);
      case ':' -> readColon();
      case '=' -> readTokenEq(CbToken.Equal, CbToken.EqualEqual, '>', CbToken.EqualGreater);
      case '-' -> readMinus();
      case '>' -> readGreater();
      case '<' -> readLess();
      case '"' -> readString(myOffset, 0);
      case '#' -> readRawString();
      case '\''-> readSingleQuoted(myOffset, 0);
      default -> {
        if (!readWord()) {
          readToken(TokenType.BAD_CHARACTER);
        }
      }
    }
  }

  /**
   * When a numeric literal immediately follows a `.` or `->` token, with no intervening whitespace, a
   * real literal is never formed: `t.0.1` is `t . 0 . 1`. Carbon: Lexer::CanFormRealLiteral.
   * <p>
   * Carbon checks the previous token's kind. Here the characters before the literal are checked, as
   * the lexer keeps no state across tokens: a `.` which isn't the end of a `...`, or `->`.
   */
  private boolean canFormRealLiteral() {
    int start = myTokenStart;
    if (start < 1) {
      return true;
    }
    char prev = myBuffer.charAt(start - 1);
    char prev2 = start >= 2 ? myBuffer.charAt(start - 2) : 0;
    if (prev == '.') {
      return prev2 == '.';
    }
    return !(prev == '>' && prev2 == '-');
  }

  private void readNumber() {
    myTokenStart = myOffset;
    myToken = CbToken.Number;
    char c = myBuffer.charAt(myOffset++);
    boolean[] valid;
    char exponent = 0;
    boolean allowReal = canFormRealLiteral();
    char base = c == '0' && myOffset < myEndOffset ? myBuffer.charAt(myOffset) : 0;
    if (base == 'b') {
      valid = validBin;
      allowReal = false;
      myOffset++;
    } else if (base == 'x') {
      valid = validHex;
      exponent = 'p';
      myOffset++;
    } else {
      // Decimal, including a literal starting with `0`, such as `0` or `0.5`.
      valid = validDec;
      exponent = 'e';
    }

    while (myOffset < myEndOffset) {
      c = myBuffer.charAt(myOffset);
      if (isValid(valid, c)) {
        myOffset++;
      } else {
        break;
      }
    }

    if (allowReal && myOffset + 1 < myEndOffset) {
      c = myBuffer.charAt(myOffset);
      if (c == '.' && isValid(valid, myBuffer.charAt(myOffset + 1))) {
        myOffset += 2;
        while (myOffset < myEndOffset) {
          c = myBuffer.charAt(myOffset);
          if (isValid(valid, c)) {
            myOffset++;
          } else {
            break;
          }
        }

        if (myOffset + 1 < myEndOffset && myBuffer.charAt(myOffset) == exponent) {
          myOffset++;
          c = myBuffer.charAt(myOffset);
          if (c == '+' || c == '-') {
            myOffset++;
          }
          valid = validDec;
          while (myOffset < myEndOffset) {
            c = myBuffer.charAt(myOffset);
            if (isValid(valid, c)) {
              myOffset++;
            } else {
              break;
            }
          }
        }
      }
    }
    myTokenEnd = myOffset;
  }

  private static boolean isValid(boolean[] validArray, char c) {
    return c < validArray.length && validArray[c];
  }

  private void readWhitespace() {
    myToken = CbToken.Whitespace;
    myTokenStart = myOffset;
    myOffset++;
    while (myOffset < myEndOffset) {
      char c = myBuffer.charAt(myOffset);
      if (c == ' ' || c == '\t') {
        myOffset++;
      } else {
        break;
      }
    }
    myTokenEnd = myOffset;
  }

  private void readCommentOrSlash() {
    myTokenStart = myOffset;
    if (myOffset + 1 < myEndOffset && myBuffer.charAt(myOffset + 1) == '/') {
      myToken = CbToken.Comment;
      myOffset += 2;
      while (myOffset < myEndOffset && myBuffer.charAt(myOffset) != '\n') {
        myOffset++;
      }
      myTokenEnd = myOffset;
    } else {
      readTokenEq(CbToken.Slash, CbToken.SlashEqual);
    }
  }

  private void readToken(@NotNull IElementType token) {
    myToken = token;
    myTokenStart = myOffset;
    myOffset++;
    myTokenEnd = myOffset;
  }

  private void readTokenEq(@NotNull CbToken token0, @NotNull CbToken token1) {
    myTokenStart = myOffset;
    myToken = token0;
    int length = 1;
    if (myOffset + 1 < myEndOffset && myBuffer.charAt(myOffset + 1) == '=') {
      myToken = token1;
      length = 2;
    }
    myOffset += length;
    myTokenEnd = myOffset;
  }

  private void readTokenEq(
          @NotNull CbToken token1,
          @NotNull CbToken tokenEq,
          char next, @NotNull CbToken token2) {
    myTokenStart = myOffset;
    myToken = token1;
    int length = 1;
    if (myOffset + 1 < myEndOffset) {
      char c = myBuffer.charAt(myOffset + 1);
      if (c == '=') {
        myToken = tokenEq;
        length = 2;
      } else if (c == next) {
        myToken = token2;
        length = 2;
      }
    }
    myOffset += length;
    myTokenEnd = myOffset;
  }

  private void readPeriod() {
    // .
    // ...
    myTokenStart = myOffset;
    myToken = CbToken.Period;
    int length = 1;
    if (myOffset + 2 < myEndOffset && myBuffer.charAt(myOffset + 1) == '.' && myBuffer.charAt(myOffset + 2) == '.') {
      myToken = CbToken.PeriodPeriodPeriod;
      length = 3;
    }
    myOffset += length;
    myTokenEnd = myOffset;
  }

  private void readColon() {
    // :
    // :=
    // :?
    myTokenStart = myOffset;
    myToken = CbToken.Colon;
    int length = 1;
    if (myOffset + 1 < myEndOffset) {
      char c = myBuffer.charAt(myOffset + 1);
      if (c == '=') {
        myToken = CbToken.ColonEqual;
        length = 2;
      } else if (c == '?') {
        myToken = CbToken.ColonQuestion;
        length = 2;
      }
    }
    myOffset += length;
    myTokenEnd = myOffset;
  }

  private void readMinus() {
    myTokenStart = myOffset;
    myToken = CbToken.Minus;
    int length = 1;
    if (myOffset + 1 < myEndOffset) {
      char c = myBuffer.charAt(myOffset + 1);
      if (c == '-') {
        myToken = CbToken.MinusMinus;
        length = 2;
      } else if (c == '>') {
        myToken = CbToken.MinusGreater;
        length = 2;
        if (myOffset + 2 < myEndOffset && myBuffer.charAt(myOffset + 2) == '?') {
          myToken = CbToken.MinusGreaterQuestion;
          length = 3;
        }
      } else if (c == '=') {
        myToken = CbToken.MinusEqual;
        length = 2;
      }
    }
    myOffset += length;
    myTokenEnd = myOffset;
  }

  private void readGreater() {
    // >
    // >=
    // >>
    // >>=
    myTokenStart = myOffset;
    myToken = CbToken.Greater;
    int length = 1;
    if (myOffset + 1 < myEndOffset) {
      char c = myBuffer.charAt(myOffset + 1);
      if (c == '=') {
        myToken = CbToken.GreaterEqual;
        length = 2;
      } else if (c == '>') {
        myToken = CbToken.GreaterGreater;
        length = 2;
        if (myOffset + 2 < myEndOffset && myBuffer.charAt(myOffset + 2) == '=') {
          myToken = CbToken.GreaterGreaterEqual;
          length = 3;
        }
      }
    }
    myOffset += length;
    myTokenEnd = myOffset;
  }

  private void readLess() {
    // <
    // <=
    // <=>
    // <>
    // <-
    // <<
    // <<=
    myTokenStart = myOffset;
    myToken = CbToken.Less;
    int length = 1;
    if (myOffset + 1 < myEndOffset) {
      char c = myBuffer.charAt(myOffset + 1);
      if (c == '=') {
        myToken = CbToken.LessEqual;
        length = 2;
        if (myOffset + 2 < myEndOffset && myBuffer.charAt(myOffset + 2) == '>') {
          myToken = CbToken.LessEqualGreater;
          length = 3;
        }
      } else if (c == '>') {
        myToken = CbToken.LessGreater;
        length = 2;
      } else if (c == '-') {
        myToken = CbToken.LessMinus;
        length = 2;
      } else if (c == '<') {
        myToken = CbToken.LessLess;
        length = 2;
        if (myOffset + 2 < myEndOffset && myBuffer.charAt(myOffset + 2) == '=') {
          myToken = CbToken.LessLessEqual;
          length = 3;
        }
      }
    }
    myOffset += length;
    myTokenEnd = myOffset;
  }

  private boolean readWord() {
    char c = myBuffer.charAt(myOffset);
    if (!isValid(validWordStart, c)) {
      return false;
    }
    myTokenStart = myOffset;
    myOffset++;
    long hash = hashChar(initialHash, c);
    boolean potentialNumericTypeLiteral = c == 'i' || c == 'u' || c == 'f';
    boolean raw = c == 'r' && myOffset < myEndOffset && myBuffer.charAt(myOffset) == '#';
    if (raw) {
      myOffset++;
    }
    while (myOffset < myEndOffset) {
      c = myBuffer.charAt(myOffset);
      if (!isValid(validWordMiddle, c)) {
        break;
      }
      hash = hashChar(hash, c);
      potentialNumericTypeLiteral &= isValid(validDec, c);
      myOffset++;
    }
    myToken = potentialNumericTypeLiteral ? getNumericTypeLiteral(myTokenStart, myOffset) : null;
    if (myToken == null) {
      myToken = getKeyword(hash, myTokenStart, myOffset);
    }
    if (myToken == null) {
      myToken = raw ? CbToken.RawIdentifier : CbToken.Identifier;
    }
    myTokenEnd = myOffset;
    return true;
  }

  // should be called if the token matches [iuf][0-9]*
  private @Nullable CbToken getNumericTypeLiteral(int tokenStart, int tokenEnd) {
    if (tokenStart + 1 == tokenEnd) {
      // no digits after [iuf]
      return null;
    }
    if (myBuffer.charAt(tokenStart + 1) == '0') {
      return null;
    }
    int n = 0;
    for (int i = tokenStart + 1; i < tokenEnd; i++) {
      n = n * 10 + (myBuffer.charAt(i) - '0');
      if (n < 0) {
        return null;
      }
    }
    return Integer.bitCount(n) == 1 && (n & 0b111) == 0 ? CbToken.NumericTypeLiteral : null;
  }


  private void readString(int startOffset, int openingHashCount) {
    readSingleLineQuoted(startOffset, openingHashCount, '"', CbToken.StringLiteral, CbToken.RawStringLiteral);
  }

  private void readSingleLineQuoted(
          int startOffset, int openingHashCount, char quote,
          @NotNull CbToken plainToken, @NotNull CbToken rawToken) {
    assert(myBuffer.charAt(myOffset) == quote);

    myTokenStart = startOffset;
    myOffset++;
    boolean escape = false;
    while (myOffset < myEndOffset) {
      char c = myBuffer.charAt(myOffset);
      if (c == '\n') {
        break;
      }
      if (escape) {
        escape = false;
      }
      else {
        if (c == quote) {
          if (readHashes(myOffset + 1, openingHashCount)) {
            myOffset = myOffset + 1 + openingHashCount;
            break;
          }
        }
        if (c == '\\') {
          if (readHashes(myOffset + 1, openingHashCount)) {
            myOffset = myOffset + openingHashCount; // +1 in the end of the loop
            escape = true;
          }
        }
      }
      myOffset++;
    }
    myToken = openingHashCount > 0 ? rawToken : plainToken;
    myTokenEnd = myOffset;
  }

  private void readSingleQuoted(int startOffset, int openingHashCount) {
    // ''' starts a block string, '' is an invalid block string introducer
    // (char literals are never empty), anything else is a char literal.
    if (myOffset + 1 < myEndOffset && myBuffer.charAt(myOffset + 1) == '\'') {
      readBlockString(startOffset, openingHashCount);
    } else {
      readSingleLineQuoted(startOffset, openingHashCount, '\'', CbToken.CharLiteral, CbToken.RawCharLiteral);
    }
  }

  private void readDollarIntLiteral() {
    // $[1-9][0-9]* or $0; other words starting with $ are errors.
    myTokenStart = myOffset;
    myOffset++;
    while (myOffset < myEndOffset && isValid(validWordMiddle, myBuffer.charAt(myOffset))) {
      myOffset++;
    }
    int length = myOffset - myTokenStart;
    boolean valid = length >= 2 && (length == 2 || myBuffer.charAt(myTokenStart + 1) != '0');
    for (int i = myTokenStart + 1; valid && i < myOffset; i++) {
      valid = isValid(validDec, myBuffer.charAt(i)) && myBuffer.charAt(i) != '_';
    }
    myToken = valid ? CbToken.DollarIntLiteral : TokenType.BAD_CHARACTER;
    myTokenEnd = myOffset;
  }


  private void readRawString() {
    int tokenStart = myOffset;
    do {
      myOffset++;
    } while (myOffset < myEndOffset && myBuffer.charAt(myOffset) == '#');
    final int openingHashCount = myOffset - tokenStart;

    if (myOffset == myEndOffset || myBuffer.charAt(myOffset) != '"' && myBuffer.charAt(myOffset) != '\'') {
      // wrong raw string
      myTokenStart = tokenStart;
      myToken = CbToken.RawStringLiteral;
      myTokenEnd = myOffset;
      return;
    }

    if (myBuffer.charAt(myOffset) == '\'') {
      readSingleQuoted(tokenStart, openingHashCount);
    } else {
      readString(tokenStart, openingHashCount);
    }
  }


  private boolean readHashes(int offset, int hashCount) {
    int i = 0;
    while (offset < myEndOffset && i < hashCount) {
      if (myBuffer.charAt(offset) != '#') {
        return false;
      }
      offset++;
      i++;
    }
    return true;
  }


  private void readBlockString(int startOffset, int openingHashCount) {
    // startOffset != myOffset in case of raw block strings
    assert(myBuffer.charAt(myOffset) == '\'');

    myTokenStart = startOffset;
    myToken = openingHashCount > 0 ? CbToken.RawBlockStringLiteral : CbToken.BlockStringLiteral;
    myOffset++;

    if (myOffset == myEndOffset || myBuffer.charAt(myOffset) != '\'') {
      // '[^']
      myTokenEnd = myOffset;
      return;
    }
    myOffset++;

    if (myOffset == myEndOffset || myBuffer.charAt(myOffset) != '\'') {
      // ''[^']
      myTokenEnd = myOffset;
      return;
    }
    myOffset++;

    boolean escape = false;
    while (myOffset < myEndOffset) {
      char c = myBuffer.charAt(myOffset);
      if (escape) {
        escape = false;
      }
      else {
        if (c == '\'' && readTwoQuotes()) {
          if (readHashes(myOffset + 3, openingHashCount)) {
            myOffset = myOffset + 3 + openingHashCount;
            break;
          }
        }
        if (c == '\\') {
          if (readHashes(myOffset + 1, openingHashCount)) {
            myOffset = myOffset + openingHashCount; // + 1 in the end of the loop
            escape = true;
          }
        }
      }
      myOffset++;
    }
    myTokenEnd = myOffset;
  }


  private boolean readTwoQuotes() {
    return myOffset + 2 < myEndOffset &&
            myBuffer.charAt(myOffset + 1) == '\'' &&
            myBuffer.charAt(myOffset + 2) == '\'';
  }

  @Override
  public @Nullable IElementType getTokenType() {
    return myToken;
  }

  @Override
  public int getTokenStart() {
    return myTokenStart;
  }

  @Override
  public int getTokenEnd() {
    return myTokenEnd;
  }

  @Override
  public @NotNull CharSequence getBufferSequence() {
    return myBuffer;
  }

  @Override
  public int getBufferEnd() {
    return myEndOffset;
  }

  @Override
  public int getState() {
    return myState;
  }


  private static int getKeywordIndex(long hash) {
    // This happens to produce a unique index for all keywords.
    // If keywords are changed this needs to be updated (hashKeyword will throw,
    // CbLexerTest._testFindKeywordHash searches for new parameters).
    return (int) ((hash >> KEYWORD_HASH_SHIFT) & 0xff);
  }

  private static long hashChar(long hash, char c) {
    long result = hash ^ c;
    result *= KEYWORD_HASH_MUL;
    return result;
  }

  private static long hashString(String s) {
    long result = initialHash;
    for (int i = 0; i < s.length(); i++) {
      result = hashChar(result, s.charAt(i));
    }
    return result;
  }

  private static void hashKeyword(CbToken keyword) {
    long hash = hashString(keyword.getSpelling());
    int index = getKeywordIndex(hash);
    if (keywordHashes[index] != 0 || keywords[index] != null) {
      throw new IllegalStateException("Hash doesn't produce unique index for all keywords");
    }
    keywordHashes[index] = hash;
    keywords[index] = keyword;
  }

  private @Nullable CbToken getKeyword(long hash, int startOffset, int endOffset) {
    int index = getKeywordIndex(hash);
    if (keywordHashes[index] != hash) {
      return null;
    }
    CbToken keyword = keywords[index];
    if (keyword == null) {
      return null;
    }
    int length = endOffset - startOffset;
    String keywordString = keyword.getSpelling();
    if (keywordString.length() != length) {
      return null;
    }
    for (int i = 0; i < length; i++) {
      if (keywordString.charAt(i) != myBuffer.charAt(startOffset + i)) {
        return null;
      }
    }
    return keyword;
  }
}
