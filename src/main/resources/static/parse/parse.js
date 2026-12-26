// Wire the Parse tab's form to an Ollama server using the official ollama JS
// library (browser build, loaded as an ES module from a CDN). Submitting sends
// the input text as a chat message, validates the returned AST against the
// record-type rules, and re-prompts the model to self-correct when it's invalid.
import { Ollama } from 'https://esm.sh/ollama/browser';

const HOST = 'http://192.168.86.144:11434';
const MODEL = 'gemma4:12b';
const MAX_ATTEMPTS = 3;
const SYSTEM_PROMPT = `You parse an English sentence into an abstract-syntax tree (AST) built from the record types defined below (from records.js).

Respond with ONLY the AST as JSON, no prose or code fences. Each node is an object with a "type" field naming its record type (e.g. "Existential_Formula", "Relation", "Variable") plus one field per attribute of that type, nested to represent the whole sentence. Honour the rules (allowed symbols, arity, list sizes).

Use concrete types only — "Term" and "Formula" are abstract; pick a variant such as Variable, Constant, Relation, Comparative_Formula, Logical_Formula or Existential_Formula.

Use the universal quantifier "∀" for "all"/"every"/"each", and the existential "∃" for "some"/"there is"/"there exists". "All A are B" means ∀x(A(x) → B(x)); an adjective or noun like "small" or "baby" is a unary Relation, not a Comparative_Formula.

If the sentence cannot be parsed, do NOT guess. Instead respond with ONLY this JSON: {"type":"Clarification","suggestion":"<a rephrasing>"}. The suggestion must be a concrete example sentence in plain English that is close to what the user wrote and that you CAN parse — e.g. "All cats are animals" or "Some dogs are friendly". Do not use technical terms (never say AST, formula, quantifier, relation, predicate or record type) and do not give instructions; just give the example sentence.

Example — "Every dog barks" parses to:
{"type":"Existential_Formula","quantifier":"∀","arity":1,"variables":[{"type":"Variable","variable":"x"}],"formula":{"type":"Logical_Formula","left":{"type":"Relation","relation":"dog","arity":1,"arguments":[{"type":"Variable","variable":"x"}]},"connective":"→","right":{"type":"Relation","relation":"bark","arity":1,"arguments":[{"type":"Variable","variable":"x"}]}}}

Compound sentences join their parts with a Logical_Formula. Example — "Every dog barks and every cat sleeps" parses to:
{"type":"Logical_Formula","left":{"type":"Existential_Formula","quantifier":"∀","arity":1,"variables":[{"type":"Variable","variable":"x"}],"formula":{"type":"Logical_Formula","left":{"type":"Relation","relation":"dog","arity":1,"arguments":[{"type":"Variable","variable":"x"}]},"connective":"→","right":{"type":"Relation","relation":"bark","arity":1,"arguments":[{"type":"Variable","variable":"x"}]}}},"connective":"∧","right":{"type":"Existential_Formula","quantifier":"∀","arity":1,"variables":[{"type":"Variable","variable":"y"}],"formula":{"type":"Logical_Formula","left":{"type":"Relation","relation":"cat","arity":1,"arguments":[{"type":"Variable","variable":"y"}]},"connective":"→","right":{"type":"Relation","relation":"sleep","arity":1,"arguments":[{"type":"Variable","variable":"y"}]}}}}

The record types:`;

// the concrete variants of each sealed interface
const TERM_TYPES = ['Variable', 'Constant', 'Operation', 'Term_List'];
const FORMULA_TYPES = ['Comparative_Formula', 'Relation', 'Logical_Formula', 'Existential_Formula', 'Formula_List'];

// the sealed-interface umbrella types cannot be instantiated directly
const ABSTRACT_TYPES = ['Term', 'Formula'];

// Logical_Formula's right operand is absent only for the unary negation "~"
const NOT = '~';

const isListType = (type) => type === 'list' || type.startsWith('list of ');
const listElementType = (type) => type.startsWith('list of ') ? type.slice('list of '.length) : null;

