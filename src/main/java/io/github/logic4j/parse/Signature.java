package io.github.logic4j.parse;

import io.github.logic4j.constructs.Comparative_Formula;
import io.github.logic4j.constructs.Constant;
import io.github.logic4j.constructs.Existential_Formula;
import io.github.logic4j.constructs.Logical_Formula;
import io.github.logic4j.constructs.Operation;
import io.github.logic4j.constructs.Relation;
import io.github.logic4j.constructs.Term_List;
import io.github.logic4j.constructs.Variable;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.yaml.snakeyaml.Yaml;

/**
 * The fixed first-order-logic signature the application recognises. Only these
 * operation, constant and relation symbols may appear in a construct; variables,
 * equality, the connectives and the quantifiers are always allowed.
 *
 * <p>The operation, constant and relation symbols are loaded once from the
 * {@value #RESOURCE} classpath resource.</p>
 */
public final class Signature {

    /** A symbol together with its arity. */
    public record SymbolDef(String symbol, int arity) {
    }

    /** The classpath resource defining the operation, constant and relation symbols. */
    private static final String RESOURCE = "/signature.yml";

    private static final Config CONFIG = load();

    public static final List<SymbolDef> OPERATIONS = CONFIG.operations();

    public static final List<String> CONSTANTS = CONFIG.constants();

    /** Relation symbols are variadic: each takes {@link #RELATION_MIN_ARITY} or more arguments. */
    public static final List<String> RELATIONS = CONFIG.relations();

    /** The fewest arguments a relation may take. */
    public static final int RELATION_MIN_ARITY = CONFIG.relationMinArity();

    private static final Map<String, Integer> OPERATION_ARITY = arityMap(OPERATIONS);

    private Signature() {
    }

    /** The symbols loaded from {@link #RESOURCE}. */
    private record Config(List<SymbolDef> operations, List<String> constants,
                          List<String> relations, int relationMinArity) {
    }

    @SuppressWarnings("unchecked")
    private static Config load() {
        try (InputStream in = Signature.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("missing signature configuration: " + RESOURCE);
            }
            Map<String, Object> root = new Yaml().load(in);
            List<SymbolDef> operations = ((List<Map<String, Object>>) root.get("operations")).stream()
                    .map(m -> new SymbolDef((String) m.get("symbol"), (Integer) m.get("arity")))
                    .toList();
            List<String> constants = List.copyOf((List<String>) root.get("constants"));
            List<String> relations = List.copyOf((List<String>) root.get("relations"));
            int relationMinArity = (Integer) root.get("relationMinArity");
            return new Config(operations, constants, relations, relationMinArity);
        } catch (IOException e) {
            throw new IllegalStateException("failed to read " + RESOURCE, e);
        }
    }

    private static Map<String, Integer> arityMap(List<SymbolDef> defs) {
        return defs.stream().collect(Collectors.toMap(SymbolDef::symbol, SymbolDef::arity));
    }

    /** @return {@code true} if {@code name} is a defined relation symbol. */
    static boolean isRelationName(String name) {
        return RELATIONS.contains(name);
    }

    /**
     * Validates that every operation, constant and relation symbol used in the
     * given term or formula belongs to this signature with the correct arity.
     *
     * @param node a parsed {@code Term} or {@code Formula}
     * @throws IllegalArgumentException if an undefined or wrong-arity symbol is used
     */
    static void validate(Object node) {
        switch (node) {
            case Variable ignored -> { }
            case Constant constant -> requireConstant(constant.symbol());
            case Operation operation -> {
                requireOperation(operation.operator().symbol(), operation.operator().arity());
                operation.arguments().terms().forEach(Signature::validate);
            }
            case Relation relation -> {
                requireRelation(relation.relation().symbol(), relation.relation().arity());
                relation.arguments().terms().forEach(Signature::validate);
            }
            case Comparative_Formula comparative -> {
                validate(comparative.left());
                validate(comparative.right());
            }
            case Logical_Formula logical -> {
                validate(logical.left());
                if (logical.right() != null) {
                    validate(logical.right());
                }
            }
            case Existential_Formula existential -> validate(existential.formula());
            case Term_List list -> list.terms().forEach(Signature::validate);
            case null -> throw new IllegalArgumentException("construct must not be null");
            default -> throw new IllegalArgumentException(
                    "unsupported construct: " + node.getClass().getSimpleName());
        }
    }

    private static void requireConstant(String symbol) {
        if (!CONSTANTS.contains(symbol)) {
            throw new IllegalArgumentException(
                    "\"" + symbol + "\" is not a defined constant; allowed: " + CONSTANTS);
        }
    }

    private static void requireOperation(String symbol, int arity) {
        Integer defined = OPERATION_ARITY.get(symbol);
        if (defined == null) {
            throw new IllegalArgumentException("\"" + symbol + "\" is not a defined operation");
        }
        if (defined != arity) {
            throw new IllegalArgumentException(
                    "operation \"" + symbol + "\" has arity " + defined + ", not " + arity);
        }
    }

    private static void requireRelation(String symbol, int arity) {
        if (!RELATIONS.contains(symbol)) {
            throw new IllegalArgumentException("\"" + symbol + "\" is not a defined relation");
        }
        if (arity < RELATION_MIN_ARITY) {
            throw new IllegalArgumentException(
                    "relation \"" + symbol + "\" takes at least " + RELATION_MIN_ARITY
                            + " arguments, not " + arity);
        }
    }
}
