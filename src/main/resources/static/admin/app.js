// show the panel whose tab was clicked and hide the others
const tabs = document.querySelectorAll('.tab');
tabs.forEach(tab => {
    tab.addEventListener('click', () => {
        tabs.forEach(t => {
            const selected = t === tab;
            t.setAttribute('aria-selected', selected);
            document.getElementById(t.getAttribute('aria-controls')).hidden = !selected;
        });
    });
});

// the logical symbols are a fixed set, so they live here rather than coming
// from /api/admin/signature like the constants, operations and relations do
const logicalSymbols = [
    { value: '=', label: '= (equals)' },
    { value: '∧', label: '∧ (and)' },
    { value: '∨', label: '∨ (or)' },
    { value: '→', label: '→ (if)' },
    { value: '↔', label: '↔ (iff)' },
    { value: '~', label: '~ (not)' },
    { value: '∀', label: '∀ (for each)' },
    { value: '∃', label: '∃ (exists)' },
];

// clickable examples: each code snippet plus a note naming its kind
const examples = [
    { code: 'x', note: 'a variable <em>term</em>' },
    { code: 'P', note: 'a constant <em>term</em>' },
    { code: '+(P, Q)', note: 'an operation <em>term</em>' },
    { code: '(P = Q)', note: 'a comparative <em>formula</em>' },
    { code: 'R(P, Q)', note: 'a relation <em>formula</em>' },
    { code: '~(P = Q)', note: 'a negated <em>formula</em>' },
    { code: '(R(P, Q) ∧ S(X, Z))', note: 'a logical <em>formula</em>' },
    { code: '(∀xR(x, P))', note: 'an existential (quantified) <em>formula</em>' },
];

// build the fieldsets and form markup that index.html only provides a mount point for
document.getElementById('builder').innerHTML = `
    <div class="fieldsets">
        <fieldset class="group">
            <legend>Terms <span class="hint">— name a value</span></legend>
            <div class="row">
                <label>Constant
                    <select id="pickConstant"><option value="">insert…</option></select>
                </label>
                <label>Operation
                    <select id="pickOperation"><option value="">insert…</option></select>
                </label>
            </div>
        </fieldset>

        <fieldset class="group">
            <legend>Formulas <span class="hint">— true or false</span></legend>
            <div class="row">
                <label>Relation
                    <select id="pickRelation"><option value="">insert…</option></select>
                </label>
                <label>Logical Symbols
                    <select id="pickLogical"><option value="">insert…</option></select>
                </label>
            </div>
        </fieldset>
    </div>

    <form id="form">
        <input id="input" type="text" autocomplete="off" autofocus
               placeholder="e.g. (R(P, Q) ∧ (∃x(x = P)))">
        <button id="submit" type="submit">Submit</button>
        <button id="tautology" type="button" disabled title="submit a valid formula first">Tautology?</button>
        <button id="truthTable" type="button" disabled title="submit a valid formula first">Truth table</button>
        <button id="ast" type="button" title="show the abstract-syntax tree">AST</button>
    </form>`;

const input = document.getElementById('input');
const result = document.getElementById('result');
const formulaActions = [document.getElementById('tautology'), document.getElementById('truthTable')];

// the formula-only actions apply to whatever was last submitted, so any edit
// disables them until a valid formula is submitted again
function enableFormulaActions(enabled) {
    formulaActions.forEach(b => {
        b.disabled = !enabled;
        b.title = enabled ? b.textContent : 'submit a valid formula first';
    });
}
input.addEventListener('input', () => enableFormulaActions(false));

function insertAtCursor(text) {
    const start = input.selectionStart ?? input.value.length;
    const end = input.selectionEnd ?? input.value.length;
    input.value = input.value.slice(0, start) + text + input.value.slice(end);
    const caret = start + text.length;
    input.setSelectionRange(caret, caret);
    input.focus();
    enableFormulaActions(false);
}

document.querySelectorAll('[data-insert]').forEach(btn => {
    btn.addEventListener('click', () => insertAtCursor(btn.dataset.insert));
});

// insert a chosen symbol from a drop-down, then reset it to its placeholder
function wirePicker(select) {
    select.addEventListener('change', () => {
        if (select.value) insertAtCursor(select.value);
        select.selectedIndex = 0;
    });
}
wirePicker(document.getElementById('pickConstant'));
wirePicker(document.getElementById('pickOperation'));
wirePicker(document.getElementById('pickRelation'));

// the logical symbols are static, so fill the picker from the array directly
// (constants / operations / relations are filled later from /api/admin/signature)
const pickLogical = document.getElementById('pickLogical');
for (const s of logicalSymbols) {
    const opt = document.createElement('option');
    opt.value = s.value;
    opt.textContent = s.label;
    pickLogical.appendChild(opt);
}
wirePicker(pickLogical);

// build the examples list, then wire each snippet to load into the input on click
document.getElementById('examples').innerHTML =
    '<p>Examples (click to try):</p><ul>' +
    examples.map(e => `<li><code>${escapeHtml(e.code)}</code> — ${e.note}</li>`).join('') +
    '</ul>';