// does a node of `actual` type satisfy an attribute declared as `expected`?
function kindMatches(expected, actual) {
    if (expected === 'Term') return TERM_TYPES.includes(actual);
    if (expected === 'Formula') return FORMULA_TYPES.includes(actual);
    return expected === actual;
}

// the concrete variant names acceptable for an expected/abstract kind
function concreteVariants(kind) {
    if (kind === 'Term') return TERM_TYPES.join(', ');
    if (kind === 'Formula') return FORMULA_TYPES.join(', ');
    return kind;
}

const ollama = new Ollama({ host: HOST });

// Rewrite a compound sentence so the model sees both the grouping and the
// connectives explicitly, e.g. "A and if B then C" -> "(A) ∧ ((B) → (C))". Each
// connective word becomes its logical symbol and every clause is parenthesised,
// with the nesting kept balanced. Longer phrases first so "if and only if" wins
// over "and"; \b word boundaries avoid matching inside other words.
const CONNECTIVE_WORDS = [
    [/\bif,? and only if\b/gi, '↔'],
    [/\biff\b/gi, '↔'],
    [/\bimplies\b/gi, '→'],
    [/\bbut\b/gi, '∧'],
    [/\band\b/gi, '∧'],
    [/\bor\b/gi, '∨'],
];

// "if X then Y" is the implication X → Y, bracketed so it stays a single clause
const IF_THEN = /\bif\b\s+(.+?)\s+\bthen\b\s+(.+)/i;

// the binary connective symbols that join two clauses
const BINARY = new Set(['∧', '∨', '→', '↔']);

function groupClauses(text) {
    let s = text.replace(IF_THEN, (_, x, y) => `(${x.trim()} → ${y.trim()})`);
    for (const [pattern, symbol] of CONNECTIVE_WORDS) s = s.replace(pattern, symbol);
    return parenthesize(s).replace(/\s+/g, ' ').trim();
}

// Parenthesise every clause joined by a top-level connective, recursing into
// clauses that are already bracketed. Atomic text is returned unchanged.
function parenthesize(s) {
    s = s.trim();
    while (isWrapped(s)) s = s.slice(1, -1).trim();
    const parts = splitTopLevel(s);
    if (parts.length === 1) return s;
    return parts
        .map((part, i) => (i % 2 === 0 ? `(${parenthesize(part)})` : part))
        .join(' ');
}

// Split at top-level (unbracketed) connective symbols, returning an alternating
// list of clause, symbol, clause, … (a single-element list when there are none).
function splitTopLevel(s) {
    const parts = [];
    let depth = 0, current = '';
    for (const ch of s) {
        if (ch === '(') { depth++; current += ch; }
        else if (ch === ')') { depth--; current += ch; }
        else if (depth === 0 && BINARY.has(ch)) { parts.push(current, ch); current = ''; }
        else current += ch;
    }
    parts.push(current);
    return parts;
}

// is the whole string a single bracketed group, e.g. "(a ∧ (b))"?
function isWrapped(s) {
    if (!s.startsWith('(') || !s.endsWith(')')) return false;
    let depth = 0;
    for (let i = 0; i < s.length; i++) {
        if (s[i] === '(') depth++;
        else if (s[i] === ')' && --depth === 0) return i === s.length - 1;
    }
    return false;
}

const form = document.getElementById('parseForm');
const input = document.getElementById('parseInput');
const thinking = document.getElementById('parseThinking');
const output = document.getElementById('parseOutput');
const toggle = document.getElementById('parseToggle');
const truthButton = document.getElementById('parseTruth');
const table = document.getElementById('parseTable');

// the last successfully parsed AST, and whether to show it as JSON vs a tree
let currentAst = null;
let showJson = false;

toggle.addEventListener('click', () => {
    showJson = !showJson;
    renderResult();
});

