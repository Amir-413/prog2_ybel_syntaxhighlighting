package highlighting.antlr;

import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.TerminalNode;

/// MiniJava Pretty Printer (minimal, stateful)
///
/// Requirements:
/// - Reproduce the whole program (comments and whitespaces are gone).
/// - Ignore whitespace from the input; instead, generate:
///     - indentation for class bodies and blocks,
///     - exactly one line per statement (lines ending in ';').
///
/// Simplification:
/// Everything that is not indentation or line breaks is printed as raw tokens (with a very simple
/// space heuristic). Expression and signature formatting is therefore not "nice", which is
/// acceptable for this exercise.
public final class PrettyPrinterVisitor extends MiniJavaBaseVisitor<Void> {

  private final StringBuilder out = new StringBuilder();
  private final int indentWidth;
  private int currentIndent = 0;
  private boolean atLineStart = true;

  // For simple spacing between tokens:
  private Token lastToken = null;

  public PrettyPrinterVisitor(int indentWidth) {
    this.indentWidth = Math.max(0, indentWidth);
  }

  public String result() {
    return out.toString();
  }

  // ----------------------------------------------------
  // Structural methods – these enforce indentation and "one statement per line".
  //
  // Design / contract:
  // - visitClassBody / visitBlock own their braces and the line break after every member/statement;
  //   they do NOT emit a trailing newline (the caller decides what comes next).
  // - visitStatement emits the statement WITHOUT a trailing newline; the surrounding block adds it.
  // - Non-structural rules (modifiers, types, expressions, qualified names, ...) are printed
  // through
  //   the inherited visitChildren()/visitTerminal() with the simple spacing heuristic below.
  // ----------------------------------------------------

  @Override
  public Void visitCompilationUnit(MiniJavaParser.CompilationUnitContext ctx) {
    // package? imports* types* — with a blank line between the three sections and between types.
    boolean first = true;

    if (ctx.packageDecl() != null) {
      visit(ctx.packageDecl()); // "package qualifiedName ;"
      nl();
      first = false;
    }

    if (!ctx.importDecl().isEmpty()) {
      if (!first) nl(); // blank line between package and imports
      for (MiniJavaParser.ImportDeclContext imp : ctx.importDecl()) {
        visit(imp); // "import qualifiedName ;"
        nl();
      }
      first = false;
    }

    for (MiniJavaParser.TypeDeclContext type : ctx.typeDecl()) {
      if (!first) nl(); // blank line before each type declaration
      visit(type); // class header tokens + visitClassBody for the body
      nl();
      first = false;
    }

    return null;
  }

  @Override
  public Void visitClassBody(MiniJavaParser.ClassBodyContext ctx) {
    openBrace(); // " {" (or "{" at line start) + newline
    currentIndent++;

    boolean firstMember = true;
    boolean prevWasMethod = false;
    for (MiniJavaParser.ClassBodyDeclarationContext d : ctx.classBodyDeclaration()) {
      MiniJavaParser.MemberDeclContext member = d.memberDecl();
      if (member == null) continue; // skip a stray ';' (empty class-body declaration)

      boolean isMethod = member.methodDecl() != null || member.constructorDecl() != null;
      // Optional enhancement: a blank line separates methods/constructors from their neighbours.
      if (!firstMember && (prevWasMethod || isMethod)) nl();

      visit(member); // one member declaration ...
      nl(); // ... on its own line

      firstMember = false;
      prevWasMethod = isMethod;
    }

    currentIndent--;
    closeBrace(); // "}" indented like the class header, no trailing newline
    return null;
  }

  @Override
  public Void visitBlock(MiniJavaParser.BlockContext ctx) {
    openBrace();
    currentIndent++;

    for (MiniJavaParser.BlockStatementContext bs : ctx.blockStatement()) {
      if (bs.localVarDecl() == null && bs.statement() == null) continue; // skip a stray ';'
      visit(bs); // localVarDecl ("...;") or statement
      nl(); // one block statement per line
    }

    currentIndent--;
    closeBrace();
    return null;
  }

