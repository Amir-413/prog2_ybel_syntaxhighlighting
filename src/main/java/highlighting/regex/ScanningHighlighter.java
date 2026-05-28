package highlighting.regex;

import highlighting.core.HighlightRegion;
import highlighting.core.SyntaxHighlighter;
import highlighting.presets.MiniJavaTokens;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;

public class ScanningHighlighter extends SyntaxHighlighter {

  @Override
  public List<HighlightRegion> collectMatches(String text) {
    List<Token> tokens = MiniJavaTokens.defaultTokens();
    List<HighlightRegion> result = new ArrayList<>();
    int i = 0;
    while (i < text.length()) {
      HighlightRegion best = null;
      int bestMatchEnd = i;
      for (Token token : tokens) {
        Matcher m = token.pattern().matcher(text);
        if (m.find(i) && m.start() == i) {
          int matchEnd = m.end();
          // longest match wins; tie-break by token list order (first token wins)
          if (best == null || matchEnd > bestMatchEnd) {
            int group = token.matchingGroup();
            best = new HighlightRegion(m.start(group), m.end(group), token.colour());
            bestMatchEnd = matchEnd;
          }
        }
      }
      if (best != null) {
        result.add(best);
        i = bestMatchEnd;
      } else {
        i++;
      }
    }
    return result;
  }

  @Override
  public List<HighlightRegion> normalize(List<HighlightRegion> candidates) {
    return candidates;
  }
}
