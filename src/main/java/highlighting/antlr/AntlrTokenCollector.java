package highlighting.antlr;

import highlighting.core.HighlightRegion;
import highlighting.core.SyntaxHighlighter;
import highlighting.presets.MiniJavaColours;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import org.antlr.v4.runtime.*;

// Phase III — AntlrTokenCollector (token-based syntax highlighting).
//
// This highlighter uses the ANTLR-generated MiniJavaLexer to turn the input text into a token
// stream. collectMatches(String) extracts the tokens of interest and maps them to HighlightRegions
// using the colours from MiniJavaColours. Sorting, filtering of invalid regions and conflict
// handling are performed by the base class SyntaxHighlighter via the template method
// computeRegions(...).
//
// Note on normalize/resolveConflicts: a lexer partitions the input into a sequence of
// NON-OVERLAPPING
// tokens (every character belongs to at most one token). Therefore the regions produced here cannot
// conflict with each other, and the default hook methods of the base class are sufficient:
//   - normalize(...)        only drops empty regions and sorts -> harmless, regions are already
// sorted;
//   - resolveConflicts(...) default "keep all" is correct, because there is nothing to resolve.
// Unlike the naive RegexHighlighter from sheet 04 (which applies every pattern to the whole text
// and
// can produce overlapping matches), we deliberately do NOT override these hooks here.
public class AntlrTokenCollector extends SyntaxHighlighter {

  @Override
  public List<HighlightRegion> collectMatches(String text) {
    List<HighlightRegion> regions = new ArrayList<>();

    MiniJavaLexer lexer = new MiniJavaLexer(CharStreams.fromString(text));
    lexer.removeErrorListeners(); // do not spam stderr on malformed editor input

    // getAllTokens() forces a full lex and returns every emitted token, including comments
    // (which the grammar routes to channel(HIDDEN)), but excluding skipped whitespace (WS -> skip)
    // and the EOF token.
    List<? extends Token> tokens = lexer.getAllTokens();

    for (int i = 0; i < tokens.size(); i++) {
      Token t = tokens.get(i);

      Color colour = colourFor(t.getType());
      if (colour != null) {
        regions.add(region(t, colour));
      }

      // Annotation highlighting: the '@' is coloured via colourFor(AT) above; additionally colour
      // the IDENTIFIER that immediately follows it (e.g. the "Override" in "@Override").
      if (t.getType() == MiniJavaLexer.AT
          && i + 1 < tokens.size()
          && tokens.get(i + 1).getType() == MiniJavaLexer.IDENTIFIER) {
        regions.add(region(tokens.get(i + 1), MiniJavaColours.ANNOTATION_COLOUR));
      }
    }

    return regions;
  }

  /**
   * Build a [start, end) region for a token; end = stopIndex + 1 because stopIndex is inclusive.
   */
  private static HighlightRegion region(Token t, Color colour) {
    return new HighlightRegion(t.getStartIndex(), t.getStopIndex() + 1, colour);
  }

  /** Map a token type to its highlight colour, or {@code null} if the token is not highlighted. */
  private static Color colourFor(int type) {
    return switch (type) {
      case MiniJavaLexer.PACKAGE,
          MiniJavaLexer.IMPORT,
          MiniJavaLexer.CLASS,
          MiniJavaLexer.PUBLIC,
          MiniJavaLexer.PRIVATE,
          MiniJavaLexer.FINAL,
          MiniJavaLexer.RETURN,
          MiniJavaLexer.NULL,
          MiniJavaLexer.NEW,
          MiniJavaLexer.IF,
          MiniJavaLexer.ELSE,
          MiniJavaLexer.WHILE,
          MiniJavaLexer.EXTENDS,
          MiniJavaLexer.IMPLEMENTS ->
          MiniJavaColours.KEYWORD_COLOUR;
      case MiniJavaLexer.STRING_LITERAL -> MiniJavaColours.STRING_LITERAL_COLOUR;
      case MiniJavaLexer.CHAR_LITERAL -> MiniJavaColours.CHAR_LITERAL_COLOUR;
      case MiniJavaLexer.LINE_COMMENT -> MiniJavaColours.LINE_COMMENT_COLOUR;
      case MiniJavaLexer.JAVADOC_COMMENT -> MiniJavaColours.JAVADOC_COMMENT_COLOUR;
      case MiniJavaLexer.BLOCK_COMMENT -> MiniJavaColours.BLOCK_COMMENT_COLOUR;
      case MiniJavaLexer.AT -> MiniJavaColours.ANNOTATION_COLOUR;
      default -> null;
    };
  }
}