  @Override
  public Void visitStatement(MiniJavaParser.StatementContext ctx) {
    // if '(' expression ')' statement ('else' statement)?
    if (ctx.IF() != null) {
      write("if (");
      visit(ctx.expression());
      write(")");
      emitBody(ctx.statement(0)); // then branch
      if (ctx.ELSE() != null) emitElse(ctx.statement(0), ctx.statement(1));
      return null;
    }

    // while '(' expression ')' statement
    if (ctx.WHILE() != null) {
      write("while (");
      visit(ctx.expression());
      write(")");
      emitBody(ctx.statement(0));
      return null;
    }

    // 'return' expression? ';'
    if (ctx.RETURN() != null) {
      write("return");
      if (ctx.expression() != null) {
        write(" ");
        visit(ctx.expression());
      }
      write(";");
      return null;
    }

    // statement: block  (a standalone nested block)
    if (ctx.block() != null) {
      visit(ctx.block());
      return null;
    }

    // expression ';'
    visit(ctx.expression());
    write(";");
    return null;
  }

  // ---------------- structural helpers ----------------

  /**
   * Emit the body of an if/while/else: a block stays on the line ("...) {"), a single statement
   * goes on its own indented line.
   */
  private void emitBody(MiniJavaParser.StatementContext body) {
    if (body.block() != null) {
      visit(body.block()); // " {" ... "}" attached to the preceding ")"
    } else {
      nl();
      currentIndent++;
      visit(body);
      currentIndent--;
    }
  }

  /**
   * Emit the else part. Places it as "} else ..." after a then-block and keeps "else if" on one
   * line (optional enhancement); otherwise falls back to "else" on its own line.
   */
  private void emitElse(
      MiniJavaParser.StatementContext thenBranch, MiniJavaParser.StatementContext elseBranch) {
    if (thenBranch.block() != null) {
      write(" else"); // attaches to the closing "}" of the then-block -> "} else"
    } else {
      nl();
      write("else");
    }

    if (elseBranch.IF() != null) {
      write(" ");
      visit(elseBranch); // "else if (...) ..."
    } else {
      emitBody(elseBranch); // block -> " else {" ; single statement -> own indented line
    }
  }

  private void openBrace() {
    write(atLineStart ? "{" : " {");
    nl();
  }

  private void closeBrace() {
    write("}");
  }

  // ---------------- low-level helper methods ----------------

  private void indent() {
    if (atLineStart) {
      out.repeat(" ", Math.max(0, indentWidth * currentIndent));
      atLineStart = false;
    }
  }

  private void write(String s) {
    if (s == null || s.isEmpty()) return;
    indent();
    out.append(s);
  }

  private void nl() {
    out.append('\n');
    atLineStart = true;
    lastToken = null; // Reset spacing context at the beginning of a line
  }

  private void writeln(String s) {
    write(s);
    nl();
  }

  // --------------- token output + basic spacing ---------------

  @Override
  public Void visitTerminal(TerminalNode node) {
    Token t = node.getSymbol();
    String text = t.getText();

    if (lastToken != null) {
      int prevType = lastToken.getType();
      int curType = t.getType();

      // Simple heuristic: insert a space between "word-like" tokens
      if (needsSpaceBetween(prevType, curType)) write(" ");
    }

    write(text);
    lastToken = t;
    return null;
  }

  private boolean needsSpaceBetween(int prevType, int curType) {
    return isWordLike(prevType) && isWordLike(curType);
  }

  private boolean isWordLike(int type) {
    return type == MiniJavaLexer.IDENTIFIER
        || type == MiniJavaLexer.STRING_LITERAL
        || type == MiniJavaLexer.CHAR_LITERAL
        || type == MiniJavaLexer.NULL
        || type == MiniJavaLexer.PACKAGE
        || type == MiniJavaLexer.IMPORT
        || type == MiniJavaLexer.CLASS
        || type == MiniJavaLexer.PUBLIC
        || type == MiniJavaLexer.PRIVATE
        || type == MiniJavaLexer.FINAL
        || type == MiniJavaLexer.RETURN
        || type == MiniJavaLexer.NEW
        || type == MiniJavaLexer.IF
        || type == MiniJavaLexer.ELSE
        || type == MiniJavaLexer.WHILE
        || type == MiniJavaLexer.EXTENDS
        || type == MiniJavaLexer.IMPLEMENTS;
  }
}