// evaluate the AST's truth table server-side (Validator.java, via /api/truth-table)
truthButton.addEventListener('click', async () => {
    if (!currentAst) return;
    table.textContent = 'Evaluating…';
    try {
        // AST symbols can be any string, but the parser only accepts the signature's
        // defined symbols — map onto those for the evaluation, then restore originals.
        const signature = await getSignature();
        const { clone, reverse, shortage } = adaptSymbols(currentAst, signature);
        if (shortage) {
            table.textContent =
                `Can't build a truth table — the sentence uses more distinct ${shortage} `
                + 'than the signature defines.';
            return;
        }
        const restore = makeRestore(reverse);
        const res = await fetch('/api/truth-table', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ input: astToFormula(clone) }),
        });
        const data = await res.json();
        table.innerHTML = data.valid
            ? renderTruthTable(data, restore)
            : `No truth table — ${escapeHtml(restore(data.error))}`;
    } catch (err) {
        table.textContent = 'Request failed: ' + (err?.message ?? err);
    }
});

// render the current AST in the chosen view and update the toggle label
function renderResult() {
    output.textContent = showJson ? JSON.stringify(currentAst, null, 2) : renderAst(currentAst);
    toggle.textContent = showJson ? 'Show tree' : 'Show JSON';
}

// the formula string of an AST node, mirroring the Java symbol() renderings
function astToFormula(n) {
    switch (n.type) {
        case 'Variable': return n.variable;
        case 'Constant': return n.constant;
        case 'Operation': return `${n.operator}(${(n.arguments ?? []).map(astToFormula).join(', ')})`;
        case 'Relation': return `${n.relation}(${(n.arguments ?? []).map(astToFormula).join(', ')})`;
        case 'Comparative_Formula':
            return `(${astToFormula(n.left)} ${n.comparator} ${astToFormula(n.right)})`;
        case 'Logical_Formula':
            return n.right == null
                ? `${n.connective}${astToFormula(n.left)}`
                : `(${astToFormula(n.left)} ${n.connective} ${astToFormula(n.right)})`;
        case 'Existential_Formula':
            return `(${n.quantifier}${(n.variables ?? []).map(v => v.variable).join('')}${astToFormula(n.formula)})`;
        case 'Term_List': return (n.terms ?? []).map(astToFormula).join(' ');
        case 'Formula_List': return (n.formulas ?? []).map(astToFormula).join(' ');
        default: return '';
    }
}

// build the truth-table HTML from the /api/truth-table response, restoring the
// original (multi-character) symbols in the atom and formula headings
function renderTruthTable(data, restore) {
    const head = data.atoms.map(a => `<th>${escapeHtml(restore(a))}</th>`).join('')
        + `<th>${escapeHtml(restore(data.symbol))}</th>`;
    const body = data.rows.map(row => {
        const cells = row.values.map(v => `<td>${escapeHtml(v)}</td>`).join('');
        return `<tr>${cells}<td class="result">${escapeHtml(row.result)}</td></tr>`;
    }).join('');
    return `<table><thead><tr>${head}</tr></thead><tbody>${body}</tbody></table>`;
}

