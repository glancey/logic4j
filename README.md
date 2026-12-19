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
buttons insert the Unicode operators (`∧ ∨ → ↔ ~ ∀ ∃ =`) — and submit:

- `X` → term (Variable)
- `f(c, X)` → term (Operation)
- `(c = d)` → formula (Comparative_Formula)
- `r_p(X)` → formula (Relation)
- `(∀X(c = d))` → formula (Existential_Formula)

The same check is available as a JSON endpoint:

```bash
curl -s localhost:8080/api/parse -H 'Content-Type: application/json' \
  -d '{"input":"(c = d)"}'
# {"valid":true,"kind":"formula","type":"Comparative_Formula","symbol":"(c = d)","error":null}
```

Parsing is handled by `io.github.logic4j.parse.ConstructParser`, which reads the
rendering produced by each construct's `symbol()` method back into a `Term` or
`Formula`.

## Requirements

- Java 27+
- Maven 3.9+
