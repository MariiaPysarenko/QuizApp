/**
 * Сторінка викладача «Студенти»: рейтинг, зона ризику і зведення по групі.
 * Дані — GET /api/teacher/students; сортування й фільтр працюють у браузері.
 */
import { api } from './api.js';
import { formatNumber, h, mount } from './dom.js';
import { plural } from './labels.js';

const COLUMNS = [
    { key: 'rank', label: '№', num: true },
    { key: 'name', label: 'Студент' },
    { key: 'attempts', label: 'Спроби', num: true },
    { key: 'averagePercent', label: 'Середній', num: true },
    { key: 'bestPercent', label: 'Кращий', num: true },
    { key: null, label: 'Динаміка' },
    { key: 'mistakes', label: 'Помилки', num: true, title: 'Неправильних або пропущених відповідей у квізах' },
    { key: 'openMistakes', label: 'Не виправлено', num: true },
    { key: 'practiceSessions', label: 'Практика', num: true, title: 'Скільки разів працював над помилками' },
    { key: 'quizTimeSeconds', label: 'Час на квізи', num: true },
    { key: 'lastActivity', label: 'Активність', num: true },
];

export async function studentsPage(page) {
    const students = await api('GET', '/teacher/students');
    if (students.length === 0) {
        mount(page,
            h('h1', null, 'Студенти'),
            h('div', { class: 'empty' },
                h('p', null, 'Ще ніхто не проходив ваші квізи.'),
                h('p', null, 'Коли студенти завершать перші спроби, тут з\'явиться рейтинг і зона ризику.')));
        return;
    }

    const state = { sortKey: 'rank', ascending: true, riskOnly: false };
    const tableHolder = h('div', { class: 'table-wrap' });
    const riskToggle = h('label', { class: 'switch' },
        h('input', {
            type: 'checkbox',
            onchange: event => { state.riskOnly = event.target.checked; renderTable(); },
        }),
        'Лише зона ризику');

    mount(page,
        h('h1', null, 'Студенти'),
        summary(students),
        riskSection(students),
        h('div', { class: 'page-head section-head' }, h('h2', null, 'Рейтинг'), riskToggle),
        tableHolder,
        h('p', { class: 'meta' },
            'Рейтинг — за середнім результатом у ваших квізах; за рівного середнього вище той, хто пройшов більше спроб.'));
    renderTable();

    function renderTable() {
        const rows = students
            .filter(student => !state.riskOnly || student.risks.length > 0)
            .sort(compareBy(state.sortKey, state.ascending));
        mount(tableHolder, h('table', { class: 'table ranking' },
            h('thead', null, h('tr', null, COLUMNS.map(column => headerCell(column)))),
            h('tbody', null, rows.map(studentRow))));
    }

    function headerCell(column) {
        if (!column.key) {
            return h('th', null, column.label);
        }
        const active = state.sortKey === column.key;
        return h('th', { class: column.num ? 'num' : null, title: column.title ?? null, 'aria-sort': active ? (state.ascending ? 'ascending' : 'descending') : null },
            h('button', {
                class: `sort ${active ? 'active' : ''}`, type: 'button',
                onclick: () => {
                    state.ascending = active ? !state.ascending : column.key === 'rank' || column.key === 'name';
                    state.sortKey = column.key;
                    renderTable();
                },
            }, column.label, active ? (state.ascending ? ' ↑' : ' ↓') : ''));
    }
}

function compareBy(key, ascending) {
    return (a, b) => {
        const x = key === 'lastActivity' ? Date.parse(a[key]) : a[key];
        const y = key === 'lastActivity' ? Date.parse(b[key]) : b[key];
        const order = typeof x === 'string' ? x.localeCompare(y) : x - y;
        return (ascending ? order : -order) || a.rank - b.rank;
    };
}

function summary(students) {
    const atRisk = students.filter(student => student.risks.length > 0).length;
    const average = students.reduce((sum, student) => sum + student.averagePercent, 0) / students.length;
    const fixed = students.reduce((sum, student) => sum + student.fixedMistakes, 0);
    const open = students.reduce((sum, student) => sum + student.openMistakes, 0);
    const fixedShare = fixed + open === 0 ? 100 : (fixed / (fixed + open)) * 100;
    return h('div', { class: 'stats' },
        stat('Студентів', String(students.length)),
        stat('Середній результат', `${formatNumber(Math.round(average * 10) / 10)}%`),
        stat('Виправлено помилок', `${Math.round(fixedShare)}%`, `${fixed} з ${fixed + open}`),
        stat('У зоні ризику', String(atRisk), null, atRisk > 0 ? 'stat-alert' : null));
}