function escapeHtml(s) {
    return String(s).replace(/[&<>]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;' }[c]));
}

// The signature of defined symbols, loaded once from the server (reflects
// signature.yml). Variables, equality, connectives and quantifiers are always allowed.
let signaturePromise = null;
function getSignature() {
    if (!signaturePromise) {
        signaturePromise = fetch('/api/admin/signature').then(r => r.json());
    }
    return signaturePromise;
}

// Clone the AST, renaming each relation / constant / operation symbol to one the
// signature defines (relations R/S/T, constants P/Q/X/Z, operations by matching
// arity), leaving variables untouched. Validation only cares that symbols are
// defined and distinct, so the stand-ins preserve the formula's truth structure.
// Returns the clone, a placeholder→original map, and a `shortage` kind if the
// signature runs out of symbols.
function adaptSymbols(ast, signature) {
    const relations = [...signature.relations];
    const constants = [...signature.constants];
    const operations = new Map();   // arity -> [symbol, ...]
    for (const op of signature.operations) {
        if (!operations.has(op.arity)) operations.set(op.arity, []);
        operations.get(op.arity).push(op.symbol);
    }

    const forward = new Map();       // "kind:name" -> placeholder
    const reverse = new Map();       // placeholder -> original name
    let shortage = null;

    function take(pool, key, name, kind) {
        if (forward.has(key)) return forward.get(key);
        if (!pool || pool.length === 0) { shortage ??= kind; return name; }
        const symbol = pool.shift();
        forward.set(key, symbol);
        reverse.set(symbol, name);
        return symbol;
    }

    function clone(node) {
        if (node == null || typeof node !== 'object') return node;
        const copy = { ...node };
        if (node.type === 'Relation') {
            copy.relation = take(relations, `R:${node.relation}`, node.relation, 'relations');
        } else if (node.type === 'Constant') {
            copy.constant = take(constants, `C:${node.constant}`, node.constant, 'constants');
        } else if (node.type === 'Operation') {
            copy.operator = take(operations.get(node.arity), `O${node.arity}:${node.operator}`,
                node.operator, `arity-${node.arity} operations`);
        }
        for (const key of ['left', 'right', 'formula']) {
            if (node[key] != null) copy[key] = clone(node[key]);
        }
        for (const key of ['arguments', 'variables', 'terms', 'formulas']) {
            if (Array.isArray(node[key])) copy[key] = node[key].map(clone);
        }
        return copy;
    }

    return { clone: clone(ast), reverse, shortage };
}

// a function that swaps placeholder characters back to their original symbols
function makeRestore(reverse) {
    if (reverse.size === 0) return s => s;
    const chars = [...reverse.keys()].join('').replace(/[-\]\\^]/g, '\\$&');
    const re = new RegExp(`[${chars}]`, 'g');
    return s => String(s).replace(re, c => reverse.get(c) ?? c);
}

form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const raw = input.value.trim();
    if (!raw) return;
    const content = groupClauses(raw);

    const system = SYSTEM_PROMPT + '\n\n' + JSON.stringify(globalThis.records, null, 2);
    const messages = [
        { role: 'system', content: system },
        { role: 'user', content },
    ];

    thinking.textContent = '';
    output.textContent = 'Thinking…';
    toggle.hidden = true;
    truthButton.hidden = true;
    table.innerHTML = '';
    try {
        for (let attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            const label = attempt === 1 ? 'Thinking…' : `Re-checking… (attempt ${attempt})`;
            const answer = await streamChat(messages, label);
            messages.push({ role: 'assistant', content: answer });

            let ast;
            try {
                ast = parseAst(answer);
            } catch (parseErr) {
                if (attempt === MAX_ATTEMPTS) break;
                messages.push(correction([parseErr.message]));
                continue;
            }
            // the model may decide the sentence can't be parsed and ask to rephrase
            if (ast.type === 'Clarification') { showClarification(ast); return; }

            const errors = validateAst(ast);
            if (errors.length === 0) {
                currentAst = ast;
                showJson = false;
                renderResult();
                toggle.hidden = false;
                truthButton.hidden = false;
                return;
            }
            if (attempt === MAX_ATTEMPTS) break;
            messages.push(correction(errors));
        }
        // couldn't produce a valid parse — ask the model how to rephrase
        showClarification(await requestClarification(messages));
    } catch (err) {
        thinking.textContent = '';
        output.textContent = 'Request failed: ' + (err?.message ?? err);
    } finally {
        // free the model from memory now the parse is done (best-effort)
        unloadModel();
    }
});

// Ask Ollama to unload the model from memory immediately (keep_alive: 0).
function unloadModel() {
    ollama.generate({ model: MODEL, keep_alive: 0 }).catch(() => { /* best-effort */ });
}

