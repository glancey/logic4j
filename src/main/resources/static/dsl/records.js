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

    // A plain Data Attribute carries a name and a type, and optionally an
    // initial_value — a starting value of its OWN type (a Number, a Date range, …),
    // e.g. discount: Percentage with initial_value 0, which rules then adjust.
    const attribute = (name, type, initialValue) => ({
        concept: "Data Attribute",
        settings: initialValue === undefined
            ? { name, type }
            : { name, type, initial_value: initialValue }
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

    // A format rule is the construct's rendering template — the single source for
    // how it prints. A placeholder {attr} is replaced by attribute `attr`: a plain
    // value prints as-is, a child node is rendered recursively, and a list is each
    // element rendered then joined by the separator given as {attr:sep} (default
    // none). The renderer (astToFormula in parse.js) interprets these, so rendering
    // lives here, once. (parse() derives from the same templates in the endgame.)
    const format = (name, template) => ({
        concept: "Data Attribute",
        settings: { name, constraint: "format", template }
    });

    // exactly one of the named attributes may be present — the optionality/xor
    // primitive. It is what lets a Data Attribute declare "type OR constraint,
    // never both", and what a generator uses to reject malformed fields.
    const exactlyOneOf = (attributes) => ({
        concept: "Data Attribute",
        settings: {
            name: `exactly one of ${attributes.join(" ")} is present`,
            constraint: "exactly one of",
            attributes
        }
    });

    // An Attribute Reference points at another attribute *by name* — never by a
    // live object. A JS object pointer would not survive JSON.stringify (it is
    // deep-copied, losing reference identity, or throws on a cycle), and the DSL
    // generator's pipeline is JSON end to end: an LLM emits it, validate() checks
    // it, generators read it. The { ref } wrapper marks the value as indirection.
    const ref = (attribute) => ({
        concept: "Attribute Reference",
        settings: { attribute: { ref: attribute } }
    });

    // --- the meta-model -----------------------------------------------------
    // records.js describes logic4j's constructs, but it is itself built from a
    // small set of concepts: every object below carries a "concept" that is one
    // of "Record Type", "Data Attribute" or "Attribute Reference". Describing
    // those concepts as record types closes the model under its own description
    // — a schema for schemas, which is the thing a DSL generator reads and
    // writes. The set is open: a new concept is a new meta record type here plus
    // one clause in validate(); nothing else in the model changes.

    // A Record Type's attributes list holds Data Attributes. A Data Attribute may be
    // defined in place, or defined once standalone and shared by several Record Types:
    // in the generated JavaScript each attribute is a `const`, and a record's
    // attributes list references those consts by name (plain reference, so the same
    // Data Attribute object appears in each record). This is NOT the Attribute
    // Reference concept — `ref`/Attribute Reference is a distinct construct, used only
    // where a value points AT an attribute, never to list a record's fields.
    const metaRecordType = recordType("Record Type", [
        attribute("name", "text"),
        attribute("attributes", "list of Data Attribute")
    ]);

    // An Attribute Reference is a named value whose settings.attribute.ref is the
    // name of some Data Attribute (see the ref() helper). It lets a rule or a
    // derived value mention a data model's attribute — e.g. the discount field.
    const attributeReference = recordType("Attribute Reference", [
        attribute("attribute", "reference to Data Attribute")
    ]);

    // A Data Attribute is polymorphic: a plain field carries a "type", while a
    // rule carries a "constraint" (plus constraint-specific fields). The xor rule
    // below states "type OR constraint, never both"; validate() enforces it by
    // interpreting the rule, so the meta-model declares the invariant once and
    // the generator honours it when checking LLM-proposed attributes.
    const dataAttribute = recordType("Data Attribute", [
        attribute("name", "text"),
        attribute("type", "text"),            // names a Record Type or a primitive
        attribute("initial_value", "value"),  // optional; a value of THIS attribute's own type
        attribute("constraint", "text"),      // present instead of type, on rules
        exactlyOneOf(["type", "constraint"]),
        oneOf("constraint", ["one of", "greater than", "size equals", "format", "exactly one of"])
    ]);

    // symbol sets. The ANTLR grammar (LogicLexer.g4) is the source of truth for
    // what actually parses: connectives ∧ ∨ → ↔ ~ and quantifiers ∀ ∃ match it,
    // and its only comparator token is EQ '='. Logical_Symbol.java additionally
    // declares LESS_THAN/GREATER_THAN, but the grammar has no </> token, so they
    // are not comparators here (< and > exist only as operations in signature.yml).
    const connectives = ["∧", "∨", "→", "↔", "~"];  // AND OR IF IFF NOT
    const quantifiers = ["∀", "∃"];                  // FOR_EACH EXISTS
    const comparatives = ["="];                      // EQ — the grammar's only comparator

    // --- Term ----------------------------------------------------------------
    // Term is a sealed interface; its only member is symbol(). The concrete
    // variants (Variable, Constant, Operation, Term_List) carry the structure.

    const term = recordType("Term", [
        attribute("symbol", "text")
    ]);

    const variable = recordType("Variable", [
        attribute("variable", "text"),
        format("the variable name", "{variable}")
    ]);

    const constant = recordType("Constant", [
        attribute("constant", "text"),
        format("the constant name", "{constant}")
    ]);

    const termList = recordType("Term_List", [
        attribute("terms", "list of Term"),
        format("the terms separated by spaces", "{terms: }")
    ]);

    const operation = recordType("Operation", [
        attribute("operator", "text"),
        attribute("arity", "Number"),
        attribute("arguments", "list of Term"),
        greaterThan("arity", 0),
        sizeEquals("arguments", "arity"),
        format("the operator then its comma-separated arguments in parentheses",
            "{operator}({arguments:, })")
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
        sizeEquals("arguments", "arity"),
        format("the relation then its comma-separated arguments in parentheses",
            "{relation}({arguments:, })")
    ]);

    // The binary template below renders a two-operand formula; unary negation
    // (connective ~, no right operand) prints as ~left and is handled in the
    // renderer, as a flat template cannot express the two shapes.
    const logical = recordType("Logical_Formula", [
        attribute("left", "Formula"),
        attribute("connective", "text"),
        attribute("right", "Formula"),
        oneOf("connective", connectives),
        format("the two formulas joined by the connective, in parentheses",
            "({left} {connective} {right})")
    ]);

    const existential = recordType("Existential_Formula", [
        attribute("quantifier", "text"),
        attribute("arity", "Number"),
        attribute("variables", "list of Variable"),
        attribute("formula", "Formula"),
        oneOf("quantifier", quantifiers),
        sizeEquals("variables", "arity"),
        format("the quantifier, its variables, then the body formula, in parentheses",
            "({quantifier}{variables}{formula})")
    ]);

    const formulaList = recordType("Formula_List", [
        attribute("formulas", "list of Formula"),
        format("the formulas separated by spaces", "{formulas: }")
    ]);

    // --- sorts & interpreted theory (reading B: typed, computed values) -------
    // FOL symbols are uninterpreted — they have no value, so nothing to compute.
    // Business knowledge needs values: numbers, dates, money, durations. SORTS
    // type the terms; the theory gives each interpreted operator a signature
    // (operand sorts -> result sort), so "exceeds"/"<"/"*" actually mean something.
    // Operators overload on operand sorts (e.g. "+" on Numbers vs Date+Duration).
    // This machinery stays OUT of `objects`, so the FOL prompt the model receives
    // does NOT grow — a business DSL ships only the sorts/operators it uses.
    const SORTS = ["Number", "Integer", "Boolean", "Date", "Duration", "Money", "Percentage", "Text"];

    const op = (symbol, operands, result) => ({ symbol, operands, result });
    const theory = [
        op("+", ["Number", "Number"], "Number"),
        op("-", ["Number", "Number"], "Number"),
        op("*", ["Number", "Number"], "Number"),
        op("/", ["Number", "Number"], "Number"),
        op("<", ["Number", "Number"], "Boolean"),
        op(">", ["Number", "Number"], "Boolean"),
        op("=", ["Number", "Number"], "Boolean"),
        op("<", ["Duration", "Duration"], "Boolean"),
        op(">", ["Duration", "Duration"], "Boolean"),
        op("<", ["Money", "Money"], "Boolean"),
        op(">", ["Money", "Money"], "Boolean"),
        op("before", ["Date", "Date"], "Boolean"),
        op("after", ["Date", "Date"], "Boolean"),
        op("+", ["Date", "Duration"], "Date")   // a date plus a span is a date
    ];

    // Typed constructs — the object language of an arithmetic/business DSL. A
    // literal carries a value of its sort; Apply is one interpreted operator over
    // two typed operands, covering both comparisons ("(rentalLength > oneWeek)")
    // and arithmetic ("(baseRate * discount)"). Its result sort comes from the
    // matching theory signature.
    const numberLiteral = recordType("Number_Literal", [
        attribute("value", "Number"),
        format("the number", "{value}")
    ]);
    const durationLiteral = recordType("Duration_Literal", [
        attribute("value", "Number"),
        attribute("unit", "text"),
        format("the amount and its unit", "{value}{unit}")
    ]);
    const dateLiteral = recordType("Date_Literal", [
        attribute("value", "text"),
        format("the date", "{value}")
    ]);
    const moneyLiteral = recordType("Money_Literal", [
        attribute("value", "Number"),
        attribute("currency", "text"),
        format("the amount with currency", "{currency}{value}")
    ]);
    const apply = recordType("Apply", [
        attribute("operator", "text"),
        attribute("left", "Term"),
        attribute("right", "Term"),
        format("the operands around the operator, in parentheses",
            "({left} {operator} {right})")
    ]);
    const typed = { numberLiteral, durationLiteral, dateLiteral, moneyLiteral, apply };

    // Two namespaces. `meta` is the schema language (how DSLs are described);
    // `objects` is the logic language this particular DSL describes. Reading B
    // (generate a DSL) works over `meta`; reading A (parse a sentence) works over
    // `objects`. `all` is their union — what the DSL-browser tab enumerates.
    const meta = { metaRecordType, dataAttribute, attributeReference };

    const objects = {
        term, variable, constant, termList, operation,
        formula, comparative, relation, logical, existential, formulaList
    };

    // `objects` (the FOL prompt) stays lean; typed constructs join only `all`, so
    // they are schema-checked and browsable but never sent in the FOL prompt.
    const all = { ...meta, ...objects, ...typed };

    // --- closure check ------------------------------------------------------
    // Prove the model is a real, self-describing schema. Three layers, each kept
    // open so the generator can grow the language:
    //   1. concept — every object's concept must be named by a meta record type;
    //   2. structure — a Data Attribute's type must resolve to a primitive or
    //      record type; an Attribute Reference's `ref` must name SOME declared Data
    //      Attribute anywhere in the model (not scoped to siblings);
    //   3. rules — the declared rules of each object's meta type are interpreted
    //      and applied to the object, so an invariant like "type OR constraint,
    //      never both" is enforced because it is declared, not hand-coded here.
    // Returns the problem list (empty when well-formed) — the meta-validator the
    // DSL generator runs over LLM-proposed record types.
    // "value" = a literal of the enclosing attribute's own declared type (used by
    // initial_value, whose concrete type is whatever that attribute's `type` names).
    const PRIMITIVES = new Set(["text", "Number", "value", ...SORTS]);  // sorts are primitive types too
    const TYPE_PREFIXES = ["list of ", "reference to "];  // X-of-Y type constructors

    // validate() checks the built-in model. A DSL (reading B) adds its own record
    // types and sorts: pass them as `extra` (a name->Record Type map) and
    // `extraSorts`, and types resolve across built-ins ∪ the DSL. With no args it
    // validates just the built-in model, as before.
    const validate = (extra = null, extraSorts = []) => {
        const problems = [];
        const universe = extra ? { ...all, ...extra } : all;
        const target = extra ?? all;   // what we actually walk (resolving against the universe)
        const typeNames = new Set(Object.values(universe).map(r => r.settings.name));
        const primitives = new Set([...PRIMITIVES, ...extraSorts]);
        const concepts = new Set(Object.values(meta).map(m => m.settings.name));
        const metaByConcept = {};
        for (const m of Object.values(meta)) metaByConcept[m.settings.name] = m;

        // every Data Attribute name anywhere in the model — an Attribute Reference's
        // `ref` must name one of these (any Data Attribute, not just a sibling).
        // Definitions come from two places: Data Attributes nested in a record's
        // attributes list, AND Data Attributes declared standalone at the top level
        // (a shared attribute many Record Types can reference by name).
        const attrNames = new Set();
        for (const rec of Object.values(universe)) {
            if (rec.concept === "Data Attribute") attrNames.add(rec.settings.name);
            for (const a of (rec.settings.attributes ?? []))
                if (a.concept === "Data Attribute") attrNames.add(a.settings.name);
        }

        const baseType = type => {
            for (const p of TYPE_PREFIXES)
                if (type.startsWith(p)) return type.slice(p.length);
            return type;
        };
        const resolves = type => {
            const t = baseType(type);
            return primitives.has(t) || typeNames.has(t);
        };
        const present = (settings, name) => settings[name] !== undefined;

        // interpret the rules declared on an object's meta type (layer 3). Only
        // the rule kinds the meta types actually use are handled; a new rule kind
        // is a new clause here. Rules reference attributes by name within settings.
        const applyRules = (obj, where) => {
            const metaType = metaByConcept[obj.concept];
            if (!metaType) return;
            for (const spec of metaType.settings.attributes) {
                const s = spec.settings;
                if (s.constraint === "exactly one of") {
                    const n = s.attributes.filter(a => present(obj.settings, a)).length;
                    if (n !== 1)
                        problems.push(`${where}: exactly one of ${s.attributes.join("/")} must be present, found ${n}`);
                } else if (s.constraint === "one of") {
                    const v = obj.settings[s.attribute];
                    if (present(obj.settings, s.attribute) && !s.values.includes(v))
                        problems.push(`${where}: ${s.attribute} "${v}" is not one of ${s.values.join(", ")}`);
                }
            }
        };

        // layers 1 + 2 per concept; adding a concept adds a meta type and a case
        const check = (obj, recordName) => {
            const label = `${recordName}.${obj.settings?.name ?? obj.settings?.attribute?.ref ?? "?"}`;
            if (!concepts.has(obj.concept)) {
                problems.push(`${label}: unknown concept "${obj.concept}"`);
                return;
            }
            if (obj.concept === "Data Attribute") {
                const { type, initial_value } = obj.settings;
                if (type !== undefined && !resolves(type))
                    problems.push(`${label}: type "${type}" resolves to no primitive or record type`);
                // a derived initial value is itself a concept object (e.g. an
                // Attribute Reference) — recurse so it is certified wherever it appears
                if (initial_value && typeof initial_value === "object" && initial_value.concept)
                    check(initial_value, label);
            } else if (obj.concept === "Attribute Reference") {
                const target = obj.settings.attribute?.ref;
                if (typeof target !== "string")
                    problems.push(`${label}: Attribute Reference must name its target by string, got ${typeof target}`);
                else if (!attrNames.has(target))
                    problems.push(`${label}: Attribute Reference "${target}" names no Data Attribute`);
            }
            applyRules(obj, label);
        };

        for (const [key, record] of Object.entries(target)) {
            if (record.concept === "Record Type") {
                for (const attr of record.settings.attributes) check(attr, record.settings.name);
            } else if (record.concept === "Data Attribute") {
                // a shared Data Attribute defined standalone, so other Record Types
                // can carry an Attribute Reference to it in their attributes list
                check(record, key);
            } else {
                problems.push(`${key}: top-level object is not a Record Type or Data Attribute`);
            }
        }
        return problems;
    };

    const problems = validate();
    if (problems.length > 0) {
        console.error("records.js is not a well-formed schema:\n" + problems.join("\n"));
    }

    // Sort-check a typed-construct instance: infer each term's sort and confirm
    // every operator is applied to operands some theory signature allows. Returns
    // { sort, problems } — the seed of the typed certifier/evaluator that replaces
    // the truth table for arithmetic DSLs (a truth table can't enumerate Numbers).
    // (An Attribute Reference would resolve to its attribute's declared sort; left
    // out of this sketch.)
    // Sort-check a typed instance against built-ins ∪ a DSL's own sorts/theory
    // (pass the `dsl`; omit it to use just the built-in theory).
    const typeCheck = (node, dsl = null) => {
        const problems = [];
        const sorts = dsl?.sorts?.length ? [...SORTS, ...dsl.sorts] : SORTS;
        const sigs = dsl?.theory?.length ? [...theory, ...dsl.theory] : theory;
        // A literal's sort is read from its name by convention — "<Sort>_Literal"
        // denotes the sort "<Sort>" (it must be a declared sort). So a new scalar
        // type needs only a sort entry, its operator signatures, and a
        // conventionally-named literal — typeCheck itself never changes.
        const litSort = (type) => {
            const m = /^(.+)_Literal$/.exec(type ?? "");
            return m && sorts.includes(m[1]) ? m[1] : null;
        };
        const sortOf = (n) => {
            if (n == null || typeof n !== "object") return null;
            const lit = litSort(n.type);
            if (lit) return lit;
            if (n.type === "Apply") {
                const l = sortOf(n.left), r = sortOf(n.right);
                const sig = sigs.find(s => s.symbol === n.operator
                    && s.operands[0] === l && s.operands[1] === r);
                if (!sig) {
                    problems.push(`operator "${n.operator}" has no signature for (${l}, ${r})`);
                    return null;
                }
                return sig.result;
            }
            problems.push(`cannot determine the sort of "${n?.type ?? typeof n}"`);
            return null;
        };
        return { sort: sortOf(node), problems };
    };

    // --- a DSL as a saved value (reading B) ---------------------------------
    // The unit the user builds and saves to a file. It grows from plain-English
    // rules: the model proposes the TYPES (domain entities, e.g. "rental period")
    // and RELATIONS (predicates, e.g. "contains") each rule uses, the user
    // confirms them, and they accumulate here. A relation's `of` lists the types
    // (or built-in sorts) it relates. All JSON — references are by name.
    const emptyDsl = (name) => ({ name, types: [], relations: [], rules: [] });

    // Certify an elicited DSL: every relation's argument types must be a known
    // type or a built-in sort, and every rule may reference only declared types
    // and relations. Returns the problem list (empty when consistent).
    const validateDsl = (dsl) => {
        const problems = [];
        const types = new Set([...(dsl.types ?? []), ...SORTS]);
        const relations = new Set((dsl.relations ?? []).map(r => r.name));
        (dsl.relations ?? []).forEach(rel => {
            (rel.of ?? []).forEach(t => {
                if (!types.has(t))
                    problems.push(`relation "${rel.name}": argument type "${t}" is not a known type`);
            });
        });
        (dsl.rules ?? []).forEach((rule, i) => {
            (rule.types ?? []).forEach(t => {
                if (!types.has(t)) problems.push(`rule ${i + 1}: uses undeclared type "${t}"`);
            });
            (rule.relations ?? []).forEach(name => {
                if (!relations.has(name)) problems.push(`rule ${i + 1}: uses undeclared relation "${name}"`);
            });
        });
        return problems;
    };

    // `all` is the pure map of record types the DSL-browser tab enumerates (the
    // two meta types included — they are real, browsable record types). The
    // `meta`/`objects` groups and validate are attached non-enumerably so
    // Object.entries/values and JSON.stringify over `records` still see only the
    // record types; callers that want a group reach for it by name.
    // `build` exposes the constructors a DSL generator uses to assemble new
    // record types (reading B) — the same ones that built the model above.
    const build = { recordType, attribute, oneOf, greaterThan, sizeEquals, format, exactlyOneOf, ref };

    Object.defineProperty(all, "meta", { value: meta, enumerable: false });
    Object.defineProperty(all, "objects", { value: objects, enumerable: false });
    Object.defineProperty(all, "typed", { value: typed, enumerable: false });
    Object.defineProperty(all, "sorts", { value: SORTS, enumerable: false });
    Object.defineProperty(all, "theory", { value: theory, enumerable: false });
    Object.defineProperty(all, "build", { value: build, enumerable: false });
    Object.defineProperty(all, "validate", { value: validate, enumerable: false });
    Object.defineProperty(all, "typeCheck", { value: typeCheck, enumerable: false });
    Object.defineProperty(all, "emptyDsl", { value: emptyDsl, enumerable: false });
    Object.defineProperty(all, "validateDsl", { value: validateDsl, enumerable: false });
    return all;
})();

// also expose it on the global object so ES modules (e.g. parse/parse.js) can read it
globalThis.records = records;
