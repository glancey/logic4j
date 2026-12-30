// Data tab (reading B, the data side): author record types from plain English.
// You describe a kind of thing; the model returns its DATA SHAPE — a name and a
// list of plain fields (name + type). Rules are NOT data: anything constraint-
// shaped is dropped at ingest.
//
// Fields are SHARED Data Attributes: each distinct attribute is defined once, and
// a Record Type's attributes list just names those attributes. The model exports
// as JavaScript — each attribute and each record is a `const`, and a record's
// attributes array references the attribute consts by name (plain reference, so
// "email" defined for Customer is the same object Supplier uses). This is not the
// Attribute Reference concept; attributes are the Data Attributes themselves.
import { Ollama } from 'https://esm.sh/ollama/browser';

// Ollama config mirrors the Business tab's proven setup (stream + think:false).
const HOST = 'http://192.168.86.144:11434';
const MODEL = 'gemma4:12b';
const ollama = new Ollama({ host: HOST });

const R = globalThis.records;
const B = R.build;
const SCALARS = ['text', ...R.sorts];   // the primitive types a field may carry

const attrs = {};      // name -> { name, type } : the shared pool of Data Attributes
const records = {};    // name -> { name, fields:[attrName,...] } : records naming pool attributes
let pending = null;    // the record type currently in the confirm editor: { name, attributes:[{name,type}] }
let queue = [];        // further parsed record types awaiting confirmation (one prompt can describe several)
let showJs = false;    // model view: summary vs the serialized JavaScript

const $ = id => document.getElementById(id);
const esc = s => String(s).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
const statusEl = $('dataStatus');
function status(msg, state) { statusEl.textContent = msg ?? ''; statusEl.dataset.state = state ?? ''; }

// A field's type may be a scalar, "list of <scalar>", or the name of another
// record type in the model (optionally "list of" that) — the datalist suggestions.
function typeOptions() {
    const recs = Object.keys(records).filter(n => n !== (pending?.name ?? ''));
    const base = [...SCALARS, ...recs];
    return [...base, ...base.map(t => 'list of ' + t)];
}

// Build the in-memory universe records.validate() checks: each shared attribute is
// one Data Attribute object, placed standalone AND inlined (same object identity)
// into every record that names it — mirroring the `const`-and-reference JavaScript
// the model exports. A record's attributes are Data Attributes, never references.
function buildUniverse(extraAttrs = {}, extraRecords = {}) {
    const poolSrc = { ...attrs, ...extraAttrs };
    const recs = { ...records, ...extraRecords };
    const pool = {};   // name -> Data Attribute object, built once and shared by identity
    for (const a of Object.values(poolSrc)) pool[a.name] = B.attribute(a.name, a.type);
    const universe = {};
    for (const name in pool) universe[name] = pool[name];                 // standalone const
    for (const r of Object.values(recs))
        universe[r.name] = B.recordType(r.name, r.fields.map(n => pool[n]).filter(Boolean));
    return universe;
}

// ---- parse: English -> a proposed record type --------------------------------
function systemPrompt() {
    const defined = Object.keys(attrs);
    const known = defined.length
        ? `\nAlready-defined attributes you should reuse by the same name when they mean the same field: ${defined.join(', ')}.`
        : '';
    return [
        'You read an English description of ONE OR MORE kinds of thing and return their DATA SHAPE — nothing else.',
        'For EACH thing, identify its NAME (a short singular noun, e.g. "Customer") and its DATA ATTRIBUTES:',
        'each attribute is a plain field with a name and a type.',
        'Rules, constraints, conditions, defaults and computations are NOT data — ignore them entirely,',
        'even when the sentence states a rule about a field; keep only the field itself.',
        `A field\'s type is ONE of: ${SCALARS.join(', ')}; or "list of <type>"; or the name of another record type.${known}`,
        'Respond with ONLY a JSON ARRAY, one object per thing, no prose (an array even for a single thing):',
        '[{"concept":"Record Type","settings":{"name":"<Name>","attributes":['
        + '{"concept":"Data Attribute","settings":{"name":"<field>","type":"<type>"}}]}}]'
    ].join('\n');
}

