# logic4j

A Java library for logic. Built with Maven and Java 27.

## Build

```bash
mvn clean install
```

## Usage

```java
import io.github.logic4j.Logic;

boolean result = Logic.implies(true, false); // false
```

## Web app

A small Spring Boot web app lets you type a term or formula and have its type
acknowledged (or an error reported).

```bash
mvn spring-boot:run
```

Then open <http://localhost:8080>. Enter a term or formula — the on-screen
drop-downs insert the Unicode operators (`∧ ∨ → ↔ ~ ∀ ∃ =`) — and submit:

- `x` → term (Variable)
- `F(C, x)` → term (Operation)
- `(C = D)` → formula (Comparative_Formula)
- `p(x)` → formula (Relation)
- `(∀x(C = D))` → formula (Existential_Formula)

The same check is available as a JSON endpoint:

```bash
curl -s localhost:8080/api/parse -H 'Content-Type: application/json' \
  -d '{"input":"(C = D)"}'
# {"valid":true,"kind":"formula","type":"Comparative_Formula","symbol":"(C = D)","error":null}
```

Parsing is handled by `io.github.logic4j.parse.ConstructParser`, which reads the
rendering produced by each construct's `symbol()` method back into a `Term` or
`Formula`.

## Parsing (ANTLR)

The parser is generated from an [ANTLR 4](https://www.antlr.org/) grammar rather
than hand-written. The sources live under `src/main/antlr4/io/github/logic4j/parse`:

- `LogicLexer.g4` — the tokens (parentheses, comma, `=`, the connectives `∧ ∨ → ↔`,
  negation `~`, the quantifiers `∀ ∃`, names and variables). A lexer mode reads the
  variable bound by a quantifier on its own, so it may abut its body (e.g. `∃xp(x)`).
- `LogicParser.g4` — the term/formula syntax, mirroring [`docs/grammar.ebnf`](docs/grammar.ebnf).

The grammar produces a generic parse tree; it deliberately does **not** encode the
two semantic decisions the language needs — whether a `name(...)` application is a
relation or an operation (which depends on the signature), and whether each position
holds a term or a formula. Those are applied by `ConstructBuilder`, a visitor over the
tree that builds the `Term`/`Formula` constructs and reports problems as
`ParseException`. `ConstructParser` is a thin facade that drives the generated
lexer/parser and runs the visitor, so callers are unaffected by the generator.

Code generation runs automatically during the Maven `generate-sources` phase (the
`antlr4-maven-plugin`), writing the lexer, parser and visitor into
`target/generated-sources/antlr4`. A plain build therefore regenerates them:

```bash
mvn generate-sources   # or any later phase, e.g. mvn test
```

The `.g4` grammars are the source of truth; the generated Java is not committed.

## Requirements

- Java 27+
- Maven 3.9+
