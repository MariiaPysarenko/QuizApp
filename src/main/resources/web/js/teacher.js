/**
 * Сторінки викладача: мої квізи, перегляд із правильними відповідями, публікація,
 * створення квізу вручну, імпорт із Google Forms і рейтинг студентів.
 */
import { api } from './api.js';
import { field, formatNumber, h, mount, notice, withStatus } from './dom.js';
import { firstName, plural, quizMeta, statusBadge } from './labels.js';
import { studentsPage } from './students.js';

export const teacherPages = {
    home: '/home',
    nav: [['Головна', '/home'], ['Мої квізи', '/quizzes'], ['Студенти', '/students'], ['Новий квіз', '/quizzes/new'],
        ['Імпорт з Google Forms', '/import']],
    routes: {
        '/home': homePage,
        '/quizzes': quizListPage,
        '/quizzes/new': newQuizPage,
        '/quizzes/:id': quizPage,
        '/import': importPage,
        '/students': studentsPage,
    },
};

/** Головна викладача: зведення, хто потребує уваги, чернетки і швидкі дії. */
async function homePage(page, params, ctx) {
    const [quizzes, students] = await Promise.all([api('GET', '/quizzes'), api('GET', '/teacher/students')]);
    const drafts = quizzes.filter(quiz => quiz.status === 'DRAFT');
    const published = quizzes.length - drafts.length;
    const atRisk = students.filter(student => student.risks.length > 0);

    mount(page,
        h('div', { class: 'page-head welcome' },
            h('div', null,
                h('h1', null, `Вітаємо, ${firstName(ctx.user)}!`),
                h('p', { class: 'lead' }, atRisk.length > 0
                    ? `${plural(atRisk.length, 'студент потребує', 'студенти потребують', 'студентів потребують')} уваги.`
                    : quizzes.length === 0 ? 'Почніть із першого квізу.' : 'Група працює в робочому темпі.')),
            h('div', { class: 'actions' },
                h('a', { class: 'button', href: '#/import' }, 'Імпорт з Google Forms'),
                h('a', { class: 'button primary', href: '#/quizzes/new' }, 'Новий квіз'))),
        h('div', { class: 'stats' },
            stat('Опубліковано', String(published)),
            stat('Чернетки', String(drafts.length)),
            stat('Студентів', String(students.length)),
            stat('У зоні ризику', String(atRisk.length), atRisk.length > 0 ? 'stat-alert' : 'stat-good')),
        quizzes.length === 0 && h('section', { class: 'card callout' },
            h('div', null,
                h('h2', null, 'Перший квіз — за хвилину'),
                h('p', { class: 'muted' }, 'Створіть квіз вручну або вставте посилання на готову Google Form у режимі «Тест».')),
            h('a', { class: 'button primary big', href: '#/import' }, 'Імпортувати')),
        atRisk.length > 0 && h('div', { class: 'page-head section-head' },
            h('h2', null, 'Потребують уваги'),
            h('a', { href: '#/students' }, 'Усі студенти →')),
        atRisk.length > 0 && h('div', { class: 'grid' }, atRisk.slice(0, 3).map(student =>
            h('article', { class: 'card risk-card' },
                h('h3', null, student.name),
                h('p', { class: 'meta' }, student.email),
                h('p', { class: 'meta' }, `Середній ${formatNumber(student.averagePercent)}%`),
                h('ul', { class: 'risk-list' }, student.risks.slice(0, 2).map(risk =>
                    h('li', { class: `risk risk-${risk.code.toLowerCase()}` }, risk.message)))))),
        drafts.length > 0 && h('div', { class: 'page-head section-head' },
            h('h2', null, 'Чернетки'),
            h('a', { href: '#/quizzes' }, 'Усі квізи →')),
        drafts.length > 0 && h('ul', { class: 'recent' }, drafts.slice(0, 5).map(quiz =>
            h('li', { class: 'card recent-item' },
                h('a', { class: 'recent-title', href: `#/quizzes/${quiz.id}` }, quiz.title),
                h('span', { class: 'meta' }, quizMeta(quiz)),
                publishButton(quiz.id, () => ctx.navigate('/home'))))));
}

function stat(label, value, extraClass) {
    return h('div', { class: `card stat ${extraClass ?? ''}` },
        h('span', { class: 'stat-label' }, label),
        h('span', { class: 'stat-value' }, value));
}