// Extract every top-level JSON object from the reply, by brace matching (string-
// aware). This tolerates the model answering with a JSON array, several objects
// run together, or a single object — and ignores any ``` fences or stray prose,
// so describing more than one record type in one prompt parses cleanly.
function extractJsonObjects(text) {
    const objs = [];
    let depth = 0, start = -1, inStr = false, escaped = false;
    for (let k = 0; k < text.length; k++) {
        const c = text[k];
        if (inStr) {
            if (escaped) escaped = false;
            else if (c === '\\') escaped = true;
            else if (c === '"') inStr = false;
        } else if (c === '"') {
            inStr = true;
        } else if (c === '{') {
            if (depth++ === 0) start = k;
        } else if (c === '}' && depth > 0 && --depth === 0 && start >= 0) {
            try { objs.push(JSON.parse(text.slice(start, k + 1))); } catch { /* skip */ }
            start = -1;
        }
    }
    return objs;
}

// Normalise the model's reply, keeping ONLY genuine data fields (a name AND a
// plain type). A constraint/rule carries no `type`, so it falls away here — the
// enforcement of "rules are not data" at the boundary.
function normalise(found) {
    const s = found?.settings ?? found ?? {};
    const atts = (s.attributes ?? found?.attributes ?? []).map(a => {
        const as = a?.settings ?? a ?? {};
        return { name: String(as.name ?? '').trim(), type: String(as.type ?? '').trim() };
    }).filter(a => a.name && a.type);
    return { name: String(s.name ?? found?.name ?? '').trim(), attributes: atts };
}

$('dataForm').addEventListener('submit', async e => {
    e.preventDefault();
    const english = $('dataText').value.trim();
    if (!english) return;
    status('Parsing…');
    $('dataConfirm').hidden = true;
    try {
        const stream = await ollama.chat({
            model: MODEL, stream: true, think: false, options: { temperature: 0 },
            messages: [{ role: 'system', content: systemPrompt() }, { role: 'user', content: english }],
        });
        let content = '';
        for await (const part of stream) content += part.message?.content ?? '';
        const found = extractJsonObjects(content).map(normalise).filter(r => r.attributes.length);
        if (!found.length) { status('no data fields found in that description', 'bad'); return; }
        // reuse a pooled attribute's type when the model proposes the same field name
        for (const rt of found) for (const f of rt.attributes) if (!f.type && attrs[f.name]) f.type = attrs[f.name].type;
        queue = found;
        nextPending();
        status(queue.length ? `${queue.length} more to confirm after this one` : '');
    } catch (err) {
        status('✗ ' + (err?.message ?? err), 'bad');
    }
});

// ---- confirmation editor -----------------------------------------------------
function attrRow(a) {
    const shared = attrs[a.name] ? ' title="reuses the shared attribute"' : '';
    return `<div class="attr-row"${shared}>`
        + `<input class="a-name" list="dataAttrNames" value="${esc(a.name)}" placeholder="field">`
        + `<span class="attr-sep">:</span>`
        + `<input class="a-type" list="dataTypeOptions" value="${esc(a.type)}" placeholder="type">`
        + (attrs[a.name] ? `<span class="shared-tag">shared</span>` : '')
        + `<button type="button" class="chip-x" title="remove">✕</button></div>`;
}

// Move to the next parsed record type (if any) in the confirm editor. Returns
// true when one was shown, false when the queue is drained and the editor hidden.
function nextPending() {
    pending = queue.shift() ?? null;
    if (!pending) { $('dataConfirm').hidden = true; return false; }
    renderConfirm();
    return true;
}

function renderConfirm() {
    $('dataName').value = pending.name;
    $('dataAttrs').innerHTML = pending.attributes.map(attrRow).join('')
        + `<button type="button" class="chip-add" id="dataAddRow">+ field</button>`;
    $('dataTypeOptions').innerHTML = typeOptions().map(t => `<option value="${esc(t)}">`).join('');
    $('dataAttrNames').innerHTML = Object.keys(attrs).map(n => `<option value="${esc(n)}">`).join('');
    $('dataConfirm').hidden = false;
    updateProblems();
}

