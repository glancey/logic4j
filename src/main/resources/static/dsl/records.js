// The record types below describe the logic4j constructs (see the Java types in
// io.github.logic4j.constructs). Loaded as a browser script by index.html; it
// defines `records` for dsl.js to render and parse.js to parse against.
//
// A Record Type's settings is just { name, attributes }. The attributes list
// holds plain data attributes AND rules — a rule is simply another attribute
// that constrains the record. Attribute types are strings; a type naming
// another record type (e.g. "Term", "list of Formula") denotes a child node.
const records = (() => {

    const recordType = (name, attributes) => ({
        concept: "Record Type",
        settings: { name, attributes }
    });

    const attribute = (name, type) => ({
        concept: "Data Attribute",
        settings: { name, type }
    });

    // rules — each is just another Data Attribute in the list, carrying a
    // "constraint" (instead of a "type") and referring to the constrained
    // attribute(s) by name

    const oneOf = (attribute, values) => ({
        concept: "Data Attribute",
        settings: {
            name: `${attribute} is one of ${values.join(" ")}`,
            constraint: "one of",
            attribute,
            values
        }
    });

    const greaterThan = (attribute, value) => ({
        concept: "Data Attribute",
        settings: {
            name: `${attribute} is greater than ${value}`,
            constraint: "greater than",
            attribute,
            value
        }
    });

    const sizeEquals = (list, count) => ({
        concept: "Data Attribute",
        settings: {
            name: `${list} contains ${count} item(s)`,
            constraint: "size equals",
            list,
            count
        }
    });

    const format = (name, template) => ({
        concept: "Data Attribute",
        settings: { name, constraint: "format", template }
    });

    // symbol sets, mirroring io.github.logic4j.primitives.Logical_Symbol
    const connectives = ["∧", "∨", "→", "↔", "~"];  // AND OR IF IFF NOT
    const quantifiers = ["∀", "∃"];                  // FOR_EACH EXISTS
    const comparatives = ["=", "<", ">"];            // EQUALS and extensions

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
        attribute("terms", "list of Term")
    ]);

    const operation = recordType("Operation", [
        attribute("operator", "text"),
        attribute("arity", "Number"),
        attribute("arguments", "list of Term"),
        greaterThan("arity", 0),
        sizeEquals("arguments", "arity")
    ]);

    // --- Formula -------------------------------------------------------------
    // Formula is also a sealed interface guaranteeing only symbol(); its variants
    // are Comparative_Formula, Relation, Logical_Formula, Existential_Formula and
    // Formula_List.

    const formula = recordType("Formula", [
        attribute("symbol", "text")
    ]);

    const comparative = recordType("Comparative_Formula", [
        attribute("left", "Term"),
        attribute("comparator", "text"),
        attribute("right", "Term"),
        oneOf("comparator", comparatives),
        format("two term names separated by one comparative symbol in parentheses",
            "({left} {comparator} {right})")
    ]);

    const relation = recordType("Relation", [
        attribute("relation", "text"),
        attribute("arity", "Number"),
        attribute("arguments", "list of Term"),
        greaterThan("arity", 0),
        sizeEquals("arguments", "arity")
    ]);

    const logical = recordType("Logical_Formula", [
        attribute("left", "Formula"),
        attribute("connective", "text"),
        attribute("right", "Formula"),
        oneOf("connective", connectives)
    ]);

    const existential = recordType("Existential_Formula", [
        attribute("quantifier", "text"),
        attribute("arity", "Number"),
        attribute("variables", "list of Variable"),
        attribute("formula", "Formula"),
        oneOf("quantifier", quantifiers),
        sizeEquals("variables", "arity"),
        format("the quantifier, the record-type name, then the comma-separated variables in parentheses",
            "{quantifier}{name}({variables})")
    ]);

    const formulaList = recordType("Formula_List", [
        attribute("formulas", "list of Formula")
    ]);

    return {
        term, variable, constant, termList, operation,
        formula, comparative, relation, logical, existential, formulaList
    };
})();

// also expose it on the global object so ES modules (e.g. parse/parse.js) can read it
globalThis.records = records;
