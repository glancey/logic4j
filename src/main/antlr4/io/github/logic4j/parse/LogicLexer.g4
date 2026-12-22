lexer grammar LogicLexer;

// Tokens for the term/formula syntax (see docs/grammar.ebnf).

FORALL : '∀' -> pushMode(VAR) ;   // ∀
EXISTS : '∃' -> pushMode(VAR) ;   // ∃
LPAREN : '(' ;
RPAREN : ')' ;
COMMA  : ',' ;
EQ     : '=' ;
NOT    : '~' ;
AND    : '∧' ;                     // ∧
OR     : '∨' ;                     // ∨
IMP    : '→' ;                     // →
IFF    : '↔' ;                     // ↔
WS     : [ \t\r\n]+ -> skip ;

// Any run of characters that is not whitespace, a comma, a parenthesis or a
// logical symbol: an operation/constant/relation name.
ID     : ~[ \t\r\n(),=~∧∨→↔∀∃]+ ;

// After a quantifier the bound variable is read on its own (a lower-case letter
// with optional primes), so it may abut its body, e.g. ∃xp(x).
mode VAR;
VAR_WS   : [ \t\r\n]+ -> skip ;
VARIABLE : [a-z] '′'* -> popMode ;  // prime = U+2032
