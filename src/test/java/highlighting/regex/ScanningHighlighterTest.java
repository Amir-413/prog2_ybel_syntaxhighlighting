package highlighting.regex;

import static org.junit.jupiter.api.Assertions.*;

import highlighting.core.HighlightRegion;
import highlighting.presets.MiniJavaColours;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ScanningHighlighterTest {

  private ScanningHighlighter highlighter;

  @BeforeEach
  void setUp() {
    highlighter = new ScanningHighlighter();
  }

  // --- Basic cases ---

  @Test
  void emptyText_returnsEmpty() {
    assertTrue(highlighter.computeRegions("").isEmpty());
  }

  @Test
  void textWithNoMatches_returnsEmpty() {
    // Plain identifiers have no matching token; scanner advances without blocking
    assertTrue(highlighter.computeRegions("foo bar baz").isEmpty());
  }

  @Test
  void singleKeyword_highlighted() {
    List<HighlightRegion> r = highlighter.computeRegions("public");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.KEYWORD_COLOUR, r.get(0).colour());
    assertEquals(0, r.get(0).start());
    assertEquals(6, r.get(0).end());
  }

  @Test
  void singleString_highlighted() {
    List<HighlightRegion> r = highlighter.computeRegions("\"hello\"");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.STRING_LITERAL_COLOUR, r.get(0).colour());
  }

  // --- Longest match wins ---

  @Test
  void longestMatch_javadocOverBlockComment() {
    // "/** x */" starts with "/*" (block) AND "/**" (javadoc); javadoc is same length here
    // but javadoc token appears first in list → javadoc wins on tie
    List<HighlightRegion> r = highlighter.computeRegions("/** x */");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.JAVADOC_COMMENT_COLOUR, r.get(0).colour());
  }

  @Test
  void longestMatch_blockCommentLongerThanLineComment() {
    // At position 0: "/* ... */" is longer than "// ..." (line comment won't even match here)
    List<HighlightRegion> r = highlighter.computeRegions("/* block */");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.BLOCK_COMMENT_COLOUR, r.get(0).colour());
    assertEquals(0, r.get(0).start());
    assertEquals(11, r.get(0).end());
  }

  // --- Comment precedence ---

  @Test
  void keywordInsideLineComment_commentWins() {
    // Scanner starts at 0, line comment matches "// public" entirely → one region
    List<HighlightRegion> r = highlighter.computeRegions("// public");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.LINE_COMMENT_COLOUR, r.get(0).colour());
  }

  @Test
  void keywordInsideBlockComment_commentWins() {
    List<HighlightRegion> r = highlighter.computeRegions("/* public */");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.BLOCK_COMMENT_COLOUR, r.get(0).colour());
  }

  // --- No match: index advances by one ---

  @Test
  void noTokenAtPosition_indexAdvances_nextMatchFound() {
    // "x public" — 'x' has no token, index advances 1; space has no token, advances again;
    // then 'public' matches
    List<HighlightRegion> r = highlighter.computeRegions("x public");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.KEYWORD_COLOUR, r.get(0).colour());
    assertEquals(2, r.get(0).start());
    assertEquals(8, r.get(0).end());
  }

  @Test
  void mixedTokensAndNonTokens_correctRegionsCollected() {
    // "public \"hello\"" — keyword, spaces (no match), string
    List<HighlightRegion> r = highlighter.computeRegions("public \"hello\"");
    assertEquals(2, r.size());
    assertEquals(MiniJavaColours.KEYWORD_COLOUR, r.get(0).colour());
    assertEquals(MiniJavaColours.STRING_LITERAL_COLOUR, r.get(1).colour());
    assertTrue(r.get(0).end() <= r.get(1).start());
  }

  // --- normalize is identity ---

  @Test
  void normalize_returnsExactSameList() {
    HighlightRegion r1 = new HighlightRegion(0, 5, MiniJavaColours.KEYWORD_COLOUR);
    HighlightRegion r2 = new HighlightRegion(10, 15, MiniJavaColours.STRING_LITERAL_COLOUR);
    List<HighlightRegion> input = List.of(r1, r2);
    assertSame(input, highlighter.normalize(input));
  }

  @Test
  void normalize_emptyList_returnsEmpty() {
    List<HighlightRegion> result = highlighter.normalize(List.of());
    assertTrue(result.isEmpty());
  }

  // --- Output is sorted and non-overlapping ---

  @Test
  void output_isSortedByStart() {
    List<HighlightRegion> r = highlighter.computeRegions("return \"x\" null");
    for (int i = 0; i < r.size() - 1; i++) {
      assertTrue(r.get(i).start() < r.get(i + 1).start());
    }
  }

  @Test
  void output_isNonOverlapping() {
    List<HighlightRegion> r = highlighter.computeRegions("public class Foo { return null; }");
    for (int i = 0; i < r.size() - 1; i++) {
      assertTrue(r.get(i).end() <= r.get(i + 1).start(), "Regions must not overlap");
    }
  }

  @Test
  void output_onlyValidRegions() {
    List<HighlightRegion> r = highlighter.computeRegions("import java.util.List;");
    for (HighlightRegion region : r) {
      assertTrue(region.start() < region.end(), "Region must have positive length");
    }
  }

  // --- Annotation ---

  @Test
  void annotation_highlighted() {
    List<HighlightRegion> r = highlighter.computeRegions("@Override");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.ANNOTATION_COLOUR, r.get(0).colour());
  }

  // --- Tie-break: earlier token in list wins ---

  @Test
  void tieBreak_javadocBeforeBlockCommentInList() {
    // Both javadoc and block comment patterns match "/** */" with same length;
    // javadoc is earlier in list → must win
    List<HighlightRegion> r = highlighter.computeRegions("/** */");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.JAVADOC_COMMENT_COLOUR, r.get(0).colour());
  }
}
