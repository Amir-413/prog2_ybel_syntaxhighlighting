package highlighting.presets;

import static org.junit.jupiter.api.Assertions.*;

import highlighting.core.HighlightRegion;
import highlighting.regex.Token;
import java.util.List;
import org.junit.jupiter.api.Test;

class MiniJavaTokensTest {

  private static final int JAVADOC = 0;
  private static final int BLOCK_COMMENT = 1;
  private static final int LINE_COMMENT = 2;
  private static final int STRING = 3;
  private static final int CHAR = 4;
  private static final int KEYWORD = 5;
  private static final int ANNOTATION = 6;

  private static Token token(int index) {
    return MiniJavaTokens.defaultTokens().get(index);
  }

  // --- String literals ---

  @Test
  void string_matchAtStart() {
    List<HighlightRegion> m = token(STRING).test("\"hello\" world");
    assertEquals(1, m.size());
    assertEquals(0, m.get(0).start());
    assertEquals(7, m.get(0).end());
  }

  @Test
  void string_matchInMiddle() {
    List<HighlightRegion> m = token(STRING).test("x = \"foo\" + y");
    assertEquals(1, m.size());
    assertEquals(4, m.get(0).start());
    assertEquals(9, m.get(0).end());
  }

  @Test
  void string_multipleMatches() {
    List<HighlightRegion> m = token(STRING).test("\"a\" + \"b\"");
    assertEquals(2, m.size());
  }

  @Test
  void string_noMatch() {
    assertTrue(token(STRING).test("hello world").isEmpty());
  }

  @Test
  void string_withSlashSlashInside() {
    List<HighlightRegion> m = token(STRING).test("\"// not a comment\"");
    assertEquals(1, m.size());
    assertEquals(0, m.get(0).start());
    assertEquals(18, m.get(0).end());
  }

  @Test
  void string_withBlockCommentInside() {
    List<HighlightRegion> m = token(STRING).test("\"/* not a comment */\"");
    assertEquals(1, m.size());
  }

  @Test
  void string_withEscapedQuote() {
    List<HighlightRegion> m = token(STRING).test("\"say \\\"hi\\\"\"");
    assertEquals(1, m.size());
  }

  // --- Character literals ---

  @Test
  void char_matchSingleChar() {
    List<HighlightRegion> m = token(CHAR).test("'a'");
    assertEquals(1, m.size());
    assertEquals(0, m.get(0).start());
    assertEquals(3, m.get(0).end());
  }

  @Test
  void char_matchEscapeSequence() {
    List<HighlightRegion> m = token(CHAR).test("'\\n'");
    assertEquals(1, m.size());
  }

  @Test
  void char_matchEscapedBackslash() {
    List<HighlightRegion> m = token(CHAR).test("'\\\\'");
    assertEquals(1, m.size());
  }

  @Test
  void char_noMatchForMultipleChars() {
    assertTrue(token(CHAR).test("'abc'").isEmpty());
  }

  @Test
  void char_noMatchForEmpty() {
    assertTrue(token(CHAR).test("''").isEmpty());
  }

  @Test
  void char_matchAtEnd() {
    List<HighlightRegion> m = token(CHAR).test("x = 'z'");
    assertEquals(1, m.size());
    assertEquals(4, m.get(0).start());
    assertEquals(7, m.get(0).end());
  }

  // --- Keywords ---

  @Test
  void keyword_matchPublic() {
    List<HighlightRegion> m = token(KEYWORD).test("public");
    assertEquals(1, m.size());
    assertEquals(0, m.get(0).start());
    assertEquals(6, m.get(0).end());
  }

  @Test
  void keyword_matchMultiple() {
    List<HighlightRegion> m = token(KEYWORD).test("public class Foo");
    assertEquals(2, m.size());
  }

  @Test
  void keyword_noMatchInsideIdentifier() {
    assertTrue(token(KEYWORD).test("publicKey").isEmpty());
    assertTrue(token(KEYWORD).test("myClass").isEmpty());
    assertTrue(token(KEYWORD).test("nullable").isEmpty());
  }

  @Test
  void keyword_allSupportedKeywords() {
    String text = "package import class public private final return null new";
    List<HighlightRegion> m = token(KEYWORD).test(text);
    assertEquals(9, m.size());
  }