document.querySelectorAll('.examples code').forEach(ex => {
    ex.addEventListener('click', () => {
        input.value = ex.textContent;
        input.focus();
        enableFormulaActions(false);
    });
});

document.getElementById('form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
        const res = await fetch('/api/admin/parse', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ input: input.value })
        });
        const data = await res.json();
        if (data.valid) {
            result.className = 'ok';
            result.innerHTML =
                '<span class="type">✓ Valid ' + data.kind + '</span> — ' + data.type +
                '\nParsed as: <code>' + escapeHtml(data.symbol) + '</code>';
            // tautology / truth table apply to formulas only
            enableFormulaActions(data.kind === 'formula');
        } else {
            result.className = 'err';
            result.innerHTML = '<span class="type">✗ Not a valid term or formula</span>\n' +
                escapeHtml(data.error);
            enableFormulaActions(false);
        }
    } catch (err) {
        result.className = 'err';
        result.textContent = 'Request failed: ' + err;
    }
});

document.getElementById('truthTable').addEventListener('click', async () => {
    try {
        const res = await fetch('/api/truth-table', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ input: input.value })
        });
        const data = await res.json();
        if (data.valid) {
            result.className = 'ok';
            result.innerHTML = renderTruthTable(data);
        } else {
            result.className = 'err';
            result.innerHTML = '<span class="type">✗ Not a valid formula</span>\n' +
                escapeHtml(data.error);
        }
    } catch (err) {
        result.className = 'err';
        result.textContent = 'Request failed: ' + err;
    }
});

document.getElementById('ast').addEventListener('click', async () => {
    try {
        const res = await fetch('/api/admin/ast', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ input: input.value })
        });
        const data = await res.json();
        if (data.valid) {
            result.className = 'ok';
            result.innerHTML = '<span class="type">Abstract-syntax tree</span>' +
                '\n<code>' + escapeHtml(data.symbol) + '</code>' +
                '<pre class="tree">' + escapeHtml(data.tree) + '</pre>';
        } else {
            result.className = 'err';
            result.innerHTML = '<span class="type">✗ Not a valid term or formula</span>\n' +
                escapeHtml(data.error);
        }
    } catch (err) {
        result.className = 'err';
        result.textContent = 'Request failed: ' + err;
    }
});

function renderTruthTable(data) {
    const head = data.atoms.map(a => '<th>' + escapeHtml(a) + '</th>').join('') +
        '<th>' + escapeHtml(data.symbol) + '</th>';
    const body = data.rows.map(row => {
        const cells = row.values.map(v => '<td>' + v + '</td>').join('');
        return '<tr>' + cells + '<td class="result">' + row.result + '</td></tr>';
    }).join('');
    return '<span class="type">Truth table</span>' +
        '<table><thead><tr>' + head + '</tr></thead><tbody>' + body + '</tbody></table>';
}

document.getElementById('tautology').addEventListener('click', async () => {
    try {
        const res = await fetch('/api/validate', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ input: input.value })
        });
        const data = await res.json();
        if (data.valid) {
            result.className = data.tautology ? 'ok' : 'err';
            result.innerHTML = '<span class="type">' +
                (data.tautology ? '✓ Tautology' : '✗ Not a tautology') + '</span>' +
                ' — true under ' + (data.tautology ? 'every' : 'some but not every') +
                ' assignment\nFormula: <code>' + escapeHtml(data.symbol) + '</code>';
        } else {
            result.className = 'err';
            result.innerHTML = '<span class="type">✗ Not a valid formula</span>\n' +
                escapeHtml(data.error);
        }
    } catch (err) {
        result.className = 'err';
        result.textContent = 'Request failed: ' + err;
    }
});

// e.g. "+ (takes 2 arguments)" / "% (takes 1 argument)"
function withArgs(def) {
    return def.symbol + ' (takes ' + def.arity + (def.arity === 1 ? ' argument)' : ' arguments)');
}

function fillPicker(id, items) {
    const select = document.getElementById(id);
    for (const it of items) {
        const opt = document.createElement('option');
        opt.value = it.symbol;
        opt.textContent = it.arity > 0 ? withArgs(it) : it.symbol;
        select.appendChild(opt);
    }
}

(async () => {
    let sig = { operations: [], constants: [], relations: [] };
    try {
        sig = await (await fetch('/api/admin/signature')).json();
    } catch (err) { /* leave empty */ }
    fillPicker('pickConstant', sig.constants.map(s => ({ symbol: s, arity: 0 })));
    fillPicker('pickOperation', sig.operations);
    const relSelect = document.getElementById('pickRelation');
    for (const r of sig.relations) {
        const opt = document.createElement('option');
        opt.value = r;
        opt.textContent = r;
        relSelect.appendChild(opt);
    }
})();

function escapeHtml(s) {
    return s.replace(/[&<>]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;' }[c]));
}
