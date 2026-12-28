// Business tab (reading B): grow a domain DSL from plain-English rules. You type a
// rule; the model proposes the TYPES (domain entities, e.g. "rental period") and
// RELATIONS (predicates, e.g. "contains") it found — it does not guess silently.
// You confirm / rename / remove them, and they accumulate into the DSL, which is
// saved to a file via /api/dsl. Shared vocabulary is reused across rules.
import { Ollama } from 'https://esm.sh/ollama/browser';

const HOST = 'http://192.168.86.144:11434';
const MODEL = 'gemma4:12b';
const ollama = new Ollama({ host: HOST });

const R = globalThis.records;
let dsl = R.emptyDsl('untitled');
let pending = null;   // the just-analysed rule awaiting confirmation
let showJson = false; // summary view vs pretty-printed DSL JSON

const $ = id => document.getElementById(id);
const nameEl = $('bizName'), listEl = $('bizList'), ruleEl = $('bizRule');
const confirmEl = $('bizConfirm'), typesEl = $('bizTypes'), relsEl = $('bizRelations');
const statusEl = $('bizStatus'), viewEl = $('bizView');

const esc = s => String(s).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
function status(msg, state) { statusEl.textContent = msg; statusEl.dataset.state = state ?? ''; }

// --- the prompt: identify the vocabulary, reusing what the DSL already knows ----
function systemPrompt() {
    const known = (dsl.types.length || dsl.relations.length)
        ? `\nAlready-defined types: ${dsl.types.join(', ') || '(none)'}.`
        + `\nAlready-defined relations: ${dsl.relations.map(r => r.name).join(', ') || '(none)'}.`
        + `\nReuse these exact names whenever the rule refers to the same thing.`
        : '';
    return [
        'You read ONE English business rule and identify its domain vocabulary — nothing else.',
        'A TYPE is an entity/thing in the domain, a short noun phrase: e.g. "rental period", "discount", "per-day rate".',
        'A RELATION is a predicate that connects things, usually a verb: e.g. "contains", "starts", "exceeds", "add".',
        `For each relation, "of" lists what it relates — a type name, or a value kind: ${R.sorts.join(', ')}.`,
        'Identify ONLY what the sentence contains. Do not invent extras, and do not solve or evaluate anything.',
        'Respond with ONLY this JSON, no prose:',
        '{"types":["..."],"relations":[{"name":"...","of":["...","..."]}]}' + known
    ].join('\n');
}

function parseJson(text) {
    let t = text.trim().replace(/^```(?:json)?/i, '').replace(/```$/, '').trim();
    const i = t.indexOf('{'), j = t.lastIndexOf('}');
    if (i >= 0 && j > i) t = t.slice(i, j + 1);
    return JSON.parse(t);
}

// --- analyse a rule -----------------------------------------------------------
$('bizRuleForm').addEventListener('submit', async e => {
    e.preventDefault();
    const english = ruleEl.value.trim();
    if (!english) return;
    status('Analysing…');
    confirmEl.hidden = true;
    try {
        // stream with think:false, mirroring the Parse tab's proven Ollama config
        // (a non-streaming / thinking call can hang for this model).
        const stream = await ollama.chat({
            model: MODEL, stream: true, think: false, options: { temperature: 0 },
            messages: [{ role: 'system', content: systemPrompt() }, { role: 'user', content: english }],
        });
        let content = '';
        for await (const part of stream) content += part.message?.content ?? '';
        const found = parseJson(content);
        pending = {
            english,
            types: Array.isArray(found.types) ? found.types : [],
            relations: Array.isArray(found.relations) ? found.relations : [],
        };
        renderConfirm();
        status('');
    } catch (err) {
        status('✗ ' + (err?.message ?? err), 'bad');
    }
});

// --- confirmation panel (editable) --------------------------------------------
const known = (name, list) => list.some(x => (x.name ?? x) === name);

