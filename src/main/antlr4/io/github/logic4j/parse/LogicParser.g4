parser grammar LogicParser;

options { tokenVocab = LogicLexer; }

// Mirrors docs/grammar.ebnf. The tree is generic; the semantic distinctions
// (operation vs relation, term vs formula) are applied by ConstructBuilder,
// which cannot be expressed in the grammar alone.

start : topLevel EOF ;

// The outermost parentheses of a comparative, logical or quantified formula
// may be omitted at the top level; inner formulas still require them.
topLevel
    : quantifier VARIABLE element      # topQuantified
    | element EQ element               # topComparative
    | element connective element       # topLogical
    | element                          # topElement
    ;

element
    : NOT element                      # negation
    | LPAREN inner RPAREN              # parenthesised
    | ID LPAREN args? RPAREN           # application
    | ID                               # atom
    ;

inner
    : quantifier VARIABLE element      # innerQuantified
    | element EQ element               # innerComparative
    | element connective element       # innerLogical
    ;

args : element (COMMA element)* ;

quantifier : FORALL | EXISTS ;
connective : AND | OR | IMP | IFF ;
