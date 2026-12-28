// Wire the Parse tab's form to an Ollama server using the official ollama JS
// library (browser build, loaded as an ES module from a CDN). Submitting sends
// the input text as a chat message, validates the returned AST against the
// record-type rules, and re-prompts the model to self-correct when it's invalid.
import { Ollama } from 'https://esm.sh/ollama/browser';

const HOST = 'http://192.168.86.144:11434';
const MODEL = 'gemma4:12b';
const MAX_ATTEMPTS = 2;
const SYSTEM_PROMPT = `You parse an English sentence into an abstract-syntax tree (AST) built from the record types defined below (from records.js).

Respond with ONLY the AST as JSON, no prose or code fences. Each node is an object with a "type" field naming its record type (e.g. "Existential_Formula", "Relation", "Variable") plus one field per attribute of that type, nested to represent the whole sentence. Honour the rules (allowed symbols, arity, list sizes).

Use concrete types only — "Term" and "Formula" are abstract; pick a variant such as Variable, Constant, Relation, Comparative_Formula, Logical_Formula or Existential_Formula.

Use the universal quantifier "∀" for "all"/"every"/"each", and the existential "∃" for "some"/"there is"/"there exists". "All A are B" means ∀x(A(x) → B(x)); an adjective or noun like "small" or "baby" is a unary Relation, not a Comparative_Formula.

Pair quantifiers and connectives correctly: "∀" goes with "→" (∀x(A(x) → B(x))), and "∃" goes with "∧" (∃x(A(x) ∧ B(x))). NEVER put "∃" directly over "→": ∃x(A → B) is logically degenerate and always wrong. A sentence about ONE specific named individual (Tom, Mary, Jerry) is NOT quantified at all — use the name as a Constant and join clauses with the stated connective, e.g. "Tom is a baby and Tom is small" is baby(Tom) ∧ small(Tom), never ∃x or ∀x.

Negation ("not", "no", "none", "never", "nothing") is the UNARY connective "~". It wraps exactly ONE formula: make a Logical_Formula with "connective":"~", the negated formula as "left", and NO "right" field at all. "X is not Y" is ~Y(X). "No X are Y" means every X is not Y: ∀x(X(x) → ~Y(x)), where the "→" right operand is the negation ~Y(x). NEVER place "~" between two formulas as if it joined them like "and"/"or" — it has no right operand.

FIRST, before you build anything, check that the sentence is complete and unambiguous enough to parse. If it is NOT, do NOT attempt an AST and do NOT guess — ask the user right away. A sentence is not ready to parse when, for example:
- it uses a comparative word — "better", "worse", "taller", "older", "more", "less" — with no "than ___" saying what it is compared to ("Tom is better" → better than what?). But an ordinary adjective like "small", "red", "happy" or a noun like "baby" is NOT a comparison — it is a complete unary property, so parse it; do NOT ask;
- it uses a pronoun with no clear subject — "He is tall", "It is red";
- it has no clear subject or predicate, or mixes ideas you cannot pin down;
- it contains a word you cannot interpret as a thing, a property, or a relationship.

In any of these cases respond with ONLY this JSON: {"type":"Clarification","question":"<a short question>","suggestion":"<a rephrasing>"}. The question is a single plain-English sentence asking the user for the missing detail, so they can answer and you can try again. The suggestion is a concrete example sentence in plain English that is close to what the user wrote and that you CAN parse — e.g. "All cats are animals" or "Some dogs are friendly". Do not use technical terms (never say AST, formula, quantifier, relation, predicate or record type) and do not give instructions; just ask the question and give the example sentence. Asking on the first turn is preferred over guessing and far better than returning something that fails to parse. You may also return a Clarification at any later point instead of a correction.

Example — "Every dog barks" parses to:
{"type":"Existential_Formula","quantifier":"∀","arity":1,"variables":[{"type":"Variable","variable":"x"}],"formula":{"type":"Logical_Formula","left":{"type":"Relation","relation":"dog","arity":1,"arguments":[{"type":"Variable","variable":"x"}]},"connective":"→","right":{"type":"Relation","relation":"bark","arity":1,"arguments":[{"type":"Variable","variable":"x"}]}}}

Compound sentences join their parts with a Logical_Formula. Example — "Every dog barks and every cat sleeps" parses to:
{"type":"Logical_Formula","left":{"type":"Existential_Formula","quantifier":"∀","arity":1,"variables":[{"type":"Variable","variable":"x"}],"formula":{"type":"Logical_Formula","left":{"type":"Relation","relation":"dog","arity":1,"arguments":[{"type":"Variable","variable":"x"}]},"connective":"→","right":{"type":"Relation","relation":"bark","arity":1,"arguments":[{"type":"Variable","variable":"x"}]}}},"connective":"∧","right":{"type":"Existential_Formula","quantifier":"∀","arity":1,"variables":[{"type":"Variable","variable":"y"}],"formula":{"type":"Logical_Formula","left":{"type":"Relation","relation":"cat","arity":1,"arguments":[{"type":"Variable","variable":"y"}]},"connective":"→","right":{"type":"Relation","relation":"sleep","arity":1,"arguments":[{"type":"Variable","variable":"y"}]}}}}

A sentence about ONE specific named individual uses a Constant, NOT a quantifier or variable — do not turn it into "∀x" or "∃x". Join its parts with the connective word's symbol ("and" is ∧). Example — "Tom is a baby and Tom is small" parses to:
{"type":"Logical_Formula","left":{"type":"Relation","relation":"baby","arity":1,"arguments":[{"type":"Constant","constant":"Tom"}]},"connective":"∧","right":{"type":"Relation","relation":"small","arity":1,"arguments":[{"type":"Constant","constant":"Tom"}]}}

A comparison that names BOTH things is complete — "X is better/taller/older than Y" is a binary (arity-2) Relation, not a reason to ask. Example — "Tom is better than Jerry" parses to:
{"type":"Relation","relation":"better","arity":2,"arguments":[{"type":"Constant","constant":"Tom"},{"type":"Constant","constant":"Jerry"}]}

Negation example — "No babies are big" (every baby is not big) parses to a "→" whose right side is the unary "~" (note: that inner Logical_Formula has NO "right"):
{"type":"Existential_Formula","quantifier":"∀","arity":1,"variables":[{"type":"Variable","variable":"x"}],"formula":{"type":"Logical_Formula","left":{"type":"Relation","relation":"baby","arity":1,"arguments":[{"type":"Variable","variable":"x"}]},"connective":"→","right":{"type":"Logical_Formula","connective":"~","left":{"type":"Relation","relation":"big","arity":1,"arguments":[{"type":"Variable","variable":"x"}]}}}}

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
const crossCheck = document.getElementById('parseCrossCheck');
const clarifyForm = document.getElementById('parseClarify');
const reply = document.getElementById('parseReply');

// the live message history, kept across clarification turns so a user's answer
// resumes the same conversation rather than starting a fresh parse
let conversation = null;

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
        // The logic model needs constant/operation symbols to be a single
        // character, so map them onto letters for the evaluation, then restore the
        // originals in the display. Relations and variables are left as written.
        const { clone, reverse, shortage } = toSingleCharSymbols(currentAst);
        if (shortage) {
            table.textContent =
                "Can't build a truth table — more than 26 distinct names in one sentence.";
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

// The format-rule templates from records.js, keyed by record-type name — the one
// place a construct's rendering is defined. Built once from globalThis.records.
let formatTemplates = null;
function templateFor(type) {
    if (!formatTemplates) {
        formatTemplates = {};
        for (const rec of Object.values(globalThis.records.objects)) {
            const rule = rec.settings.attributes.find(a => a.settings.constraint === 'format');
            if (rule) formatTemplates[rec.settings.name] = rule.settings.template;
        }
    }
    return formatTemplates[type] ?? null;
}

// Render an AST node to its canonical symbolic string by interpreting the
// construct's format template (see records.js): {attr} substitutes the attribute
// — a value as-is, a child node recursively, or a list joined by {attr:sep}.
// Unary negation is the one shape a flat template can't express, so it is special.
function astToFormula(n) {
    if (n == null || typeof n !== 'object') return n == null ? '' : String(n);
    if (n.type === 'Logical_Formula' && n.right == null) {
        return `${n.connective}${astToFormula(n.left)}`;   // ~left
    }
    const template = templateFor(n.type);
    if (template == null) return '';
    return template.replace(/\{(\w+)(?::([^}]*))?\}/g, (_match, attr, sep = '') => {
        const value = n[attr];
        if (Array.isArray(value)) return value.map(astToFormula).join(sep);
        if (value != null && typeof value === 'object') return astToFormula(value);
        return value == null ? '' : String(value);
    });
}

// Independent cross-check. ANTLR is no longer the parser on this path, but it
// still *certifies* the LLM's output: render the AST to its canonical symbolic
// form and have the server's grammar confirm it is a well-formed formula of the
// same shape. This uses the signature-free parse (/api/parse/wellformed), so it
// accepts arbitrary predicate/constant names and any number of them — the symbols
// are irrelevant to structure, which is all we are certifying. A mismatch means
// the model and the formal grammar read the sentence differently; we surface it
// rather than hide it, precisely because the upstream parser is an LLM.
// The signature-free parse accepts multi-character relations and any number of
// them, but the logic model requires the three single-character symbol kinds —
// constants and operation operators (single char) and variables (a single
// lower-case a-z) — to be exactly that. With no signature pool to borrow from,
// map each distinct constant/operation onto its own upper-case letter and each
// distinct variable onto its own lower-case letter, consistently (so a variable's
// binding is preserved). Relations are left as the model wrote them. The only
// bound is the alphabet: 26 non-variable symbols and 26 variables.
function toSingleCharSymbols(ast) {
    const upper = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.split('');   // constants & operations
    const lower = 'abcdefghijklmnopqrstuvwxyz'.split('');   // variables (must be a-z)
    const forward = new Map();   // "kind:name" -> letter
    const reverse = new Map();   // letter -> original name
    let shortage = false;

    const take = (pool, key, name) => {
        if (forward.has(key)) return forward.get(key);
        if (pool.length === 0) { shortage = true; return name; }
        const letter = pool.shift();
        forward.set(key, letter);
        reverse.set(letter, name);
        return letter;
    };
    const clone = (node) => {
        if (node == null || typeof node !== 'object') return node;
        const copy = { ...node };
        if (node.type === 'Constant') copy.constant = take(upper, `C:${node.constant}`, node.constant);
        else if (node.type === 'Operation') copy.operator = take(upper, `O:${node.operator}`, node.operator);
        else if (node.type === 'Variable') copy.variable = take(lower, `V:${node.variable}`, node.variable);
        for (const k of ['left', 'right', 'formula']) if (node[k] != null) copy[k] = clone(node[k]);
        for (const k of ['arguments', 'variables', 'terms', 'formulas']) if (Array.isArray(node[k])) copy[k] = node[k].map(clone);
        return copy;
    };
    return { clone: clone(ast), reverse, shortage };
}

async function crossCheckAntlr(ast) {
    const { clone, reverse, shortage } = toSingleCharSymbols(ast);
    if (shortage) {
        return { state: 'skipped',
            message: 'Not cross-checked — more than 26 distinct names in one sentence.' };
    }
    const restore = makeRestore(reverse);
    const res = await fetch('/api/parse/wellformed', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ input: astToFormula(clone) }),
    });
    const data = await res.json();
    if (!data.valid) {
        return { state: 'disagree',
            message: `ANTLR disagrees — it does not parse as well-formed: ${restore(data.error)}` };
    }
    if (data.type !== ast.type) {
        return { state: 'disagree',
            message: `ANTLR disagrees — it reads this as ${data.type}, the model produced ${ast.type}.` };
    }
    return { state: 'agree', message: `ANTLR agrees — well-formed ${data.type}.` };
}

// Run the cross-check and show its verdict. Fire-and-forget: it annotates its own
// element when done and never blocks or overturns the model's result.
async function showCrossCheck(ast) {
    crossCheck.textContent = 'Cross-checking with ANTLR…';
    crossCheck.dataset.state = 'pending';
    try {
        const { state, message } = await crossCheckAntlr(ast);
        crossCheck.textContent = message;
        crossCheck.dataset.state = state;
    } catch (err) {
        crossCheck.textContent = 'Cross-check unavailable: ' + (err?.message ?? err);
        crossCheck.dataset.state = 'error';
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

// a function that swaps placeholder characters back to their original symbols
function makeRestore(reverse) {
    if (reverse.size === 0) return s => s;
    const chars = [...reverse.keys()].join('').replace(/[-\]\\^]/g, '\\$&');
    const re = new RegExp(`[${chars}]`, 'g');
    return s => String(s).replace(re, c => reverse.get(c) ?? c);
}

// Start a fresh parse: build a new conversation from the input and run the loop.
form.addEventListener('submit', (e) => {
    e.preventDefault();
    const raw = input.value.trim();
    if (!raw) return;
    const content = groupClauses(raw);

    // Parse a sentence against the logic constructs only — not the meta types
    // that describe the schema language itself (records.js `objects` group).
    const system = SYSTEM_PROMPT + '\n\n' + JSON.stringify(globalThis.records.objects, null, 2);
    conversation = [
        { role: 'system', content: system },
        { role: 'user', content },
    ];
    runParse();
});

// The user answered a clarifying question: append their reply to the live
// conversation and resume the parse loop with the full context intact.
clarifyForm.addEventListener('submit', (e) => {
    e.preventDefault();
    const answer = reply.value.trim();
    if (!answer || !conversation) return;
    conversation.push({ role: 'user', content: answer });
    reply.value = '';
    runParse();
});

// Run the attempt loop over the live `conversation`, self-correcting invalid
// ASTs and, when it can't produce a valid parse, pausing to ask the user a
// clarifying question (showClarification) so they can answer and resume.
async function runParse() {
    hideClarify();
    thinking.textContent = '';
    output.textContent = 'Thinking…';
    toggle.hidden = true;
    truthButton.hidden = true;
    table.innerHTML = '';
    crossCheck.textContent = '';
    crossCheck.removeAttribute('data-state');
    try {
        for (let attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            const label = attempt === 1 ? 'Thinking…' : `Re-checking… (attempt ${attempt})`;
            const answer = await streamChat(conversation, label);
            conversation.push({ role: 'assistant', content: answer });

            let ast;
            try {
                ast = parseAst(answer);
            } catch (parseErr) {
                if (attempt === MAX_ATTEMPTS) break;
                conversation.push(correction([parseErr.message]));
                continue;
            }
            // the model may decide the sentence can't be parsed and ask the user
            if (ast.type === 'Clarification') { showClarification(ast); return; }

            const errors = validateAst(ast);
            if (errors.length === 0) {
                currentAst = ast;
                showJson = false;
                renderResult();
                toggle.hidden = false;
                truthButton.hidden = false;
                unloadModel();   // parse done — free the model from memory
                showCrossCheck(ast);   // certify with ANTLR, independently (async)
                return;
            }
            if (attempt === MAX_ATTEMPTS) break;
            conversation.push(correction(errors));
        }
        // couldn't produce a valid parse — ask the user a clarifying question.
        // Keep the model loaded (don't unload): a reply will resume this
        // conversation and we want the model warm for the next turn.
        showClarification(await requestClarification(conversation));
    } catch (err) {
        thinking.textContent = '';
        output.textContent = 'Request failed: ' + (err?.message ?? err);
        unloadModel();   // request failed — free the model from memory
    }
}

// Ask Ollama to unload the model from memory immediately (keep_alive: 0).
function unloadModel() {
    ollama.generate({ model: MODEL, keep_alive: 0 }).catch(() => { /* best-effort */ });
}

// Ask the model, after failed attempts, for a clarifying question to put to the user.
async function requestClarification(messages) {
    messages.push({
        role: 'user',
        content: 'You could not parse that. Reply with ONLY this JSON: '
            + '{"type":"Clarification","question":"<a short plain-English question asking '
            + 'me what I meant>","suggestion":"<a concrete example sentence in plain '
            + 'English, close to what I wrote, that you can parse>"}. '
            + 'No technical terms, just the question and the example sentence.',
    });
    const answer = await streamChat(messages, 'Thinking…');
    try {
        const ast = parseAst(answer);
        if (ast.type === 'Clarification') return ast;
    } catch { /* fall through to a generic clarification */ }
    return { question: '', suggestion: '' };
}

// Put the model's clarifying question to the user and reveal the reply box, so
// their answer can resume the same conversation (clarifyForm's submit handler).
function showClarification({ question, suggestion }) {
    thinking.textContent = '';
    let text = question?.trim() || "I couldn't quite understand that sentence.";
    if (suggestion) text += `\n\nFor example, you could try: ${suggestion}`;
    output.textContent = text;
    reply.value = '';
    clarifyForm.hidden = false;
    reply.focus();
}

// Hide the clarification reply box (while a parse is running or once it succeeds).
function hideClarify() {
    clarifyForm.hidden = true;
}

// Stream one chat turn, showing reasoning and answer live; returns the answer text.
async function streamChat(messages, label) {
    // think:false skips the chain-of-thought phase — the bulk of the latency
    // (full thinking is ~55-90s per parse). On its own that produced wrong ASTs,
    // but combined with the explicit quantifier/connective rule in the prompt, the
    // semantic check (checkSemantics) as a backstop, and greedy decoding below, it
    // parses correctly in ~9s. temperature 0 = greedy: we want the single best
    // parse, not varied sampling, so the model follows the rules deterministically
    // instead of occasionally straying into a wrong-but-plausible AST that retries.
    const stream = await ollama.chat({
        model: MODEL, messages, stream: true, think: false, options: { temperature: 0 },
    });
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

// A user turn reporting the validation errors. The model may fix the AST, but
// only if it is confident — otherwise it should ask the user for help rather
// than burn retries guessing. This offers that choice explicitly, because the
// per-turn instruction otherwise overrides the system prompt's clarify option.
function correction(errors) {
    return {
        role: 'user',
        content: 'The AST you returned is invalid:\n'
            + errors.map(x => `- ${x}`).join('\n')
            + '\nIf you are confident of the fix, return only the corrected AST as JSON. '
            + 'But if you are unsure what I meant, or the sentence is ambiguous or missing '
            + 'information you need to parse it, do NOT guess or keep retrying — instead ask '
            + 'me for help by returning ONLY this JSON: {"type":"Clarification","question":'
            + '"<a short plain-English question>","suggestion":"<an example sentence you can parse>"}.',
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
    checkSemantics(ast, 'root', errors);
    return errors;
}

// Meaning-level checks for ASTs that are structurally valid but logically
// malformed — the structural rules only see types/arity, so a well-formed but
// nonsensical formula like ∃x(P(x) → Q(x)) sails through. These catch the
// quantifier/connective mismatches a natural sentence never actually means.
function checkSemantics(node, path, errors) {
    if (node == null || typeof node !== 'object') return;

    // ∃ directly over an implication is almost always wrong: ∃x(P→Q) is
    // vacuously true whenever some x fails P, so it carries essentially no
    // content. Existentials pair with ∧; implications pair with ∀.
    if (node.type === 'Existential_Formula'
        && node.quantifier === '∃'
        && node.formula?.type === 'Logical_Formula'
        && node.formula.connective === '→') {
        errors.push(`${path}: "∃" (there exists) directly over "→" (implies) is `
            + `logically degenerate — ∃x(P→Q) is true whenever some x is not P, so it `
            + `says almost nothing. Use "∃x(P ∧ Q)" for "some P is Q", or "∀x(P → Q)" `
            + `for "all P are Q". If the sentence is about one specific named individual, `
            + `do not quantify at all: use the name as a Constant joined by the connective `
            + `(e.g. "Tom is a baby and Tom is small" is baby(Tom) ∧ small(Tom)).`);
    }

    for (const key of ['left', 'right', 'formula']) {
        if (node[key] != null) checkSemantics(node[key], `${path}.${key}`, errors);
    }
    for (const key of ['arguments', 'variables', 'terms', 'formulas']) {
        if (Array.isArray(node[key])) {
            node[key].forEach((child, i) => checkSemantics(child, `${path}.${key}[${i}]`, errors));
        }
    }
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
        // Logical_Formula's "right" is present for a binary connective and absent
        // for the unary negation "~" — enforce both directions, so a mis-structured
        // negation (e.g. "~" used as a binary connective) is caught here rather than
        // rendered into a malformed formula the parser then rejects.
        if (node.type === 'Logical_Formula' && name === 'right') {
            if (node.connective === NOT) {
                if (node.right !== undefined) {
                    errors.push(`${path}: "~" (not) is unary — put the negated formula in "left" and omit "right"`);
                }
                continue;   // unary negation has no right to validate
            }
            if (node.right === undefined) {
                errors.push(`${path}.right: missing`);
                continue;
            }
            // binary connective with a right present → validate it below
        }
        if (node[name] === undefined) {
            errors.push(`${path}.${name}: missing`);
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
