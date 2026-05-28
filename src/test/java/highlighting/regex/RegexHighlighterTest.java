package highlighting.regex;

import static org.junit.jupiter.api.Assertions.*;

import highlighting.core.HighlightRegion;
import highlighting.presets.MiniJavaColours;
import java.awt.Color;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RegexHighlighterTest {

  private RegexHighlighter highlighter;

  @BeforeEach
  void setUp() {
    highlighter = new RegexHighlighter();
  }

  // --- Basic cases ---

  @Test
  void emptyText_returnsEmpty() {
    assertTrue(highlighter.computeRegions("").isEmpty());
  }

  @Test
  void textWithNoMatches_returnsEmpty() {
    assertTrue(highlighter.computeRegions("foo bar baz").isEmpty());
  }

  @Test
  void singleKeyword_highlighted() {
    List<HighlightRegion> r = highlighter.computeRegions("public");
    assertEquals(1, r.size());
    assertEquals(0, r.get(0).start());
    assertEquals(6, r.get(0).end());
    assertEquals(MiniJavaColours.KEYWORD_COLOUR, r.get(0).colour());
  }

  @Test
  void singleString_highlighted() {
    List<HighlightRegion> r = highlighter.computeRegions("\"hello\"");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.STRING_LITERAL_COLOUR, r.get(0).colour());
  }

  // --- Conflict resolution: overlapping regions ---

  @Test
  void keywordInsideLineComment_commentWins() {
    List<HighlightRegion> r = highlighter.computeRegions("// public class");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.LINE_COMMENT_COLOUR, r.get(0).colour());
    assertEquals(0, r.get(0).start());
  }

  @Test
  void keywordInsideBlockComment_commentWins() {
    List<HighlightRegion> r = highlighter.computeRegions("/* public */");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.BLOCK_COMMENT_COLOUR, r.get(0).colour());
  }

  @Test
  void javadocOverBlockComment_javadocWins() {
    List<HighlightRegion> r = highlighter.computeRegions("/** javadoc */");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.JAVADOC_COMMENT_COLOUR, r.get(0).colour());
  }

  @Test
  void keywordInsideString_stringWins() {
    List<HighlightRegion> r = highlighter.computeRegions("\"public\"");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.STRING_LITERAL_COLOUR, r.get(0).colour());
  }

  // --- Adjacent regions (no overlap) ---

  @Test
  void adjacentStrings_bothKept() {
    List<HighlightRegion> r = highlighter.computeRegions("\"foo\" \"bar\"");
    assertEquals(2, r.size());
    assertEquals(0, r.get(0).start());
    assertEquals(5, r.get(0).end());
    assertEquals(6, r.get(1).start());
    assertEquals(11, r.get(1).end());
  }

  @Test
  void keywordThenString_bothKept() {
    List<HighlightRegion> r = highlighter.computeRegions("return \"value\"");
    assertEquals(2, r.size());
    assertEquals(MiniJavaColours.KEYWORD_COLOUR, r.get(0).colour());
    assertEquals(MiniJavaColours.STRING_LITERAL_COLOUR, r.get(1).colour());
  }

  @Test
  void multipleKeywords_allHighlighted() {
    List<HighlightRegion> r = highlighter.computeRegions("public class Foo");
    assertEquals(2, r.size());
  }

  // --- resolveConflicts directly ---

  @Test
  void resolveConflicts_overlapping_firstWins() {
    HighlightRegion r1 = new HighlightRegion(0, 10, Color.RED);
    HighlightRegion r2 = new HighlightRegion(5, 15, Color.BLUE);
    List<HighlightRegion> result = highlighter.resolveConflicts(List.of(r1, r2));
    assertEquals(1, result.size());
    assertEquals(r1, result.get(0));
  }

  @Test
  void resolveConflicts_nonOverlapping_allKept() {
    HighlightRegion r1 = new HighlightRegion(0, 5, Color.RED);
    HighlightRegion r2 = new HighlightRegion(5, 10, Color.BLUE);
    List<HighlightRegion> result = highlighter.resolveConflicts(List.of(r1, r2));
    assertEquals(2, result.size());
  }

  @Test
  void resolveConflicts_sameStart_firstWins() {
    // normalize already puts longer region first; first in list wins
    HighlightRegion r1 = new HighlightRegion(0, 10, Color.RED);
    HighlightRegion r2 = new HighlightRegion(0, 5, Color.BLUE);
    List<HighlightRegion> result = highlighter.resolveConflicts(List.of(r1, r2));
    assertEquals(1, result.size());
    assertEquals(r1, result.get(0));
  }

  @Test
  void resolveConflicts_emptyInput_returnsEmpty() {
    assertTrue(highlighter.resolveConflicts(List.of()).isEmpty());
  }

  @Test
  void resolveConflicts_singleRegion_returned() {
    HighlightRegion r = new HighlightRegion(3, 7, Color.GREEN);
    List<HighlightRegion> result = highlighter.resolveConflicts(List.of(r));
    assertEquals(1, result.size());
    assertEquals(r, result.get(0));
  }

  // --- Full pipeline (collectMatches + normalize + resolveConflicts) ---

  @Test
  void lineCommentWithBlockCommentTextInside_commentWins() {
    // "// /* not block */" should be a single line comment
    List<HighlightRegion> r = highlighter.computeRegions("// /* not block */");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.LINE_COMMENT_COLOUR, r.get(0).colour());
  }

  @Test
  void annotation_highlighted() {
    List<HighlightRegion> r = highlighter.computeRegions("@Override");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.ANNOTATION_COLOUR, r.get(0).colour());
  }

  @Test
  void charLiteral_highlighted() {
    List<HighlightRegion> r = highlighter.computeRegions("'a'");
    assertEquals(1, r.size());
    assertEquals(MiniJavaColours.CHAR_LITERAL_COLOUR, r.get(0).colour());
  }
}
