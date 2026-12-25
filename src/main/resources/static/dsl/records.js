// The record types below describe the logic4j constructs (see the Java types in
// io.github.logic4j.constructs). Loaded as a browser script by index.html; it
// defines `records` for dsl.js to render.
const records = (() => {

    // --- DSL builders --------------------------------------------------------

    const recordType = (name, attributes) => ({
        concept: "Record Type",
        settings: { name, attributes }
    });

    const attribute = (name, type) => ({
        concept: "Data Attribute",
        settings: { name, type }
    });

    // an attribute whose type is another record (an AST reference, cf. common/ast.js)
    const ref = (record) => ({ ref: record });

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

    const operation = recordType("Operation", [
        attribute("operator", "text"),
        attribute("arguments", ref(termList))
    ]);

    // --- Formula -------------------------------------------------------------
    // Formula is also a sealed interface guaranteeing only symbol(); its variants
    // are Comparative_Formula, Relation, Logical_Formula, Existential_Formula and
    // Formula_List.

    const formula = recordType("Formula", [
        attribute("symbol", "text")
    ]);

    const comparative = recordType("Comparative_Formula", [
        attribute("left", ref(term)),
        attribute("right", ref(term))
    ]);

    const relation = recordType("Relation", [
        attribute("relation", "text"),
        attribute("arguments", ref(termList))
    ]);

    const logical = recordType("Logical_Formula", [
        attribute("left", ref(formula)),
        attribute("connective", "text"),
        attribute("right", ref(formula))
    ]);

    const existential = recordType("Existential_Formula", [
        attribute("variable", ref(variable)),
        attribute("formula", ref(formula)),
        attribute("quantifier", "text")
    ]);

    const formulaList = recordType("Formula_List", [
        attribute("formulas", "list")
    ]);

    return {
        term, variable, constant, termList, operation,
        formula, comparative, relation, logical, existential, formulaList
    };
})();