function typeChip(value, isNew) {
    return `<span class="chip${isNew ? ' chip-new' : ''}">`
        + `<input class="t-name" value="${esc(value)}">`
        + `<button type="button" class="chip-x" title="remove">✕</button></span>`;
}
function relRow(rel, isNew) {
    return `<div class="rel${isNew ? ' chip-new' : ''}">`
        + `<input class="r-name" value="${esc(rel.name ?? '')}" placeholder="relation">`
        + `<span class="rel-of">of</span>`
        + `<input class="r-of" value="${esc((rel.of ?? []).join(', '))}" placeholder="type, type">`
        + `<button type="button" class="chip-x" title="remove">✕</button></div>`;
}

function renderConfirm() {
    typesEl.innerHTML = pending.types.map(t => typeChip(t, !known(t, dsl.types))).join('')
        + `<button type="button" class="chip-add" data-add="type">+ type</button>`;
    relsEl.innerHTML = pending.relations.map(r => relRow(r, !known(r.name, dsl.relations))).join('')
        + `<button type="button" class="chip-add" data-add="rel">+ relation</button>`;
    confirmEl.hidden = false;
}

confirmEl.addEventListener('click', e => {
    if (e.target.classList.contains('chip-x')) {
        e.target.closest('.chip, .rel').remove();
    } else if (e.target.dataset.add === 'type') {
        e.target.insertAdjacentHTML('beforebegin', typeChip('', true));
    } else if (e.target.dataset.add === 'rel') {
        e.target.insertAdjacentHTML('beforebegin', relRow({ name: '', of: [] }, true));
    }
});

$('bizCancel').addEventListener('click', () => { pending = null; confirmEl.hidden = true; status(''); });

$('bizConfirmAdd').addEventListener('click', () => {
    const types = [...typesEl.querySelectorAll('.t-name')].map(i => i.value.trim()).filter(Boolean);
    const relations = [...relsEl.querySelectorAll('.rel')].map(row => ({
        name: row.querySelector('.r-name').value.trim(),
        of: row.querySelector('.r-of').value.split(',').map(s => s.trim()).filter(Boolean),
    })).filter(r => r.name);

    for (const t of types) if (!dsl.types.includes(t)) dsl.types.push(t);
    for (const rel of relations) {
        const existing = dsl.relations.find(r => r.name === rel.name);
        if (existing) existing.of = rel.of; else dsl.relations.push(rel);
    }
    dsl.rules.push({ english: pending.english, types: [...new Set(types)], relations: relations.map(r => r.name) });

    pending = null;
    confirmEl.hidden = true;
    ruleEl.value = '';
    status('');
    renderSummary('✓ rule added');
});

// --- summary of the DSL so far ------------------------------------------------
// Render a rule AST as an indented tree (not JSON): Rule / Apply / Ref / literals.
function nodeLabel(n) {
    if (n == null || typeof n !== 'object') return String(n);
    if (n.if !== undefined || n.then !== undefined) return 'Rule';
    if (n.type === 'Apply') return 'Apply ' + (n.operator ?? '');
    if (n.type === 'Ref') return 'Ref ' + (n.name ?? '');
    if (/_Literal$/.test(n.type ?? '')) {
        const extra = n.unit ?? n.currency ?? '';
        return `${n.type} ${n.value ?? ''}${extra ? ' ' + extra : ''}`.trim();
    }
    return n.type ?? '(node)';
}
function nodeChildren(n) {
    if (n == null || typeof n !== 'object') return [];
    if (n.if !== undefined || n.then !== undefined) {
        return [['if', n.if], ['then', n.then]].filter(([, c]) => c !== undefined);
    }
    if (n.type === 'Apply') return [['', n.left], ['', n.right]].filter(([, c]) => c !== undefined);
    return [];
}
function renderAstTree(root) {
    const lines = [];
    const walk = (n, prefix, isLast, label) => {
        const branch = prefix === '' && !label ? '' : (isLast ? '└─ ' : '├─ ');
        lines.push(prefix + branch + (label ? label + ': ' : '') + nodeLabel(n));
        const childPrefix = prefix + (branch === '' ? '' : (isLast ? '   ' : '│  '));
        const kids = nodeChildren(n);
        kids.forEach(([lbl, child], i) => walk(child, childPrefix, i === kids.length - 1, lbl));
    };
    walk(root, '', true, '');
    return lines.join('\n');
}

