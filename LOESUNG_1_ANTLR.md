# Aufgabe 1 — ANTLR (Syntaxhighlighting & Pretty Printing)

## Aufgabe 1.1 — `AntlrTokenCollector`

### Umsetzung

Implementiert in
[`AntlrTokenCollector.java`](src/main/java/highlighting/antlr/AntlrTokenCollector.java):

- Der Eingabetext wird mit dem von ANTLR generierten `MiniJavaLexer` in einen Token-Strom
  zerlegt (`lexer.getAllTokens()`).
- `getAllTokens()` liefert **alle** emittierten Tokens — also auch die Kommentare, die die Grammatik
  per `-> channel(HIDDEN)` auf den versteckten Kanal legt — **aber nicht** die per `-> skip`
  verworfenen Whitespaces und nicht das EOF-Token.
- Jeder Token-Typ wird über `colourFor(int)` auf eine Farbe aus `MiniJavaColours` abgebildet:
  Schlüsselwörter → Blau, `STRING_LITERAL`/`CHAR_LITERAL` → Orange/Magenta, die drei Kommentar­arten
  → Grüntöne, `@` → Annotationsfarbe.
- **Annotationen**: Beim Token `AT` (`@`) wird zusätzlich der unmittelbar folgende `IDENTIFIER`
  eingefärbt (z. B. `Override` in `@Override`).
- Die Region ergibt sich aus `start = getStartIndex()`, `end = getStopIndex() + 1`
  (Stop-Index ist inklusiv).

### Müssen `normalize` / `resolveConflicts` überschrieben werden? — **Nein.**

Ein Lexer **partitioniert** die Eingabe: Jedes Zeichen gehört zu höchstens einem Token, die Tokens
sind also per Konstruktion **nicht überlappend** und liegen bereits in Reihenfolge vor. Damit:

- erzeugt `collectMatches` **keine** in Konflikt stehenden Regionen,
- ist `resolveConflicts` (Default „keep all“) korrekt — es gibt nichts aufzulösen,
- ist `normalize` (Default: leere Regionen filtern + sortieren) unschädlich (die Regionen sind
  bereits sortiert).

Auch die Annotation erzeugt **zwei getrennte** Regionen (`@` und der Identifier) — sie überlappen
nicht. Deshalb werden die beiden Hook-Methoden **bewusst nicht** überschrieben (siehe Kommentar in
der Klasse).

### Vergleich mit den Varianten von Blatt 04

| Strategie | Idee | Konfliktbehandlung | Aufwand | Korrektheit bei Sonderfällen |
|---|---|---|---|---|
| **RegexHighlighter** (Bl. 04) | jede Token-Regex unabhängig auf den **gesamten** Text anwenden, alle (auch überlappenden) Treffer sammeln | **nötig**: `normalize` (sortieren, Priorität via längster Treffer bei gleichem Start) + `resolveConflicts` (ersten/prioritären behalten) | mittel; Regexe + Auflösungslogik | fehleranfällig: `//` *innerhalb* eines Strings matcht trotzdem als Kommentar; Auflösung repariert das nur eingeschränkt |
| **ScanningHighlighter** (Bl. 04) | von links nach rechts scannen, an jeder Position **längster** Treffer (maximal munch), bei Gleichstand früherer Token | keine nötig: Ergebnis ist schon sortiert & überlappungsfrei → `normalize` = Identität | **hoch**: man baut faktisch einen kleinen Lexer von Hand | gut, *wenn* das Scannen korrekt implementiert ist |
| **AntlrTokenCollector** (Bl. 05) | den **generierten** Lexer nutzen, Tokens → Farben mappen | keine nötig (Lexer liefert disjunkte Tokens) | **gering** (Grammatik existiert bereits) | sehr gut: Lexer ist eine konsistente Zustandsmaschine (Strings, Escapes, Kommentar­kanäle, Schlüsselwort vs. Identifier werden korrekt unterschieden) |

**Unterschiede & Gründe:**

- Der naive **Regex**-Ansatz wendet jedes Muster **isoliert** auf den ganzen Text an und kennt
  keinen Kontext. Dadurch matcht z. B. `//` oder `"` innerhalb eines String-/Kommentar­bereichs
  fälschlich als eigener Token. Die Überlappungen müssen nachträglich aufgelöst werden — was nicht
  in allen Fällen das „richtige“ Highlighting ergibt.
- Der **Scanning**-Ansatz arbeitet kontextsensitiv (maximal munch) und vermeidet diese
  Überlappungen schon bei der Erzeugung; dafür muss die Lexer-Logik mühsam selbst geschrieben werden.
