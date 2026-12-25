// The record types below describe the logic4j constructs (see the Java types in
// io.github.logic4j.constructs). Loaded as a browser script by index.html; it
// defines `records` for dsl.js to render.
const records = (() => {

    // --- DSL builders --------------------------------------------------------

    const recordType = (name, attributes, rules) => ({
        concept: "Record Type",
        settings: rules ? { name, attributes, rules } : { name, attributes }
    });

    const attribute = (name, type) => ({
        concept: "Data Attribute",
        settings: { name, type }
    });

    // an attribute whose type is another record (an AST reference, cf. common/ast.js)
    const ref = (record) => ({ ref: record });

    // a rule constraining an attribute's value to a fixed set
    const oneOf = (attr, values) => ({
        concept: "Rule",
        settings: {
            name: `${attr.settings.name} must be one of the allowed symbols`,
            constraint: "one of",
            attribute: ref(attr),
            values
        }
    });

    // a rule constraining a numeric attribute to be greater than a value
    const greaterThan = (attr, value) => ({
        concept: "Rule",
        settings: {
            name: `${attr.settings.name} must be greater than ${value}`,
            constraint: "greater than",
            attribute: ref(attr),
            value
        }
    });

    // a rule requiring a list attribute to hold exactly a count attribute's many items
    const sizeEquals = (listAttr, countAttr) => ({
        concept: "Rule",
        settings: {
            name: `${listAttr.settings.name} must contain ${countAttr.settings.name} item(s)`,
            constraint: "size equals",
            attribute: ref(listAttr),
            count: ref(countAttr)
        }
    });

    // a rule describing how a record renders
    const format = (name, template) => ({
        concept: "Rule",
        settings: {
            name,
            constraint: "format",
            template
        }
    });

    // the logical connectives, mirroring io.github.logic4j.primitives.Logical_Symbol
    // (AND ∧, OR ∨, IF →, IFF ↔, NOT ~) — the set Logical_Formula allows
    const connectives = ["∧", "∨", "→", "↔", "~"];

    // the quantifier symbols, mirroring io.github.logic4j.primitives.Logical_Symbol
    // (FOR_EACH ∀, EXISTS ∃) — the set Existential_Formula allows
    const quantifiers = ["∀", "∃"];

    // the comparative symbols Comparative_Formula allows; "=" mirrors
    // io.github.logic4j.primitives.Logical_Symbol (EQUALS), the rest extend it
    const comparatives = ["=", "<", ">"];

    // --- Term ----------------------------------------------------------------
    // Term is a sealed interface; its only member is symbol(). The concrete
    // variants (Variable, Constant, Operation, Term_List) carry the structure.

    const term = recordType("Term", [
        attribute("symbol", "text")
    ]);

    const variable = recordType("Variable", [
        attribute("variable", "text")
    ]);

    const constant = recordType("Constant", [
        attribute("constant", "text")
    ]);

    const termList = recordType("Term_List", [
        attribute("terms", "list")
    ]);

    const operationArityAttribute = attribute("arity", "Number");
    const operationArgumentsAttribute = attribute("arguments", ref(termList));

    const operation = recordType("Operation", [
        attribute("operator", "text"),
        operationArityAttribute,
        operationArgumentsAttribute
    ], [
        sizeEquals(operationArgumentsAttribute, operationArityAttribute)
    ]);

    // --- Formula -------------------------------------------------------------
    // Formula is also a sealed interface guaranteeing only symbol(); its variants
    // are Comparative_Formula, Relation, Logical_Formula, Existential_Formula and
    // Formula_List.

    const formula = recordType("Formula", [
        attribute("symbol", "text")
    ]);

    const comparatorAttribute = attribute("comparator", "text");

    const comparative = recordType("Comparative_Formula", [
        attribute("left", ref(term)),
        comparatorAttribute,
        attribute("right", ref(term))
    ], [
        oneOf(comparatorAttribute, comparatives),
        format(
            "rendered as two term names separated by one comparative symbol, "
                + "surrounded by parentheses",
            "({left} {comparator} {right})"
        )
    ]);

    const arityAttribute = attribute("arity", "Number");
    const relationArgumentsAttribute = attribute("arguments", ref(termList));

    const relation = recordType("Relation", [
        attribute("relation", "text"),
        arityAttribute,
        relationArgumentsAttribute
    ], [
        greaterThan(arityAttribute, 0),
        sizeEquals(relationArgumentsAttribute, arityAttribute)
    ]);

    const connectiveAttribute = attribute("connective", "text");

    const logical = recordType("Logical_Formula", [
        attribute("left", ref(formula)),
        connectiveAttribute,
        attribute("right", ref(formula))
    ], [
        oneOf(connectiveAttribute, connectives)
    ]);

    const quantifierAttribute = attribute("quantifier", "text");
    const existentialArityAttribute = attribute("arity", "Number");
    const variablesAttribute = attribute("variables", "list");

    const existential = recordType("Existential_Formula", [
        quantifierAttribute,
        existentialArityAttribute,
        variablesAttribute,
        attribute("formula", ref(formula))
    ], [
        oneOf(quantifierAttribute, quantifiers),
        sizeEquals(variablesAttribute, existentialArityAttribute),
        format(
            "rendered as the quantifier, the record-type name, then the "
                + "comma-separated variables in parentheses",
            "{quantifier}{name}({variables})"
        )
    ]);

    const formulaList = recordType("Formula_List", [
        attribute("formulas", "list")
    ]);

    return {
        term, variable, constant, termList, operation,
        formula, comparative, relation, logical, existential, formulaList
    };
})();