function renderSummary(note) {
    const problems = R.validateDsl(dsl);
    const noteHtml = note ? `<p class="${problems.length ? 'bad' : 'ok'}">${esc(note)}</p>` : '';
    if (showJson) {   // the exact JSON that is written to the file
        viewEl.innerHTML = noteHtml + `<pre class="biz-json">${esc(JSON.stringify(dsl, null, 2))}</pre>`;
        return;
    }
    const section = (title, body) => `<h3>${title}</h3>${body || '<p class="muted">none yet</p>'}`;
    const typeList = dsl.types.map(t => `<span class="tag">${esc(t)}</span>`).join(' ');
    const relList = dsl.relations.map(r =>
        `<div><code>${esc(r.name)}(${(r.of ?? []).map(esc).join(', ')})</code></div>`).join('');
    const antlrLine = r => {
        if (!r.antlr) return '';
        const cls = r.antlr.ok ? 'ok' : 'bad';
        const msg = r.antlr.ok
            ? `ANTLR agrees — well-formed ${esc(r.antlr.detail)}`
            : `ANTLR disagrees — ${esc(r.antlr.detail)}`;
        return `<div class="antlr ${cls}">${msg}<div class="muted">skeleton: ${esc(r.antlr.fol)}</div></div>`;
    };
    const ruleList = dsl.rules.map((r, i) =>
        `<div class="rule"><b>${i + 1}.</b> ${esc(r.english)}`
        + (r.ast ? ' <span class="tag">AST</span>' : '')
        + `<div class="muted">types: ${r.types.map(esc).join(', ') || '—'} · relations: ${r.relations.map(esc).join(', ') || '—'}</div>`
        + (r.ast ? `<pre class="ast-tree">${esc(renderAstTree(r.ast))}</pre>` : '')
        + antlrLine(r)
        + `</div>`).join('');
    viewEl.innerHTML = noteHtml
        + section('Types', typeList)
        + section('Relations', relList)
        + section('Rules', ruleList)
        + (problems.length ? `<p class="bad">⚠ ${problems.map(esc).join('<br>⚠ ')}</p>` : '');
}

$('bizToggleView').addEventListener('click', () => {
    showJson = !showJson;
    $('bizToggleView').textContent = showJson ? 'Show summary' : 'Show JSON';
    renderSummary();
});

// --- convert rules to ASTs ----------------------------------------------------
// A second pass: with the vocabulary confirmed, turn each rule's English into a
// structured AST (condition/consequence) referencing the DSL's relations & types.
function convertPrompt() {
    const types = [...dsl.types, ...R.sorts];
    const rels = dsl.relations.map(r => `${r.name}(${(r.of ?? []).join(', ')})`);
    return [
        'Convert ONE business rule into an AST using ONLY the vocabulary below. Respond with ONLY JSON, no prose.',
        'If the sentence says "if … then …" (or "when … , …"), the TOP-LEVEL node MUST be',
        '{"if":<condition>,"then":<consequence>} — the condition and the consequence are separate',
        'sub-expressions. NEVER make the whole rule a single Apply, and never use "if"/"then"/"implies"',
        'as an operator. A rule with no condition is just <expr>.',
        '<expr> is one of:',
        '  {"type":"Apply","operator":"<relation name>","left":<operand>,"right":<operand>}  — ONE relation;',
        '      each operand is an entity (Ref) or a literal, NEVER another Apply/relation',
        '  {"type":"Ref","name":"<type name>"}  — a domain type/entity',
        '  a literal: {"type":"Number_Literal","value":n} | {"type":"Percentage_Literal","value":n} |',
        '    {"type":"Money_Literal","value":n,"currency":"$"} | {"type":"Duration_Literal","value":n,"unit":"days"} | {"type":"Date_Literal","value":"..."}',
        'Types: ' + types.join(', '),
        'Relations (use the name as the operator): ' + (rels.join('; ') || '(none)'),
        'Use ONLY these names; do not invent operators or types.',
        'Example (shape only — use YOUR vocabulary):',
        '"If the booking spans a holiday, then a fee of 10% is added to the total" =>',
        '{"if":{"type":"Apply","operator":"spans","left":{"type":"Ref","name":"booking"},"right":{"type":"Ref","name":"holiday"}},'
        + '"then":{"type":"Apply","operator":"add","left":{"type":"Percentage_Literal","value":10},"right":{"type":"Ref","name":"total"}}}'
    ].join('\n');
}

