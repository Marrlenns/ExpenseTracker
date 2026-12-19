/* Общий JS: графики (Chart.js), подтверждение удаления, автообновление, позиции чека. */
const App = (() => {
    // Цвета графиков под тёмную тему
    if (window.Chart) {
        Chart.defaults.color = '#aab4c8';
        Chart.defaults.borderColor = 'rgba(255, 255, 255, 0.08)';
    }
    const ACCENT = getComputedStyle(document.documentElement).getPropertyValue('--app-accent').trim() || '#4f8cff';

    function fmt(v) {
        return Number(v).toLocaleString(document.documentElement.lang || 'ru', {minimumFractionDigits: 0, maximumFractionDigits: 2});
    }

    function doughnut(id, data) {
        const el = document.getElementById(id);
        if (!el || !data || !data.labels || data.labels.length === 0) return;
        new Chart(el, {
            type: 'doughnut',
            data: {labels: data.labels, datasets: [{data: data.values.map(Number), backgroundColor: data.colors, borderColor: '#1a2130', borderWidth: 2}]},
            options: {
                plugins: {
                    legend: {position: 'right'},
                    tooltip: {callbacks: {label: c => ' ' + c.label + ': ' + fmt(c.parsed)}}
                }
            }
        });
    }

    function bar(id, data, label) {
        const el = document.getElementById(id);
        if (!el || !data || !data.labels) return;
        new Chart(el, {
            type: 'bar',
            data: {labels: data.labels, datasets: [{label: label, data: data.values.map(Number), backgroundColor: ACCENT, borderRadius: 6}]},
            options: {
                plugins: {legend: {display: false}, tooltip: {callbacks: {label: c => ' ' + fmt(c.parsed.y)}}},
                scales: {y: {beginAtZero: true, ticks: {callback: v => fmt(v)}}}
            }
        });
    }

    document.addEventListener('DOMContentLoaded', () => {
        // Подтверждение перед удалением
        document.querySelectorAll('form[data-confirm]').forEach(f =>
            f.addEventListener('submit', e => { if (!confirm(f.dataset.confirm)) e.preventDefault(); }));

        // Автообновление страницы, пока чек распознаётся
        const refresh = document.querySelector('[data-autorefresh]');
        if (refresh) setTimeout(() => location.reload(), Number(refresh.dataset.autorefresh));

        // Перетаскивание файла чека
        const zone = document.getElementById('uploadForm');
        const input = document.getElementById('receiptFile');
        if (zone && input) {
            ['dragenter', 'dragover'].forEach(ev => zone.addEventListener(ev, e => { e.preventDefault(); zone.classList.add('dragover'); }));
            ['dragleave', 'drop'].forEach(ev => zone.addEventListener(ev, e => { e.preventDefault(); zone.classList.remove('dragover'); }));
            zone.addEventListener('drop', e => {
                if (e.dataTransfer.files.length) { input.files = e.dataTransfer.files; zone.submit(); }
            });
        }

        // Позиции чека: добавление/удаление строк и пересчёт суммы
        const table = document.getElementById('itemsTable');
        if (table) {
            const body = table.querySelector('tbody');
            const sumEl = document.getElementById('itemsSum');
            const recalc = () => {
                let s = 0;
                body.querySelectorAll('input[name$=".total"]').forEach(i => s += Number(i.value || 0));
                sumEl.textContent = fmt(s);
            };
            const reindex = () => body.querySelectorAll('tr').forEach((tr, i) =>
                tr.querySelectorAll('[name]').forEach(el => {
                    el.name = el.name.replace(/items\[\d+]/, 'items[' + i + ']');
                    if (el.id) el.id = el.name.replace(/[\[\].]/g, '');
                }));
            document.getElementById('addItemBtn')?.addEventListener('click', () => {
                const tpl = document.getElementById('itemRowTemplate').innerHTML.replaceAll('__INDEX__', body.rows.length);
                body.insertAdjacentHTML('beforeend', tpl);
            });
            body.addEventListener('click', e => {
                const btn = e.target.closest('[data-remove-row]');
                if (btn) { btn.closest('tr').remove(); reindex(); recalc(); }
            });
            body.addEventListener('input', recalc);
            recalc();
        }
    });

    return {doughnut, bar};
})();
