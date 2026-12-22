package io.github.logic4j.parse;

import io.github.logic4j.constructs.Comparative_Formula;
import io.github.logic4j.constructs.Constant;
import io.github.logic4j.constructs.Existential_Formula;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Logical_Formula;
import io.github.logic4j.constructs.Operation;
import io.github.logic4j.constructs.Relation;
import io.github.logic4j.constructs.Term;
import io.github.logic4j.constructs.Term_List;
import io.github.logic4j.constructs.Variable;
import io.github.logic4j.primitives.Logical_Symbol;
import io.github.logic4j.primitives.Operation_Symbol;
import io.github.logic4j.primitives.Relation_Symbol;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.antlr.v4.runtime.ParserRuleContext;

/**
 * Builds {@link Term}/{@link Formula} constructs from a {@link LogicParser} parse
 * tree. The grammar produces a generic tree; this visitor applies the semantic
 * rules that the grammar cannot express: whether an application is a relation or
 * an operation, and whether each position holds a term or a formula.
 */
final class ConstructBuilder extends LogicParserBaseVisitor<Object> {

    private static final Pattern VARIABLE =
            Pattern.compile("[a-z]" + io.github.logic4j.primitives.Individual_Variable.PRIME + "*");

    private final Predicate<String> isRelation;

    ConstructBuilder(Predicate<String> isRelation) {
        this.isRelation = isRelation;
    }

    @Override
    public Object visitStart(LogicParser.StartContext ctx) {
        return visit(ctx.topLevel());
    }

    @Override
    public Object visitTopElement(LogicParser.TopElementContext ctx) {
        return visit(ctx.element());
    }

    @Override
    public Object visitParenthesised(LogicParser.ParenthesisedContext ctx) {
        return visit(ctx.inner());
    }

    @Override
    public Object visitTopComparative(LogicParser.TopComparativeContext ctx) {
        return comparative(ctx.element(0), ctx.element(1), ctx);
    }

    @Override
    public Object visitInnerComparative(LogicParser.InnerComparativeContext ctx) {
        return comparative(ctx.element(0), ctx.element(1), ctx);
    }

    @Override
    public Object visitTopLogical(LogicParser.TopLogicalContext ctx) {
        return logical(ctx.element(0), ctx.connective(), ctx.element(1), ctx);
    }

    @Override
    public Object visitInnerLogical(LogicParser.InnerLogicalContext ctx) {
        return logical(ctx.element(0), ctx.connective(), ctx.element(1), ctx);
    }

    @Override
    public Object visitTopQuantified(LogicParser.TopQuantifiedContext ctx) {
        return quantified(ctx.quantifier(), ctx.VARIABLE().getText(), ctx.element(), ctx);
    }

    @Override
    public Object visitInnerQuantified(LogicParser.InnerQuantifiedContext ctx) {
        return quantified(ctx.quantifier(), ctx.VARIABLE().getText(), ctx.element(), ctx);
    }

    @Override
    public Object visitNegation(LogicParser.NegationContext ctx) {
        Formula operand = asFormula(visit(ctx.element()), ctx);
        return new Logical_Formula(Logical_Symbol.not(), operand);
    }

    @Override
    public Object visitApplication(LogicParser.ApplicationContext ctx) {
        String name = ctx.ID().getText();
        List<Term> terms = new ArrayList<>();
        if (ctx.args() != null) {
            for (LogicParser.ElementContext argument : ctx.args().element()) {
                terms.add(asTerm(visit(argument), argument));
            }
        }
        Term_List arguments = new Term_List(terms);
        if (isRelation.test(name)) {
            return guard(() -> new Relation(
                    new Relation_Symbol(name, arguments.terms().size()), arguments), ctx);
        }
        return guard(() -> new Operation(
                new Operation_Symbol(name, arguments.terms().size()), arguments), ctx);
    }

    @Override
    public Object visitAtom(LogicParser.AtomContext ctx) {
        String name = ctx.ID().getText();
        if (VARIABLE.matcher(name).matches()) {
            return guard(() -> new Variable(name), ctx);
        }
        return guard(() -> new Constant(name), ctx);
    }

    private Object comparative(LogicParser.ElementContext left, LogicParser.ElementContext right,
                               ParserRuleContext ctx) {
        Term leftTerm = asTerm(visit(left), left);
        Term rightTerm = asTerm(visit(right), right);
        return guard(() -> new Comparative_Formula(leftTerm, rightTerm), ctx);
    }

    private Object logical(LogicParser.ElementContext left, LogicParser.ConnectiveContext connective,
                           LogicParser.ElementContext right, ParserRuleContext ctx) {
        Formula leftFormula = asFormula(visit(left), left);
        Formula rightFormula = asFormula(visit(right), right);
        Logical_Symbol symbol = new Logical_Symbol(connective.getText().charAt(0));
        return guard(() -> new Logical_Formula(leftFormula, symbol, rightFormula), ctx);
    }

    private Object quantified(LogicParser.QuantifierContext quantifier, String variable,
                              LogicParser.ElementContext body, ParserRuleContext ctx) {
        Variable bound = guard(() -> new Variable(variable), ctx);
        Formula formula = asFormula(visit(body), body);
        Logical_Symbol symbol = new Logical_Symbol(quantifier.getText().charAt(0));
        return guard(() -> new Existential_Formula(bound, formula, symbol), ctx);
    }

    private static Term asTerm(Object node, ParserRuleContext ctx) {
        if (node instanceof Term term) {
            return term;
        }
        throw new ParseException("expected a term but found a formula", position(ctx));
    }

    private static Formula asFormula(Object node, ParserRuleContext ctx) {
        if (node instanceof Formula formula) {
            return formula;
        }
        throw new ParseException("expected a formula but found a term", position(ctx));
    }

    /** Runs a construct factory, translating the library's validation errors. */
    private static <T> T guard(Supplier<T> factory, ParserRuleContext ctx) {
        try {
            return factory.get();
        } catch (IllegalArgumentException e) {
            throw new ParseException(e.getMessage(), position(ctx));
        }
    }

    private static int position(ParserRuleContext ctx) {
        return Math.max(ctx.getStart().getStartIndex(), 0);
    }
}