const MAX_CONVERT_ATTEMPTS = 3;

async function chatOnce(messages) {
    const stream = await ollama.chat({
        model: MODEL, stream: true, think: false, options: { temperature: 0 }, messages,
    });
    let content = '';
    for await (const part of stream) content += part.message?.content ?? '';
    return content;
}

// Convert a rule to an AST, self-correcting against the checks: a conditional must
// be {if,then}, and the logical skeleton must pass ANTLR. On failure we feed the
// exact problem back and re-prompt — so ANTLR actively drives the generation, not
// just reports on it. Returns the last {ast, antlr} even if still flagged.
async function convertRuleChecked(rule, onAttempt) {
    const conversation = [
        { role: 'system', content: convertPrompt() },
        { role: 'user', content: rule.english },
    ];
    let ast = null, antlr = null;
    for (let attempt = 1; attempt <= MAX_CONVERT_ATTEMPTS; attempt++) {
        if (onAttempt) onAttempt(attempt);
        const answer = await chatOnce(conversation);
        conversation.push({ role: 'assistant', content: answer });
        try {
            ast = parseJson(answer);
        } catch {
            ast = null; antlr = null;
            conversation.push({ role: 'user', content: 'That was not valid JSON. Reply with ONLY the AST as JSON.' });
            continue;
        }
        const problems = [];
        if (/\b(if|when)\b/i.test(rule.english) && ast.if === undefined && ast.then === undefined) {
            problems.push('This rule is a conditional, so the TOP-LEVEL node must be {"if":<condition>,"then":<consequence>} — not a single Apply.');
        }
        antlr = await crossCheckRule({ ast });
        if (antlr && !antlr.ok) {
            problems.push('The logical structure is not well-formed (ANTLR: ' + antlr.detail
                + '). Each relation argument (left/right) must be an entity (Ref) or a literal, never another relation/Apply.');
        }
        if (!problems.length) return { ast, antlr };
        conversation.push({ role: 'user', content: 'Not correct: ' + problems.join(' ') + ' Return the corrected AST, JSON only.' });
    }
    return { ast, antlr };
}

// --- ANTLR cross-check on the rule's logical skeleton -------------------------
// ANTLR only parses first-order logic, so we render the rule's *structure* to FOL
// (if -> "→", and/or -> connectives, each relation -> name(args), and every Ref /
// literal -> an opaque single-letter constant — quantities are not interpreted)
// and have the server's grammar confirm that skeleton is well-formed. It is an
// independent witness of the rule's logical shape, separate from the type checker.
const CONNECTIVES = { and: '∧', or: '∨', '&&': '∧', '||': '∨', implies: '→' };

