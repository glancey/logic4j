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

## Requirements

- Java 27+
- Maven 3.9+