async function quizListPage(page, params, ctx) {
    const quizzes = await api('GET', '/quizzes');
    mount(page,
        h('div', { class: 'page-head' },
            h('h1', null, 'Мої квізи'),
            h('div', { class: 'actions' },
                h('a', { class: 'button', href: '#/import' }, 'Імпорт з Google Forms'),
                h('a', { class: 'button primary', href: '#/quizzes/new' }, 'Новий квіз'))),
        quizzes.length === 0
            ? h('div', { class: 'empty' },
                h('p', null, 'Квізів ще немає.'),
                h('p', null, 'Створіть перший квіз вручну або імпортуйте готову форму з Google Forms.'))
            : h('div', { class: 'grid' }, quizzes.map(quiz => quizCard(quiz, ctx))));
}

function quizCard(quiz, ctx) {
    return h('article', { class: 'card quiz-card' },
        h('div', { class: 'quiz-card-head' },
            h('h2', null, h('a', { href: `#/quizzes/${quiz.id}` }, quiz.title)),
            statusBadge(quiz.status)),
        quiz.description && h('p', { class: 'muted clamp' }, quiz.description),
        h('p', { class: 'meta' }, quizMeta(quiz)),
        h('div', { class: 'actions' },
            h('a', { class: 'button', href: `#/quizzes/${quiz.id}` }, 'Переглянути'),
            quiz.status === 'DRAFT' && publishButton(quiz.id, () => ctx.navigate('/quizzes'))));
}

function publishButton(quizId, onDone) {
    const button = h('button', {
        class: 'primary', type: 'button',
        onclick: async () => {
            button.disabled = true;
            try {
                await api('POST', `/quizzes/${quizId}/publish`);
                onDone();
            } catch (error) {
                button.disabled = false;
                button.after(notice('error', error.message));
            }
        },
    }, 'Опублікувати');
    return button;
}

async function quizPage(page, { id }, ctx) {
    const quiz = await api('GET', `/quizzes/${id}`);
    mount(page,
        h('a', { class: 'back', href: '#/quizzes' }, '← Мої квізи'),
        h('div', { class: 'page-head' },
            h('div', null,
                h('h1', null, quiz.title, ' ', statusBadge(quiz.status)),
                quiz.description && h('p', { class: 'lead' }, quiz.description),
                h('p', { class: 'meta' }, quizMeta({ ...quiz, questionCount: quiz.questions.length }))),
            quiz.status === 'DRAFT' && h('div', { class: 'actions' },
                publishButton(quiz.id, () => ctx.navigate(`/quizzes/${quiz.id}`)))),
        quiz.status === 'DRAFT' && notice('info', 'Це чернетка: студенти побачать квіз після публікації.'),
        h('ol', { class: 'questions' }, quiz.questions.map(question =>
            h('li', { class: 'card question' },
                h('div', { class: 'question-head' },
                    h('h3', null, question.text),
                    h('span', { class: 'points' }, `${formatNumber(question.points)} б.`)),
                h('ul', { class: 'options-view' }, question.options.map(option =>
                    h('li', { class: option.correct ? 'correct' : null },
                        option.correct ? '✓ ' : '', option.text))),
                question.explanation && h('p', { class: 'explanation' }, question.explanation)))));
}

/* ---------- Створення квізу ---------- */

