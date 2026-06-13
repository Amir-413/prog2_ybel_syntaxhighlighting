package highlighting.antlr;

import java.util.Scanner;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;

/**
 * Step 3 of task 1.2: console demo for the {@link PrettyPrinterVisitor}.
 *
 * <p>Asks for the desired indentation width and pretty-prints a few deliberately badly formatted
 * MiniJava programs of increasing complexity. Run it with {@code ./gradlew prettyPrint} (a small
 * task added in {@code build.gradle}).
 */
public final class PrettyPrinterDemo {

  private PrettyPrinterDemo() {}

  // Deliberately ugly input (no line breaks, random spaces) so the reformatting is visible.

  /** Example 1: a simple class with one field and one method. */
  private static final String SIMPLE =
      "package shapes; import geometry.Point;public class Box { private Point origin = null; public"
          + " Point origin(){return origin;}}";

  /** Example 2: methods with {@code while} and {@code if}/{@code else}. */
  private static final String CONTROL =
      "public class Logic{ public String run(String cond){ while(cond){ cond = step; }"
          + " if(cond){ return yes; } else { return no; } } }";

  /** Example 3: nested blocks and an {@code else if} chain. */
  private static final String NESTED =
      "public class Nested{ public String classify(String n){"
          + " if(n){ return small; } else if(m){ { return medium; } } else { return large; }"
          + " return done; } }";

  public static void main(String... args) {
    int indentWidth = readIndentWidth();
    System.out.println();
    System.out.println("Using indent width = " + indentWidth + " space(s) per level.");
    System.out.println();

    printExample("Example 1 - simple class (one field, one method)", SIMPLE, indentWidth);
    printExample("Example 2 - methods with while and if/else", CONTROL, indentWidth);
    printExample("Example 3 - nested blocks and else-if", NESTED, indentWidth);
  }

  /** Parse {@code source} as a MiniJava compilation unit and pretty-print it. */
  public static String prettyPrint(String source, int indentWidth) {
    MiniJavaLexer lexer = new MiniJavaLexer(CharStreams.fromString(source));
    CommonTokenStream tokens = new CommonTokenStream(lexer);
    MiniJavaParser parser = new MiniJavaParser(tokens);

    MiniJavaParser.CompilationUnitContext tree = parser.compilationUnit();

    PrettyPrinterVisitor visitor = new PrettyPrinterVisitor(indentWidth);
    visitor.visit(tree);
    return visitor.result();
  }

  private static int readIndentWidth() {
    System.out.print("Spaces per indentation level (e.g. 2, 4 or 8): ");
    Scanner sc = new Scanner(System.in);
    if (sc.hasNextInt()) return Math.max(0, sc.nextInt());
    // Fallback for non-interactive runs (closed/empty/non-numeric stdin):
    System.out.println("(no numeric input — defaulting to 4)");
    return 4;
  }

  private static void printExample(String title, String source, int indentWidth) {
    System.out.println("==================== " + title + " ====================");
    System.out.println("--- input (unformatted) ---");
    System.out.println(source);
    System.out.println("--- pretty-printed output ---");
    System.out.println(prettyPrint(source, indentWidth));
    System.out.println();
  }
}