- Der **Token/ANTLR**-Ansatz erbt genau diese kontextsensitive Maximal-Munch-Logik **gratis** vom
  generierten Lexer. Es entstehen prinzipiell keine Konflikte; der Code beschränkt sich auf das
  Mapping Token-Typ → Farbe.

**Welche Variante ist aufwändiger?** In der *Implementierung* sind die Blatt-04-Varianten
aufwändiger: der ScanningHighlighter ist am aufwändigsten (handgeschriebener Lexer), der
RegexHighlighter braucht sorgfältige Regexe **und** eine Konfliktauflösung. Der token-basierte
Ansatz ist — *bei vorhandener Grammatik* — am **einfachsten und robustesten**; sein „Preis“ ist die
Abhängigkeit von der ANTLR-Toolchain und dem Generierungsschritt im Build.

---

## Aufgabe 1.2 — Pretty Printing mit `PrettyPrinterVisitor`

### Umsetzung

Implementiert in
[`PrettyPrinterVisitor.java`](src/main/java/highlighting/antlr/PrettyPrinterVisitor.java) sind die
vier strukturellen Methoden `visitCompilationUnit`, `visitClassBody`, `visitBlock` und
`visitStatement`. Demo/Schritt 3:
[`PrettyPrinterDemo.java`](src/main/java/highlighting/antlr/PrettyPrinterDemo.java).

**Kontrakt der Methoden (Zustandsbehaftung):**

- `visitClassBody` / `visitBlock` „besitzen“ ihre geschweiften Klammern und den Zeilen­umbruch nach
  **jedem** Member/Statement; sie erzeugen **keinen** abschließenden Umbruch (der Aufrufer
  entscheidet, was folgt).
- `visitStatement` gibt das Statement **ohne** abschließenden Umbruch aus und regelt intern die
  Umbrüche für verschachtelte Blöcke / Rümpfe.
- Nicht-strukturelle Regeln (Modifier, Typen, Ausdrücke, …) werden über das geerbte
  `visitChildren()`/`visitTerminal()` mit der einfachen Leerzeichen-Heuristik ausgegeben — wie in
  der Aufgabe empfohlen, ohne eigene Low-Level-Ausgabe.

**Umgesetzte Formatierungsregeln:** ein Statement/eine Deklaration pro Zeile (Zeilen mit `;`),
Einrückung der Blockinhalte um eine Stufe, `}` auf eigener Zeile passend eingerückt, Einrückung nur
mit Leerzeichen, Einrücktiefe per Konstruktor `PrettyPrinterVisitor(int indentWidth)` einstellbar
(auf der Konsole abgefragt).

**Optionale Erweiterungen (freiwillig, umgesetzt):** Leerzeile zwischen Methoden/Konstruktoren;
`} else {` direkt nach dem `if`-Block sowie `else if (...)` auf einer Zeile.

### Demonstration

`./gradlew prettyPrint` fragt die Einrücktiefe ab und formatiert drei unterschiedlich komplexe,
absichtlich „hässlich“ formatierte Beispiele. Beispielausgabe (Einrücktiefe 4) für eine Klasse mit
`while` und `if/else`:

```java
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
```

Verifiziert wird das Verhalten zusätzlich automatisiert in
[`PrettyPrinterVisitorTest`](src/test/java/highlighting/antlr/PrettyPrinterVisitorTest.java)
(exakte Soll-Ausgaben, konfigurierbare Einrücktiefe, „nur Leerzeichen“ und eine
**Token-Erhaltungs-Eigenschaft**: der Default-Channel-Token-Strom ist vor und nach dem Formatieren
identisch).

### Beobachtung (TIP der Aufgabe): Warum fehlen Teile des Inputs?

Kommentare und die ursprünglichen Leerzeichen/Umbrüche **fehlen** in der Ausgabe. Grund:

- Der **Parser** baut den Parse-Tree ausschließlich aus Tokens des **Default-Kanals**. Kommentare
  liegen per `-> channel(HIDDEN)` auf dem **versteckten** Kanal und sind damit **nicht Teil des
  Parse-Trees**, den der Visitor traversiert.
- Whitespace wird per `WS -> skip` schon im Lexer **komplett verworfen**.

Der Visitor „sieht“ also weder Kommentare noch die Original-Whitespaces; er erzeugt die Einrückung
selbst neu. Wollte man Kommentare erhalten, müsste man sie separat über den Hidden-Channel des
Token-Streams auslesen und an den passenden Stellen wieder einfügen — genau hier wird Pretty
Printing schnell aufwändig (siehe TIP/Wadler/Nystrom in der Aufgabe). Ebenso ist die
Ausdrucks-Formatierung bewusst minimal (`origin=null` statt `origin = null`), was die Aufgabe
ausdrücklich erlaubt.