// Read the editor DOM back into our plain shape (the source of truth on submit).
function collect() {
    const rows = [...$('dataAttrs').querySelectorAll('.attr-row')].map(row => ({
        name: row.querySelector('.a-name').value.trim(),
        type: row.querySelector('.a-type').value.trim(),
    })).filter(a => a.name || a.type);
    return { name: $('dataName').value.trim(), attributes: rows };
}

// Validate the pending record within the whole model (so types resolve), and show
// only the problems that belong to this record or its own new attributes.
function updateProblems() {
    const p = collect();
    const recName = p.name || '(unnamed)';
    const newAttrs = {};
    for (const f of p.attributes) if (f.name && f.type && !attrs[f.name]) newAttrs[f.name] = f;
    const rec = { [recName]: { name: recName, fields: p.attributes.filter(f => f.name && (f.type || attrs[f.name])).map(f => f.name) } };
    const relevant = new Set([recName, ...Object.keys(newAttrs)]);
    const mine = R.validate(buildUniverse(newAttrs, rec))
        .filter(pr => relevant.has(pr.split(/[.:]/)[0]));
    $('dataProblems').innerHTML = mine.map(m => '⚠ ' + esc(m)).join('<br>');
}

$('dataConfirm').addEventListener('input', updateProblems);
$('dataConfirm').addEventListener('click', e => {
    if (e.target.id === 'dataAddRow') {
        pending = collect();
        pending.attributes.push({ name: '', type: '' });
        renderConfirm();
    } else if (e.target.classList.contains('chip-x')) {
        e.target.closest('.attr-row').remove();
        updateProblems();
    }
});

$('dataCancel').addEventListener('click', () => {
    // skip this one; move on to the next parsed type, if the prompt described several
    if (nextPending()) status(queue.length ? `skipped · ${queue.length} more to confirm after this one` : 'skipped');
    else { $('dataText').value = ''; status('skipped', ''); }
});

$('dataAdd').addEventListener('click', () => {
    const p = collect();
    const fields = p.attributes.filter(a => a.name && a.type);
    if (!p.name) { status('give the record type a name', 'bad'); return; }
    if (!fields.length) { status('a record type needs at least one field', 'bad'); return; }

    const reused = [], conflicts = [];
    for (const f of fields) {
        const existing = attrs[f.name];
        if (!existing) attrs[f.name] = { name: f.name, type: f.type };          // define in the pool
        else if (existing.type !== f.type) conflicts.push(`${f.name} (${existing.type})`); // keep the pooled type
        else reused.push(f.name);
    }
    const overwrite = Object.prototype.hasOwnProperty.call(records, p.name);
    records[p.name] = { name: p.name, fields: fields.map(f => f.name) };        // name the pooled attributes

    const note = `✓ ${overwrite ? 'updated' : 'added'} "${p.name}"`
        + (reused.length ? ` · reused ${reused.join(', ')}` : '')
        + (conflicts.length ? ` · kept existing type for ${conflicts.join(', ')}` : '');
    renderModel();
    // advance to the next parsed record type, if this prompt described several
    const more = queue.length;
    if (!nextPending()) { pending = null; $('dataText').value = ''; }
    status(note + (more ? ` · ${more} more to confirm` : ''), 'ok');
});

// ---- serialize to JavaScript -------------------------------------------------
// Each attribute and each record becomes `const <ident> = { … };`. A record's
// attributes array lists the attribute consts by their ident, so a shared
// attribute is defined once and referenced wherever it is used.
function jsIdent(name, used) {
    let base = String(name).trim().toLowerCase().replace(/[^a-z0-9]+/g, '_').replace(/^_+|_+$/g, '');
    if (!base || /^[0-9]/.test(base)) base = '_' + base;
    let id = base, i = 2;
    while (used.has(id)) id = `${base}_${i++}`;
    used.add(id);
    return id;
}

