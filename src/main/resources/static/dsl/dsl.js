// Build the DSL tab: a left menu of record types (from records.js) whose links
// pretty-print the selected record type into the right-hand panel.
const dslMenu = document.getElementById('dslMenu');
const dslView = document.getElementById('dslView');
const dslLinks = [];

for (const [key, record] of Object.entries(records)) {
    const link = document.createElement('button');
    link.className = 'dsl-link';
    link.textContent = record.settings.name;
    link.addEventListener('click', () => {
        dslLinks.forEach(l => l.setAttribute('aria-current', l === link));
        dslView.textContent = JSON.stringify(record, null, 2);
    });
    dslLinks.push(link);
    dslMenu.appendChild(link);
}
