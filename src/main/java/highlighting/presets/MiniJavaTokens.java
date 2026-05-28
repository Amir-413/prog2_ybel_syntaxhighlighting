package highlighting.presets;

import highlighting.regex.Token;
import java.util.List;
import java.util.regex.Pattern;

public final class MiniJavaTokens {

  public static List<Token> defaultTokens() {
    return List.of(
        // Javadoc comments (must come before block comments so /** */ is not consumed as /* */)
        Token.of(
            Pattern.compile("/\\*\\*.*?\\*/", Pattern.DOTALL),
            MiniJavaColours.JAVADOC_COMMENT_COLOUR),
        // Block comments
        Token.of(
            Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL), MiniJavaColours.BLOCK_COMMENT_COLOUR),
        // Single-line comments
        Token.of(Pattern.compile("//[^\n]*"), MiniJavaColours.LINE_COMMENT_COLOUR),
        // String literals
        Token.of(
            Pattern.compile("\"([^\"\\\\]|\\\\.)*\""), MiniJavaColours.STRING_LITERAL_COLOUR),
        // Character literals (exactly one char or one escape sequence)
        Token.of(Pattern.compile("'([^'\\\\]|\\\\.)'"), MiniJavaColours.CHAR_LITERAL_COLOUR),
        // Keywords (whole words only, not inside identifiers)
        Token.of(
            Pattern.compile(
                "\\b(package|import|class|public|private|final|return|null|new)\\b"),
            MiniJavaColours.KEYWORD_COLOUR),
        // Annotations (@ followed by letters or hyphens)
        Token.of(Pattern.compile("@[A-Za-z][A-Za-z-]*"), MiniJavaColours.ANNOTATION_COLOUR));
  }
}