  @Test
  void keyword_matchesKeywordInsideComment_rawToken() {
    // The raw keyword token matches anywhere; conflict resolution handles comments
    List<HighlightRegion> m = token(KEYWORD).test("// public");
    assertEquals(1, m.size());
  }

  // --- Annotations ---

  @Test
  void annotation_matchOverride() {
    List<HighlightRegion> m = token(ANNOTATION).test("@Override");
    assertEquals(1, m.size());
    assertEquals(0, m.get(0).start());
    assertEquals(9, m.get(0).end());
  }

  @Test
  void annotation_matchWithHyphen() {
    List<HighlightRegion> m = token(ANNOTATION).test("@Over-ride");
    assertEquals(1, m.size());
    assertEquals(0, m.get(0).start());
    assertEquals(10, m.get(0).end());
  }

  @Test
  void annotation_matchAtLineStart() {
    List<HighlightRegion> m = token(ANNOTATION).test("@SuppressWarnings\npublic void foo()");
    assertFalse(m.isEmpty());
    assertEquals(0, m.get(0).start());
  }

  @Test
  void annotation_matchWithLeadingWhitespace() {
    List<HighlightRegion> m = token(ANNOTATION).test("  @Deprecated");
    assertEquals(1, m.size());
    assertEquals(2, m.get(0).start());
    assertEquals(13, m.get(0).end());
  }

  @Test
  void annotation_noMatchBareAt() {
    // '@' alone should not match because we require at least one letter after
    assertTrue(token(ANNOTATION).test("@ space").isEmpty());
  }

  // --- Line comments ---

  @Test
  void lineComment_matchSimple() {
    List<HighlightRegion> m = token(LINE_COMMENT).test("// this is a comment");
    assertEquals(1, m.size());
    assertEquals(0, m.get(0).start());
    assertEquals(20, m.get(0).end());
  }

  @Test
  void lineComment_stopsAtNewline() {
    List<HighlightRegion> m = token(LINE_COMMENT).test("// comment\nnext line");
    assertEquals(1, m.size());
    assertEquals(10, m.get(0).end());
  }

  @Test
  void lineComment_multipleLines() {
    List<HighlightRegion> m = token(LINE_COMMENT).test("// one\n// two");
    assertEquals(2, m.size());
  }

  @Test
  void lineComment_noMatchForBlockComment() {
    assertTrue(token(LINE_COMMENT).test("/* not a line comment */").isEmpty());
  }

  @Test
  void lineComment_withKeywordInside() {
    List<HighlightRegion> m = token(LINE_COMMENT).test("// public class");
    assertEquals(1, m.size());
    assertEquals(0, m.get(0).start());
    assertEquals(15, m.get(0).end());
  }

  // --- Block comments ---

  @Test
  void blockComment_matchSimple() {
    List<HighlightRegion> m = token(BLOCK_COMMENT).test("/* block */");
    assertEquals(1, m.size());
    assertEquals(0, m.get(0).start());
    assertEquals(11, m.get(0).end());
  }

  @Test
  void blockComment_matchMultiline() {
    List<HighlightRegion> m = token(BLOCK_COMMENT).test("/*\nline1\nline2\n*/");
    assertEquals(1, m.size());
  }

  @Test
  void blockComment_noMatchForLineComment() {
    assertTrue(token(BLOCK_COMMENT).test("// not a block").isEmpty());
  }

  // --- Javadoc comments ---

  @Test
  void javadoc_matchSimple() {
    List<HighlightRegion> m = token(JAVADOC).test("/** javadoc */");
    assertEquals(1, m.size());
    assertEquals(0, m.get(0).start());
    assertEquals(14, m.get(0).end());
  }

  @Test
  void javadoc_matchMultiline() {
    List<HighlightRegion> m = token(JAVADOC).test("/**\n * @param x\n */");
    assertEquals(1, m.size());
  }

  @Test
  void javadoc_noMatchForBlockComment() {
    assertTrue(token(JAVADOC).test("/* not javadoc */").isEmpty());
  }

  @Test
  void javadoc_noMatchForLineComment() {
    assertTrue(token(JAVADOC).test("// not javadoc").isEmpty());
  }
}