function serializeJs() {
    const used = new Set();
    const attrId = {};   // attribute name -> js ident (so records can reference it)
    const q = s => JSON.stringify(s);
    const parts = [];

    for (const a of Object.values(attrs)) {
        const id = jsIdent(a.name, used);
        attrId[a.name] = id;
        parts.push(`const ${id} = {\n    concept: "Data Attribute",\n    settings: { name: ${q(a.name)}, type: ${q(a.type)} }\n};`);
    }
    for (const r of Object.values(records)) {
        const id = jsIdent(r.name, used);
        const list = r.fields.map(n => attrId[n]).filter(Boolean).join(', ');
        parts.push(`const ${id} = {\n    concept: "Record Type",\n    settings: {\n        name: ${q(r.name)},\n        attributes: [${list}]\n    }\n};`);
    }
    return parts.join('\n\n');
}

// ---- add a record type directly (no English) ---------------------------------
$('dataNewType').addEventListener('click', () => {
    pending = { name: '', attributes: [{ name: '', type: '' }] };
    renderConfirm();
    $('dataName').focus();
    status('');
});

// ---- save the AST as a JavaScript file ---------------------------------------
$('dataSave').addEventListener('click', () => {
    if (!Object.keys(records).length && !Object.keys(attrs).length) { status('nothing to save yet', 'bad'); return; }
    const name = (($('dataFile').value || 'data-model').trim().replace(/[^A-Za-z0-9_-]+/g, '-')) || 'data-model';
    const blob = new Blob([serializeJs() + '\n'], { type: 'text/javascript' });
    const url = URL.createObjectURL(blob);
    const a = Object.assign(document.createElement('a'), { href: url, download: name + '.js' });
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    status('✓ saved ' + name + '.js', 'ok');
});

// ---- the data model so far ---------------------------------------------------
$('dataToggleView').addEventListener('click', () => {
    showJs = !showJs;
    $('dataToggleView').textContent = showJs ? 'Show summary' : 'Show JS';
    renderModel();
});

// which records reference a given shared attribute
const usersOf = name => Object.values(records).filter(r => r.fields.includes(name)).map(r => r.name);

function renderModel(note) {
    const viewEl = $('dataModel');
    if (note) status(note, note.startsWith('✓') ? 'ok' : '');
    if (!Object.keys(attrs).length && !Object.keys(records).length) {
        viewEl.innerHTML = '<p class="muted">no record types yet</p>';
        return;
    }

    const problems = R.validate(buildUniverse());

    if (showJs) {
        viewEl.innerHTML = `<pre class="biz-json">${esc(serializeJs())}</pre>`
            + (problems.length ? `<p class="bad">⚠ ${problems.map(esc).join('<br>⚠ ')}</p>` : '');
        return;
    }

    const attrList = Object.values(attrs).map(a => {
        const used = usersOf(a.name);
        return `<div class="pool-attr"><code>${esc(a.name)}</code>`
            + `<span class="muted"> : ${esc(a.type)}</span>`
            + (used.length ? `<span class="muted"> — used by ${used.map(esc).join(', ')}</span>`
                           : `<span class="muted"> — unused</span>`)
            + `</div>`;
    }).join('') || '<p class="muted">none yet</p>';

    const recList = Object.values(records).map(r => {
        const fields = r.fields.map(n =>
            `<span class="tag">${esc(n)}<span class="muted"> : ${esc(attrs[n]?.type ?? '?')}</span></span>`).join(' ');
        return `<div class="rec-card"><h3>${esc(r.name)}</h3>${fields || '<span class="muted">no fields</span>'}</div>`;
    }).join('') || '<p class="muted">none yet</p>';

    viewEl.innerHTML =
        `<h3 class="sect">Attributes (shared)</h3>${attrList}`
        + `<h3 class="sect">Record types</h3>${recList}`
        + (problems.length ? `<p class="bad">⚠ ${problems.map(esc).join('<br>⚠ ')}</p>` : '');
}

renderModel();