function newQuizPage(page, params, ctx) {
    const status = h('div');
    const questionList = h('ol', { class: 'questions' });
    let questionCounter = 0;

    const form = h('form', { class: 'quiz-form', onsubmit: submit, novalidate: false },
        h('section', { class: 'card' },
            field('Назва', h('input', { name: 'title', required: true, maxlength: 200 })),
            field('Опис', h('textarea', { name: 'description', rows: 2, maxlength: 2000 })),
            h('div', { class: 'row' },
                field('Оцінювання', h('select', { name: 'scoringMode' },
                    h('option', { value: 'WEIGHTED' }, 'За балами'),
                    h('option', { value: 'PENALTY' }, 'Зі штрафом за неправильну відповідь')),
                    'Штраф — мінус чверть балів запитання за неправильну відповідь.'),
                field('Обмеження часу, хв', h('input', { name: 'timeLimit', type: 'number', min: 1, max: 600 }),
                    'Порожньо — без обмеження.'))),
        questionList,
        h('button', { class: 'button add', type: 'button', onclick: () => addQuestion() }, '+ Додати запитання'),
        status,
        h('div', { class: 'actions sticky-actions' },
            h('a', { class: 'button', href: '#/quizzes' }, 'Скасувати'),
            h('button', { class: 'primary', type: 'submit' }, 'Зберегти чернетку')));

    function addQuestion() {
        questionCounter += 1;
        const name = `correct-${questionCounter}`;
        const options = h('div', { class: 'option-list' });
        const item = h('li', { class: 'card question question-editor' },
            h('div', { class: 'question-head' },
                field('Запитання', h('textarea', { class: 'q-text', rows: 2, required: true })),
                h('button', {
                    class: 'link danger', type: 'button', title: 'Видалити запитання',
                    onclick: () => { item.remove(); renumber(); },
                }, 'Видалити')),
            h('p', { class: 'field-label' }, 'Варіанти — позначте правильний'),
            options,
            h('button', { class: 'link', type: 'button', onclick: () => addOption(options, name) }, '+ Варіант'),
            h('div', { class: 'row' },
                field('Бали', h('input', { class: 'q-points', type: 'number', min: 1, value: '1', required: true })),
                field('Пояснення (показується після відповіді)', h('input', { class: 'q-explanation' }))));
        addOption(options, name, true);
        addOption(options, name);
        questionList.append(item);
        renumber();
        item.querySelector('.q-text').focus();
    }

    function addOption(container, name, checked = false) {
        const row = h('div', { class: 'option-row' },
            h('input', { type: 'radio', name, checked, required: true, title: 'Правильна відповідь' }),
            h('input', { class: 'o-text', required: true, placeholder: 'Текст варіанта' }),
            h('button', {
                class: 'link danger', type: 'button', title: 'Видалити варіант',
                onclick: () => row.remove(),
            }, '×'));
        container.append(row);
    }

    function renumber() {
        questionList.querySelectorAll(':scope > li').forEach((item, i) => {
            item.querySelector('.field-label').textContent = `Запитання ${i + 1}`;
        });
    }

    function toRequest() {
        const data = new FormData(form);
        const minutes = Number(data.get('timeLimit'));
        return {
            title: data.get('title'),
            description: data.get('description') || null,
            scoringMode: data.get('scoringMode'),
            timeLimitSeconds: minutes > 0 ? Math.round(minutes * 60) : null,
            questions: [...questionList.children].map(item => ({
                text: item.querySelector('.q-text').value,
                points: Number(item.querySelector('.q-points').value),
                explanation: item.querySelector('.q-explanation').value || null,
                options: [...item.querySelectorAll('.option-row')].map(row => ({
                    text: row.querySelector('.o-text').value,
                    correct: row.querySelector('input[type="radio"]').checked,
                })),
            })),
        };
    }

    async function submit(event) {
        event.preventDefault();
        await withStatus(form, status, async () => {
            const quiz = await api('POST', '/quizzes', toRequest());
            ctx.navigate(`/quizzes/${quiz.id}`);
        });
    }

    mount(page,
        h('a', { class: 'back', href: '#/quizzes' }, '← Мої квізи'),
        h('h1', null, 'Новий квіз'),
        form);
    addQuestion();
}

/* ---------- Імпорт з Google Forms ---------- */

function importPage(page, params, ctx) {
    const status = h('div');
    const report = h('div');
    const form = h('form', { class: 'card', onsubmit: submit },
        field('Посилання на Google Form',
            h('input', {
                name: 'formUrl', type: 'text', required: true,
                placeholder: 'https://docs.google.com/forms/d/…/edit',
            }),
            'Потрібне посилання на редагування (з адресного рядка, коли форма відкрита для редагування), а не «для відповідей».'),
        h('ul', { class: 'hints' },
            h('li', null, 'Форма має бути в режимі «Тест» із позначеними правильними відповідями.'),
            h('li', null, 'Імпортуються запитання «Один зі списку» та «Спадний список», решта — пропускаються зі звітом.'),
            h('li', null, 'Під час першого імпорту на комп\'ютері з сервером відкриється вікно входу в Google.')),
        status,
        h('button', { class: 'primary', type: 'submit' }, 'Імпортувати'));

    async function submit(event) {
        event.preventDefault();
        report.replaceChildren();
        await withStatus(form, status, async () => {
            const result = await api('POST', '/quizzes/import/google-forms-api', {
                formUrl: new FormData(form).get('formUrl'),
            });
            report.replaceChildren(importReport(result));
            form.reset();
        });
    }

    mount(page,
        h('a', { class: 'back', href: '#/quizzes' }, '← Мої квізи'),
        h('h1', null, 'Імпорт з Google Forms'),
        form,
        report);
}

function importReport(result) {
    return h('section', { class: 'card report' },
        notice('success', `Квіз «${result.quiz.title}» створено як чернетку. Імпортовано запитань: ${result.importedCount}.`),
        result.skipped.length > 0 && h('div', null,
            h('h3', null, `Пропущено: ${result.skipped.length}`),
            h('table', { class: 'table' },
                h('thead', null, h('tr', null, h('th', null, '№'), h('th', null, 'Запитання'), h('th', null, 'Причина'))),
                h('tbody', null, result.skipped.map(item =>
                    h('tr', null, h('td', null, item.position), h('td', null, item.title || '—'), h('td', null, item.reason)))))),
        h('div', { class: 'actions' },
            h('a', { class: 'button primary', href: `#/quizzes/${result.quiz.id}` }, 'Переглянути квіз')));
}