function stat(label, value, hint, extraClass) {
    return h('div', { class: `card stat ${extraClass ?? ''}` },
        h('span', { class: 'stat-label' }, label),
        h('span', { class: 'stat-value' }, value),
        hint && h('span', { class: 'stat-hint' }, hint));
}

function riskSection(students) {
    const atRisk = students.filter(student => student.risks.length > 0);
    if (atRisk.length === 0) {
        return h('div', { class: 'notice notice-success' }, 'Нікого в зоні ризику — усі студенти в робочому темпі.');
    }
    return h('section', { class: 'risk-section' },
        h('h2', null, 'Потребують уваги'),
        h('div', { class: 'grid' }, atRisk.map(student =>
            h('article', { class: 'card risk-card' },
                h('h3', null, student.name),
                h('p', { class: 'meta' }, student.email),
                h('p', { class: 'meta' }, `Середній ${formatNumber(student.averagePercent)}% · `
                    + plural(student.attempts, 'спроба', 'спроби', 'спроб')),
                h('ul', { class: 'risk-list' }, student.risks.map(risk =>
                    h('li', { class: `risk risk-${risk.code.toLowerCase()}` }, risk.message)))))));
}

function studentRow(student) {
    return h('tr', { class: student.risks.length > 0 ? 'row-risk' : null },
        h('td', { class: 'num' }, rankMark(student.rank)),
        h('td', null,
            h('span', { class: 'student-name' }, student.name),
            student.risks.length > 0 && h('span', { class: 'badge badge-risk', title: student.risks.map(risk => risk.message).join('\n') }, 'ризик'),
            h('span', { class: 'student-email' }, student.email)),
        h('td', { class: 'num' }, student.attempts),
        h('td', { class: 'num' }, `${formatNumber(student.averagePercent)}%`),
        h('td', { class: 'num' }, `${formatNumber(student.bestPercent)}%`),
        h('td', null, sparkline(student.recentPercents)),
        h('td', { class: 'num' }, student.mistakes),
        h('td', { class: 'num' }, student.openMistakes),
        h('td', { class: 'num' }, student.practiceSessions),
        h('td', { class: 'num' }, formatDuration(student.quizTimeSeconds)),
        h('td', { class: 'num', title: new Date(student.lastActivity).toLocaleString('uk-UA') }, daysAgo(student.lastActivity)));
}

function rankMark(rank) {
    return rank <= 3 ? h('span', { class: `medal medal-${rank}` }, String(rank)) : String(rank);
}

/** Міні-графік результатів 0–100% на SVG. */
function sparkline(values) {
    const width = 90;
    const height = 26;
    const svg = svgElement('svg', { width, height, viewBox: `0 0 ${width} ${height}`, class: 'sparkline', role: 'img',
        'aria-label': `Результати: ${values.map(value => `${formatNumber(value)}%`).join(', ')}` });
    if (values.length === 0) {
        return svg;
    }
    const step = values.length > 1 ? (width - 6) / (values.length - 1) : 0;
    const points = values.map((value, i) => [3 + i * step, height - 3 - (value / 100) * (height - 6)]);
    if (points.length > 1) {
        svg.append(svgElement('polyline', { points: points.map(point => point.join(',')).join(' '), class: 'sparkline-line' }));
    }
    const [lastX, lastY] = points[points.length - 1];
    svg.append(svgElement('circle', { cx: lastX, cy: lastY, r: 2.6, class: 'sparkline-dot' }));
    return svg;
}

function svgElement(tag, attributes) {
    const element = document.createElementNS('http://www.w3.org/2000/svg', tag);
    for (const [name, value] of Object.entries(attributes)) {
        element.setAttribute(name, value);
    }
    return element;
}

function formatDuration(seconds) {
    const minutes = Math.round(seconds / 60);
    if (minutes < 60) {
        return `${minutes} хв`;
    }
    return `${Math.floor(minutes / 60)} год ${minutes % 60} хв`;
}

function daysAgo(iso) {
    const days = Math.floor((Date.now() - Date.parse(iso)) / 86_400_000);
    if (days <= 0) {
        return 'сьогодні';
    }
    if (days === 1) {
        return 'вчора';
    }
    return `${plural(days, 'день', 'дні', 'днів')} тому`;
}
