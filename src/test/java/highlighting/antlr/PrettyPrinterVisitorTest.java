package highlighting.antlr;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.Token;
import org.junit.jupiter.api.Test;

/** Tests for the MiniJava pretty printer (task 1.2). */
class PrettyPrinterVisitorTest {

  private static String pretty(String src, int indent) {
    return PrettyPrinterDemo.prettyPrint(src, indent);
  }

  @Test
  void simpleClassIsFormattedExactly() {
    String input =
        "package shapes; import geometry.Point;"
            + "public class Box { private Point origin = null;"
            + " public Point origin(){return origin;}}";

    // Note: spacing inside expressions ("origin=null") is intentionally minimal; the exercise only
    // requires correct structure, indentation and one statement per line.
    String expected =
        """
        package shapes;

        import geometry.Point;

        public class Box {
            private Point origin=null;

            public Point origin() {
                return origin;
            }
        }
        """;

    assertEquals(expected, pretty(input, 4));
  }

  @Test
  void ifElseAndWhileAreIndentedCorrectly() {
    String input =
        "public class Logic{ public String run(String cond){ while(cond){ cond = step; }"
            + " if(cond){ return yes; } else { return no; } } }";

    String expected =
        """
        public class Logic {
            public String run(String cond) {
                while (cond) {
                    cond=step;
                }
                if (cond) {
                    return yes;
                } else {
                    return no;
                }
            }
        }
        """;

    assertEquals(expected, pretty(input, 4));
  }

  @Test
  void indentWidthIsConfigurable() {
    String input = "public class A { public String f(){ return x; } }";

    String out2 = pretty(input, 2);
    String out8 = pretty(input, 8);

    // Members sit one level deep, the return statement two levels deep.
    assertTrue(out2.contains("\n  public String f() {"), out2);
    assertTrue(out2.contains("\n    return x;"), out2);
    assertTrue(out8.contains("\n        public String f() {"), out8);
    assertTrue(out8.contains("\n                return x;"), out8);
  }

  @Test
  void outputUsesSpacesOnly(/* no tabs */ ) {
    String input = "public class A { public String f(){ return x; } }";
    assertFalse(pretty(input, 4).contains("\t"));
  }

  @Test
  void prettyPrintingPreservesTheTokenStream() {
    // The pretty printer only changes whitespace, so the sequence of meaningful tokens
    // (default channel) must be identical before and after formatting.
    List<String> inputs =
        List.of(
            "package shapes; import geometry.Point;"
                + "public class Box { private Point origin = null;"
                + " public Point origin(){return origin;}}",
            "public class Logic{ public String run(String cond){ while(cond){ cond = step; }"
                + " if(cond){ return yes; } else { return no; } } }",
            "public class Nested{ public String classify(String n){"
                + " if(n){ return small; } else if(m){ { return medium; } } else { return large; }"
                + " return done; } }");

    for (String input : inputs) {
      String formatted = pretty(input, 4);
      assertEquals(
          tokenSignature(input),
          tokenSignature(formatted),
          "token stream changed for input:\n" + input + "\n--- formatted ---\n" + formatted);
    }
  }

  /** The list of "type:text" for all default-channel tokens (ignores whitespace and comments). */
  private static List<String> tokenSignature(String src) {
    MiniJavaLexer lexer = new MiniJavaLexer(CharStreams.fromString(src));
    return lexer.getAllTokens().stream()
        .filter(t -> t.getChannel() == Token.DEFAULT_CHANNEL)
        .map(t -> t.getType() + ":" + t.getText())
        .toList();
  }
}