function ruleToFol(ast) {
    const pool = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.split('');
    const consts = new Map();
    const konst = key => {
        if (!consts.has(key)) consts.set(key, pool.length ? pool.shift() : 'Z');
        return consts.get(key);
    };
    const relName = op => {
        const id = String(op ?? '').toLowerCase().replace(/[^a-z0-9]+/g, '_').replace(/^_+|_+$/g, '');
        return /^[a-z]/.test(id) ? id : 'r' + (id || '0');
    };
    const term = n => {
        if (n == null || typeof n !== 'object') return konst('v:' + n);
        if (n.type === 'Ref') return konst('R:' + n.name);
        if (/_Literal$/.test(n.type ?? '')) return konst('L:' + JSON.stringify(n));
        return expr(n);   // a nested application in term position (ANTLR may reject)
    };
    const expr = n => {
        if (n == null || typeof n !== 'object') return konst('v:' + n);
        if (n.if !== undefined || n.then !== undefined) {
            return `(${n.if !== undefined ? expr(n.if) : 'p(X)'} → ${n.then !== undefined ? expr(n.then) : 'p(X)'})`;
        }
        if (n.type === 'Apply') {
            const c = CONNECTIVES[String(n.operator ?? '').toLowerCase()];
            if (c) return `(${expr(n.left)} ${c} ${expr(n.right)})`;
            const args = [n.left, n.right].filter(x => x !== undefined).map(term);
            return `${relName(n.operator)}(${args.join(', ')})`;
        }
        return term(n);
    };
    return expr(ast);
}

async function crossCheckRule(rule) {
    if (!rule.ast) return null;
    const fol = ruleToFol(rule.ast);
    try {
        const res = await fetch('/api/parse/wellformed', {
            method: 'POST', headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ input: fol }),
        });
        const data = await res.json();
        return { ok: !!data.valid, detail: data.valid ? data.type : data.error, fol };
    } catch (err) {
        return { ok: false, detail: String(err?.message ?? err), fol };
    }
}

$('bizConvert').addEventListener('click', async () => {
    const todo = dsl.rules.filter(r => !r.ast);
    if (!dsl.rules.length) { status('no rules to convert yet', ''); return; }
    if (!todo.length) { status('every rule already has an AST', 'ok'); return; }
    let done = 0;
    for (const rule of todo) {
        try {
            const { ast, antlr } = await convertRuleChecked(rule, a =>
                status(`Converting ${done + 1} / ${todo.length}${a > 1 ? ` (fixing — attempt ${a})` : ''}…`));
            rule.ast = ast;
            rule.antlr = antlr;
            done++;
        } catch (err) { status('✗ ' + (err?.message ?? err), 'bad'); renderSummary(); return; }
    }
    const bad = todo.filter(r => r.antlr && !r.antlr.ok).length;
    status(bad ? `converted ${done}, but ${bad} still fail the logic check` : `✓ converted ${done} rule(s) to AST`,
        bad ? 'bad' : 'ok');
    renderSummary();
});

// --- new / save / load --------------------------------------------------------
$('bizNew').addEventListener('click', () => {
    dsl = R.emptyDsl((nameEl.value || 'untitled').trim());
    nameEl.value = dsl.name;
    pending = null; confirmEl.hidden = true; ruleEl.value = ''; status('');
    renderSummary();
});

$('bizSave').addEventListener('click', async () => {
    dsl.name = (nameEl.value || 'untitled').trim();
    try {
        const res = await fetch('/api/dsl/' + encodeURIComponent(dsl.name), {
            method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(dsl),
        });
        if (!res.ok) throw new Error('save failed (' + res.status + ')');
        status('✓ saved "' + dsl.name + '"', 'ok');
        refreshList();
    } catch (err) { status('✗ ' + err.message, 'bad'); }
});

$('bizLoad').addEventListener('click', () => loadDsl(listEl.value || nameEl.value.trim()));

async function loadDsl(name) {
    if (!name) return;
    try {
        const res = await fetch('/api/dsl/' + encodeURIComponent(name));
        if (!res.ok) throw new Error('load failed (' + res.status + ')');
        dsl = await res.json();
        for (const k of ['types', 'relations', 'rules']) dsl[k] = dsl[k] ?? [];
        nameEl.value = dsl.name;
        pending = null; confirmEl.hidden = true; status('');
        renderSummary('loaded "' + dsl.name + '"');
    } catch (err) { status('✗ ' + err.message, 'bad'); }
}

async function refreshList() {
    try {
        const names = await (await fetch('/api/dsl')).json();
        listEl.innerHTML = '<option value="">— saved —</option>'
            + names.map(n => `<option value="${esc(n)}">${esc(n)}</option>`).join('');
    } catch { /* ignore */ }
}

refreshList();
renderSummary();
