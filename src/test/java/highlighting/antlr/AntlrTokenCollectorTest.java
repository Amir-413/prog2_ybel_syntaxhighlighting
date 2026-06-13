package highlighting.antlr;

import static highlighting.presets.MiniJavaColours.ANNOTATION_COLOUR;
import static highlighting.presets.MiniJavaColours.CHAR_LITERAL_COLOUR;
import static highlighting.presets.MiniJavaColours.KEYWORD_COLOUR;
import static highlighting.presets.MiniJavaColours.LINE_COMMENT_COLOUR;
import static highlighting.presets.MiniJavaColours.STRING_LITERAL_COLOUR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import highlighting.core.HighlightRegion;
import java.awt.Color;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests for the token-based syntax highlighter (task 1.1). */
class AntlrTokenCollectorTest {

  private record Span(String text, Color colour) {}

  private static List<Span> spans(String src) {
    List<HighlightRegion> regions = new AntlrTokenCollector().computeRegions(src);
    return regions.stream()
        .map(r -> new Span(src.substring(r.start(), r.end()), r.colour()))
        .toList();
  }

  @Test
  void highlightsKeywordsLiteralsCommentsAndAnnotations() {
    String src =
        "@Override\npublic class A {\n  String s = \"hi\";\n  char c = 'x';\n  // a line\n}";
    List<Span> spans = spans(src);

    // Annotation: '@' and the following identifier.
    assertTrue(spans.contains(new Span("@", ANNOTATION_COLOUR)), spans.toString());
    assertTrue(spans.contains(new Span("Override", ANNOTATION_COLOUR)), spans.toString());

    // Keywords.
    assertTrue(spans.contains(new Span("public", KEYWORD_COLOUR)), spans.toString());
    assertTrue(spans.contains(new Span("class", KEYWORD_COLOUR)), spans.toString());

    // Literals (token text includes the surrounding quotes).
    assertTrue(spans.contains(new Span("\"hi\"", STRING_LITERAL_COLOUR)), spans.toString());
    assertTrue(spans.contains(new Span("'x'", CHAR_LITERAL_COLOUR)), spans.toString());

    // Comment (line comment, without the trailing newline).
    assertTrue(spans.contains(new Span("// a line", LINE_COMMENT_COLOUR)), spans.toString());
  }

  @Test
  void doesNotHighlightPlainIdentifiers() {
    // "String", "A", "s", "c" are identifiers/types and must not be coloured.
    String src = "public class A {\n  String s = \"hi\";\n}";
    boolean anyIdentifierColoured =
        spans(src).stream().anyMatch(sp -> sp.text().equals("String") || sp.text().equals("s"));
    assertTrue(!anyIdentifierColoured, "plain identifiers should not be highlighted");
  }

  @Test
  void regionsAreSortedAndNonOverlapping() {
    // Because a lexer produces non-overlapping tokens, no conflict resolution is needed and the
    // regions returned by computeRegions() are sorted and disjoint.
    String src = "@Override public class A { String s = \"hi\"; char c = 'x'; }";
    List<HighlightRegion> regions = new AntlrTokenCollector().computeRegions(src);

    for (int i = 1; i < regions.size(); i++) {
      HighlightRegion prev = regions.get(i - 1);
      HighlightRegion cur = regions.get(i);
      assertTrue(prev.start() <= cur.start(), "regions must be sorted by start");
      assertTrue(
          prev.end() <= cur.start(),
          "regions must not overlap: " + prev.end() + " > " + cur.start());
    }

    // sanity: we did find some regions
    assertEquals(
        true, regions.size() >= 6, "expected several highlighted regions, got " + regions.size());
  }
}