// Ask the model, after failed attempts, for a plain-English rephrasing suggestion.
async function requestClarification(messages) {
    messages.push({
        role: 'user',
        content: 'You could not parse that. Reply with ONLY this JSON: '
            + '{"type":"Clarification","suggestion":"<a concrete example sentence in plain '
            + 'English, close to what I wrote, that you can parse>"}. '
            + 'No technical terms, just the example sentence.',
    });
    const answer = await streamChat(messages, 'Thinking…');
    try {
        const ast = parseAst(answer);
        if (ast.type === 'Clarification') return ast;
    } catch { /* fall through to a generic clarification */ }
    return { suggestion: '' };
}

// Render a plain-English rephrasing suggestion to the user instead of an AST.
function showClarification({ suggestion }) {
    thinking.textContent = '';
    let text = "I couldn't quite understand that sentence.\n\nTry rephrasing it — for example:\n";
    text += suggestion || 'All cats are animals';
    text += '\n\nThen parse again.';
    output.textContent = text;
}

// Stream one chat turn, showing reasoning and answer live; returns the answer text.
async function streamChat(messages, label) {
    const stream = await ollama.chat({ model: MODEL, messages, stream: true });
    let reasoning = '';
    let answer = '';
    thinking.textContent = '';
    output.textContent = label;
    for await (const part of stream) {
        reasoning += part.message?.thinking ?? '';
        answer += part.message?.content ?? '';
        thinking.textContent = reasoning;
        output.textContent = answer || label;
    }
    return answer;
}

// a user turn that reports the validation errors and asks for a corrected AST
function correction(errors) {
    return {
        role: 'user',
        content: 'The AST you returned is invalid:\n'
            + errors.map(x => `- ${x}`).join('\n')
            + '\nReturn only the corrected AST as JSON.',
    };
}

// Parse the model's reply into an object, tolerating code fences / surrounding
// prose and a stray trailing brace (the balanced object is what we keep).
function parseAst(text) {
    const cleaned = text.trim()
        .replace(/^```(?:json)?/i, '')
        .replace(/```$/, '')
        .trim();
    for (const candidate of [cleaned, extractBalanced(cleaned)]) {
        if (!candidate) continue;
        try {
            return JSON.parse(candidate);
        } catch { /* try the next candidate */ }
    }
    throw new Error('the response was not valid JSON');
}

// the balanced {...} object starting at the first "{", ignoring anything after
// its matching close (e.g. a stray extra "}"); null if none is balanced
function extractBalanced(text) {
    const start = text.indexOf('{');
    if (start < 0) return null;
    let depth = 0, inString = false, escaped = false;
    for (let i = start; i < text.length; i++) {
        const c = text[i];
        if (inString) {
            if (escaped) escaped = false;
            else if (c === '\\') escaped = true;
            else if (c === '"') inString = false;
        } else if (c === '"') {
            inString = true;
        } else if (c === '{') {
            depth++;
        } else if (c === '}' && --depth === 0) {
            return text.slice(start, i + 1);
        }
    }
    return null;
}

// Validate an AST against the record-type rules declared in records.js.
// Returns a list of human-readable error messages (empty when valid).
function validateAst(ast) {
    const byName = {};
    for (const rec of Object.values(globalThis.records)) {
        byName[rec.settings.name] = rec;
    }
    const errors = [];
    validateNode(ast, 'root', byName, errors, 'Formula');
    return errors;
}

