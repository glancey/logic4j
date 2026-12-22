package io.github.logic4j.parse;

import io.github.logic4j.primitives.Individual_Variable;
import io.github.logic4j.primitives.Logical_Symbol;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Generates an EBNF description of the term/formula grammar that
 * {@link ConstructParser} accepts (equivalently, that the {@code symbol()}
 * renderings of the {@link io.github.logic4j.constructs.Term} and
 * {@link io.github.logic4j.constructs.Formula} constructs produce).
 *
 * <p>The connectives, quantifiers, punctuation and prime mark are taken from the
 * {@link Logical_Symbol} and {@link Individual_Variable} primitives, so the
 * generated grammar tracks those definitions. Run {@link #main(String[])} to
 * (re)write the grammar file; {@code GrammarTest} checks the committed file
 * still matches {@link #ebnf()}.</p>
 */
public final class Grammar {

    /** The default location of the generated grammar file, relative to the module root. */
    public static final Path FILE = Path.of("docs", "grammar.ebnf");

    private Grammar() {
    }

    /** @return the EBNF grammar as text. */
    public static String ebnf() {
        char and = Logical_Symbol.AND;
        char or = Logical_Symbol.OR;
        char ifSym = Logical_Symbol.IF;
        char iff = Logical_Symbol.IFF;
        char not = Logical_Symbol.NOT;
        char forEach = Logical_Symbol.FOR_EACH;
        char exists = Logical_Symbol.EXISTS;
        char equals = Logical_Symbol.EQUALS;
        char left = Logical_Symbol.LEFT;
        char right = Logical_Symbol.RIGHT;
        char prime = Individual_Variable.PRIME;

        return String.format("""
                (* Grammar of logic4j terms and formulas, in EBNF.
                   Generated from the constructs and primitives by
                   io.github.logic4j.parse.Grammar; do not edit by hand. *)

                (* ===== Lexical ===== *)
                lower       = "a" | "b" | … | "z" ;
                upper       = "A" | "B" | … | "Z" ;
                prime       = "%1$c" ;                       (* U+2032 *)

                variable    = lower , { prime } ;            (* Individual_Variable *)

                (* operation/constant symbols: one code point; not whitespace, ",",
                   a prime, or a logical symbol. Upper-case initial by convention. *)
                op_symbol   = upper ;
                (* relation symbols: one or more such chars; lower-case initial. *)
                rel_symbol  = lower , { lower | upper } ;

                connective  = "%2$c" | "%3$c" | "%4$c" | "%5$c" ;   (* binary *)
                quantifier  = "%6$c" | "%7$c" ;

                (* ===== Terms ===== *)
                term        = variable | constant | operation ;
                constant    = op_symbol ;                    (* nullary operation symbol *)
                operation   = op_symbol , "%8$c" , term , { "," , term } , "%9$c" ;  (* arity >= 1 *)

                (* ===== Formulas ===== *)
                formula     = comparative | relation | negation | logical | quantified ;
                comparative = "%8$c" , term , "%10$c" , term , "%9$c" ;
                relation    = rel_symbol , "%8$c" , term , { "," , term } , "%9$c" ;  (* arity >= 1 *)
                negation    = "%11$c" , formula ;            (* unary prefix, no parentheses *)
                logical     = "%8$c" , formula , connective , formula , "%9$c" ;
                quantified  = "%8$c" , quantifier , variable , formula , "%9$c" ;

                (* ===== Top level ===== *)
                (* parse() reads one term or formula; the OUTERMOST parentheses of a
                   comparative, logical or quantified formula may be dropped, so
                   inner formulas still require their parentheses. *)
                input       = term
                            | formula
                            | term , "%10$c" , term                  (* bare comparative *)
                            | formula , connective , formula         (* bare logical *)
                            | quantifier , variable , formula ;      (* bare quantified *)
                """,
                prime, and, or, ifSym, iff, forEach, exists, left, right, equals, not);
    }

    /**
     * Writes {@link #ebnf()} to the given path (default {@link #FILE}).
     *
     * @param args an optional output path
     * @throws IOException if the file cannot be written
     */
    public static void main(String[] args) throws IOException {
        Path out = args.length > 0 ? Path.of(args[0]) : FILE;
        if (out.getParent() != null) {
            Files.createDirectories(out.getParent());
        }
        Files.writeString(out, ebnf());
        System.out.println("Wrote grammar to " + out);
    }
}