// Validate a node against its record type, where `expected` is the attribute
// kind (a type name, "Term" or "Formula") the parent declared for it.
function validateNode(node, path, byName, errors, expected) {
    if (node === null || typeof node !== 'object' || Array.isArray(node)) {
        errors.push(`${path}: expected a node object`);
        return;
    }
    if (ABSTRACT_TYPES.includes(node.type)) {
        errors.push(`${path}: "${node.type}" is abstract — use one of ${concreteVariants(expected ?? node.type)}`);
        return;
    }
    const rec = byName[node.type];
    if (!rec) {
        errors.push(`${path}: unknown type "${node.type}"`);
        return;
    }
    if (expected && !kindMatches(expected, node.type)) {
        errors.push(`${path}: expected a ${expected} (one of ${concreteVariants(expected)}), got "${node.type}"`);
    }

    for (const item of rec.settings.attributes) {
        // a rule is an attribute carrying a constraint rather than a type
        if (item.settings.constraint) {
            applyRule(item.settings, node, path, errors);
            continue;
        }
        const { name, type } = item.settings;
        // Logical_Formula's right is absent only for the unary "~"
        if (node[name] === undefined) {
            const optional = node.type === 'Logical_Formula' && name === 'right' && node.connective === NOT;
            if (!optional) errors.push(`${path}.${name}: missing`);
            continue;
        }
        if (type === 'text') {
            if (typeof node[name] !== 'string' || node[name].length === 0) {
                errors.push(`${path}.${name}: must be a non-empty string`);
            }
        } else if (type === 'Number') {
            if (typeof node[name] !== 'number') errors.push(`${path}.${name}: must be a number`);
        } else if (isListType(type)) {
            const list = node[name];
            if (!Array.isArray(list)) {
                errors.push(`${path}.${name}: expected a list`);
                continue;
            }
            const element = listElementType(type);
            list.forEach((child, i) => validateNode(child, `${path}.${name}[${i}]`, byName, errors, element));
        } else {
            // a child node of a given type/kind
            validateNode(node[name], `${path}.${name}`, byName, errors, type);
        }
    }
}

function applyRule(s, node, path, errors) {
    if (s.constraint === 'one of') {
        if (!s.values.includes(node[s.attribute])) {
            errors.push(`${path}.${s.attribute}: "${node[s.attribute]}" is not one of ${s.values.join(' ')}`);
        }
    } else if (s.constraint === 'greater than') {
        if (!(typeof node[s.attribute] === 'number' && node[s.attribute] > s.value)) {
            errors.push(`${path}.${s.attribute}: must be a number greater than ${s.value}`);
        }
    } else if (s.constraint === 'size equals') {
        const list = node[s.list];
        if (!Array.isArray(list) || list.length !== node[s.count]) {
            errors.push(`${path}.${s.list}: must contain ${s.count} (${node[s.count]}) item(s)`);
        }
    }
    // "format" is descriptive only
}

// Render an AST node as an indented tree, mirroring io.github.logic4j.constructs.Ast:
//   Logical_Formula ∧
//   ├─ Relation p
//   │  └─ Variable x
//   └─ Relation q
//      └─ Variable x
function renderAst(node) {
    return astLabel(node) + renderAstChildren(astChildren(node), '');
}

function renderAstChildren(children, prefix) {
    let out = '';
    children.forEach((child, i) => {
        const last = i === children.length - 1;
        out += '\n' + prefix + (last ? '└─ ' : '├─ ') + astLabel(child);
        out += renderAstChildren(astChildren(child), prefix + (last ? '   ' : '│  '));
    });
    return out;
}

function astLabel(node) {
    switch (node?.type) {
        case 'Variable': return 'Variable ' + node.variable;
        case 'Constant': return 'Constant ' + node.constant;
        case 'Operation': return 'Operation ' + node.operator;
        case 'Relation': return 'Relation ' + node.relation;
        case 'Comparative_Formula': return 'Comparative_Formula ' + node.comparator;
        case 'Logical_Formula': return 'Logical_Formula ' + node.connective;
        case 'Existential_Formula':
            return 'Existential_Formula ' + node.quantifier
                + (node.variables ?? []).map(v => v.variable).join(', ');
        case 'Term_List': return 'Term_List';
        case 'Formula_List': return 'Formula_List';
        default: return String(node?.type ?? node);
    }
}

function astChildren(node) {
    let children;
    switch (node?.type) {
        case 'Operation':
        case 'Relation': children = node.arguments; break;
        case 'Comparative_Formula': children = [node.left, node.right]; break;
        case 'Logical_Formula': children = [node.left, node.right]; break;
        case 'Existential_Formula': children = [node.formula]; break;
        case 'Term_List': children = node.terms; break;
        case 'Formula_List': children = node.formulas; break;
        default: children = [];
    }
    return (children ?? []).filter(c => c != null);
}
