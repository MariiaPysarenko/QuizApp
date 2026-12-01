/**
 * Сторінки студента: доступні квізи, проходження з таймером, результат із розбором,
 * робота над помилками та історія спроб.
 * Правильні відповіді приходять із сервера лише в результаті — після надсилання.
 */
import { api, ApiError } from './api.js';
import { formatDateTime, formatNumber, h, mount, notice } from './dom.js';
import { firstName, plural, quizMeta, SCORING_MODE } from './labels.js';

export const studentPages = {
    home: '/home',
    nav: [['Головна', '/home'], ['Квізи', '/quizzes'], ['Робота над помилками', '/practice'], ['Історія', '/history']],
    routes: {
        '/home': homePage,
        '/quizzes': quizListPage,
        '/quizzes/:id': quizPage,
        '/practice': practicePage,
        '/history': historyPage,
    },
};

const ATTEMPT_STATUS = { IN_PROGRESS: 'Не завершено', COMPLETED: 'Завершено', EXPIRED: 'Час вичерпано' };

/** Головна студента: що робити далі — помилки, нові квізи, останні результати. */
async function homePage(page, params, ctx) {
    const [quizzes, attempts, practice] = await Promise.all([
        api('GET', '/quizzes'), api('GET', '/me/attempts'), api('GET', '/me/practice')]);
    const completed = attempts
        .filter(attempt => attempt.type === 'QUIZ' && attempt.status === 'COMPLETED')
        .sort((a, b) => Date.parse(b.completedAt) - Date.parse(a.completedAt));
    const doneQuizIds = new Set(completed.map(attempt => attempt.quizId));
    const newQuizzes = quizzes.filter(quiz => !doneQuizIds.has(quiz.id));
    const mistakes = practice.questions.length;
    const average = completed.length === 0 ? null
        : completed.reduce((sum, attempt) => sum + attempt.percent, 0) / completed.length;

    mount(page,
        h('section', { class: 'welcome' },
            h('h1', null, `Привіт, ${firstName(ctx.user.email)}! 👋`),
            h('p', { class: 'lead' }, mistakes > 0
                ? `${plural(mistakes, 'помилка чекає', 'помилки чекають', 'помилок чекають')} на виправлення — кілька хвилин, і їх стане менше.`
                : newQuizzes.length > 0
                    ? 'Є нові квізи — саме час перевірити себе.'
                    : 'Усе пройдено й виправлено. Так тримати!')),
        h('div', { class: 'stats' },
            homeStat('Пройдено квізів', String(doneQuizIds.size)),
            homeStat('Середній результат', average === null ? '—' : `${formatNumber(Math.round(average))}%`),
            homeStat('Помилок до виправлення', String(mistakes), mistakes > 0 ? 'stat-warn' : 'stat-good')),
        mistakes > 0 && h('section', { class: 'card callout' },
            h('div', null,
                h('h2', null, 'Робота над помилками'),
                h('p', { class: 'muted' }, 'Запитання, на які ти востаннє відповів неправильно. Правильна відповідь прибирає їх зі списку.')),
            h('a', { class: 'button good big', href: '#/practice' }, 'Виправити помилки')),
        h('div', { class: 'page-head section-head' },
            h('h2', null, 'Нові квізи'),
            h('a', { href: '#/quizzes' }, 'Усі квізи →')),
        newQuizzes.length === 0
            ? h('div', { class: 'empty' }, h('p', null, 'Нових квізів немає — ти пройшов усе, що опубліковано.'))
            : h('div', { class: 'grid' }, newQuizzes.slice(0, 3).map(quiz =>
                h('article', { class: 'card quiz-card' },
                    h('h2', null, quiz.title),
                    h('p', { class: 'meta' }, quizMeta(quiz)),
                    h('div', { class: 'actions' },
                        h('a', { class: 'button primary', href: `#/quizzes/${quiz.id}` }, 'Пройти'))))),
        completed.length > 0 && h('div', { class: 'page-head section-head' },
            h('h2', null, 'Останні результати'),
            h('a', { href: '#/history' }, 'Уся історія →')),
        completed.length > 0 && h('ul', { class: 'recent' }, completed.slice(0, 3).map(attempt =>
            h('li', { class: 'card recent-item' },
                h('span', { class: 'recent-title' }, attempt.title ?? 'Квіз видалено'),
                h('span', { class: 'meta' }, formatDateTime(attempt.completedAt)),
                h('span', { class: `score-pill ${attempt.percent >= 80 ? 'good' : attempt.percent < 50 ? 'bad' : ''}` },
                    `${formatNumber(attempt.percent)}%`)))));
}

function homeStat(label, value, extraClass) {
    return h('div', { class: `card stat ${extraClass ?? ''}` },
        h('span', { class: 'stat-label' }, label),
        h('span', { class: 'stat-value' }, value));
}

async function quizListPage(page) {
    const quizzes = await api('GET', '/quizzes');
    mount(page,
        h('h1', null, 'Доступні квізи'),
        quizzes.length === 0
            ? h('div', { class: 'empty' }, h('p', null, 'Поки що немає опублікованих квізів.'))
            : h('div', { class: 'grid' }, quizzes.map(quiz =>
                h('article', { class: 'card quiz-card' },
                    h('h2', null, quiz.title),
                    quiz.description && h('p', { class: 'muted clamp' }, quiz.description),
                    h('p', { class: 'meta' }, quizMeta(quiz)),
                    h('div', { class: 'actions' },
                        h('a', { class: 'button primary', href: `#/quizzes/${quiz.id}` }, 'Пройти'))))));
}

/** Опис квізу → кнопка «Почати» → запитання з таймером → результат. Усе на одній сторінці. */
async function quizPage(page, { id }, ctx) {
    const quiz = await api('GET', `/quizzes/${id}`);
    const status = h('div');
    const startButton = h('button', { class: 'primary', type: 'button', onclick: start }, 'Почати спробу');

    mount(page,
        h('a', { class: 'back', href: '#/quizzes' }, '← Квізи'),
        h('section', { class: 'card intro' },
            h('h1', null, quiz.title),
            quiz.description && h('p', { class: 'lead' }, quiz.description),
            h('ul', { class: 'facts' },
                h('li', null, plural(quiz.questions.length, 'запитання', 'запитання', 'запитань')),
                h('li', null, quiz.timeLimitSeconds
                    ? `Час: ${Math.round(quiz.timeLimitSeconds / 60)} хв — після завершення відповіді надішлються автоматично`
                    : 'Без обмеження часу'),
                h('li', null, `Оцінювання ${SCORING_MODE[quiz.scoringMode]}`
                    + (quiz.scoringMode === 'PENALTY' ? ': неправильна відповідь знімає чверть балів запитання, пропуск — 0' : ''))),
            status,
            h('div', { class: 'actions' }, startButton)));

    async function start() {
        startButton.disabled = true;
        try {
            const attempt = await api('POST', `/quizzes/${id}/attempts`);
            runAttempt(page, attempt, ctx);
        } catch (error) {
            startButton.disabled = false;
            status.replaceChildren(notice('error', error.message));
        }
    }
}

function runAttempt(page, attempt, ctx) {
    const { quiz } = attempt;
    const questions = questionForm(quiz.questions);
    const status = h('div');
    const timer = h('div', { class: 'timer', 'aria-live': 'polite' });
    const submitButton = h('button', { class: 'primary', type: 'button', onclick: () => submit(false) }, 'Надіслати відповіді');
    let finished = false;

    const progress = h('div', { class: 'progress', role: 'progressbar', 'aria-label': 'Відповіді' },
        h('span', { class: 'progress-fill' }));
    const updateProgress = () => {
        const answered = questions.answers().filter(answer => answer.optionId !== null).length;
        progress.firstChild.style.width = `${(answered / quiz.questions.length) * 100}%`;
        progress.setAttribute('aria-valuenow', String(answered));
    };
    questions.element.addEventListener('change', updateProgress);

    mount(page,
        h('div', { class: 'attempt-bar' },
            h('h1', null, quiz.title),
            attempt.deadline && timer),
        progress,
        questions.element,
        status,
        h('div', { class: 'actions sticky-actions' }, submitButton));

    if (attempt.deadline) {
        // Різниця між годинниками сервера й браузера, щоб таймер не брехав.
        const clockOffset = Date.parse(attempt.startedAt) - Date.now();
        const deadline = Date.parse(attempt.deadline);
        const tick = () => {
            const left = Math.max(0, deadline - (Date.now() + clockOffset));
            const seconds = Math.ceil(left / 1000);
            timer.textContent = `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`;
            timer.classList.toggle('timer-low', seconds <= 60);
            if (left === 0) {
                clearInterval(interval);
                submit(true);
            }
        };
        const interval = setInterval(tick, 250);
        tick();
        ctx.onLeave(() => clearInterval(interval));
    }

    async function submit(timeIsUp) {
        if (finished) {
            return;
        }
        const answers = questions.answers();
        const unanswered = answers.filter(answer => answer.optionId === null).length;
        if (!timeIsUp && unanswered > 0
            && !confirm(`Без відповіді: ${plural(unanswered, 'запитання', 'запитання', 'запитань')}. Надіслати все одно?`)) {
            return;
        }
        finished = true;
        submitButton.disabled = true;
        try {
            const result = await api('POST', `/attempts/${attempt.attemptId}/submit`, { answers });
            showResult(page, quiz.title, result, quiz.questions, [
                h('a', { class: 'button', href: '#/quizzes' }, 'До квізів'),
                h('a', { class: 'button primary', href: '#/practice' }, 'Робота над помилками'),
            ]);
        } catch (error) {
            if (error instanceof ApiError && error.status === 409) {
                mount(page, notice('error', error.message),
                    h('p', null, 'Спробу збережено зі статусом «Час вичерпано». Її видно в історії.'),
                    h('a', { class: 'button', href: '#/history' }, 'Історія спроб'));
                return;
            }
            finished = false;
            submitButton.disabled = false;
            status.replaceChildren(notice('error', error.message));
        }
    }
}

async function practicePage(page) {
    const { questions } = await api('GET', '/me/practice');
    if (questions.length === 0) {
        mount(page,
            h('h1', null, 'Робота над помилками'),
            h('div', { class: 'empty' },
                h('p', null, 'Помилок немає.'),
                h('p', null, 'Тут з\'являться запитання, на які ви відповіли неправильно або пропустили в завершених квізах.')));
        return;
    }

    const form = questionForm(questions);
    const status = h('div');
    const submitButton = h('button', { class: 'primary', type: 'button', onclick: submit }, 'Перевірити');
    mount(page,
        h('h1', null, 'Робота над помилками'),
        h('p', { class: 'lead' }, 'Запитання, на які ви востаннє відповіли неправильно або пропустили. ' +
            'Правильна відповідь прибирає запитання з цього списку.'),
        form.element,
        status,
        h('div', { class: 'actions sticky-actions' }, submitButton));

    async function submit() {
        const answers = form.answers().filter(answer => answer.optionId !== null);
        if (answers.length === 0) {
            status.replaceChildren(notice('error', 'Оберіть відповідь хоча б на одне запитання.'));
            return;
        }
        submitButton.disabled = true;
        try {
            const result = await api('POST', '/me/practice/submit', { answers });
            showResult(page, 'Робота над помилками', result, questions, [
                h('a', { class: 'button primary', href: '#/practice', onclick: reloadPractice }, 'Ще раз'),
            ]);
        } catch (error) {
            submitButton.disabled = false;
            status.replaceChildren(notice('error', error.message));
        }
    }

    function reloadPractice(event) {
        // Посилання веде на ту саму адресу, тому hashchange не спрацює — перемальовуємо самі.
        event.preventDefault();
        practicePage(page).catch(error => mount(page, notice('error', error.message)));
    }
}

async function historyPage(page) {
    const attempts = await api('GET', '/me/attempts');
    attempts.sort((a, b) => Date.parse(b.startedAt) - Date.parse(a.startedAt));
    mount(page,
        h('h1', null, 'Історія спроб'),
        attempts.length === 0
            ? h('div', { class: 'empty' }, h('p', null, 'Ви ще не проходили жодного квізу.'))
            : h('div', { class: 'table-wrap' }, h('table', { class: 'table' },
                h('thead', null, h('tr', null,
                    h('th', null, 'Квіз'), h('th', null, 'Дата'), h('th', null, 'Статус'),
                    h('th', { class: 'num' }, 'Бали'), h('th', { class: 'num' }, 'Результат'))),
                h('tbody', null, attempts.map(attempt => h('tr', null,
                    h('td', null, attempt.title ?? 'Квіз видалено',
                        attempt.type === 'PRACTICE' && h('span', { class: 'badge' }, 'практика')),
                    h('td', { class: 'nowrap' }, formatDateTime(attempt.completedAt ?? attempt.startedAt)),
                    h('td', null, ATTEMPT_STATUS[attempt.status] ?? attempt.status),
                    h('td', { class: 'num' }, attempt.status === 'COMPLETED'
                        ? `${formatNumber(attempt.score)} / ${formatNumber(attempt.maxScore)}` : '—'),
                    h('td', { class: 'num' }, attempt.status === 'COMPLETED'
                        ? percentBar(attempt.percent) : '—')))))));
}

/* ---------- Спільні частини ---------- */

/** Запитання з варіантами-радіокнопками; answers() повертає [{questionId, optionId|null}]. */
function questionForm(questions) {
    const element = h('ol', { class: 'questions' }, questions.map((question, index) =>
        h('li', { class: 'card question' },
            h('fieldset', null,
                h('legend', { class: 'question-head' },
                    h('span', { class: 'question-number' }, `${index + 1}.`),
                    h('span', { class: 'question-text' }, question.text),
                    h('span', { class: 'points' }, `${formatNumber(question.points)} б.`)),
                h('div', { class: 'options' }, question.options.map(option =>
                    h('label', { class: 'option' },
                        h('input', { type: 'radio', name: `q-${question.id}`, value: String(option.id) }),
                        h('span', null, option.text))))))));

    return {
        element,
        answers: () => questions.map(question => {
            const checked = element.querySelector(`input[name="q-${question.id}"]:checked`);
            return { questionId: question.id, optionId: checked ? Number(checked.value) : null };
        }),
    };
}

/** Підсумок і розбір кожного запитання: що обрано, що правильно, пояснення. */
function showResult(page, title, result, questions, actions) {
    const optionText = new Map(questions.flatMap(question => question.options.map(option => [option.id, option.text])));
    const correctCount = result.questions.filter(question => question.correct).length;

    const summary = h('section', { class: 'card result-summary' },
        h('p', { class: 'eyebrow' }, title),
        resultRing(result.percent),
        h('h2', { class: 'result-title' }, verdict(result.percent)),
        h('p', { class: 'meta' }, `${formatNumber(result.score)} з ${formatNumber(result.maxScore)} балів · `
            + `правильно ${correctCount} з ${result.questions.length}`),
        h('div', { class: 'actions' }, actions));
    if (result.percent >= 80) {
        summary.append(confetti());
    }

    mount(page,
        summary,
        h('h2', null, 'Розбір відповідей'),
        h('ol', { class: 'questions' }, result.questions.map(question =>
            h('li', { class: `card question ${question.correct ? 'is-correct' : 'is-wrong'}` },
                h('div', { class: 'question-head' },
                    h('h3', null, question.text),
                    h('span', { class: 'points' }, `${formatNumber(question.points)} б.`)),
                h('p', null, h('span', { class: 'label' }, 'Ваша відповідь: '),
                    question.selectedOptionId == null
                        ? h('em', null, 'без відповіді')
                        : optionText.get(question.selectedOptionId),
                    ' ', question.correct ? '✓' : '✗'),
                !question.correct && h('p', null, h('span', { class: 'label' }, 'Правильна відповідь: '),
                    optionText.get(question.correctOptionId)),
                question.explanation && h('p', { class: 'explanation' }, question.explanation)))));
    page.scrollIntoView({ behavior: 'smooth', block: 'start' });
}

/** Кільце з відсотком: колір і заповнення задаються змінною --p через CSSOM (дозволено CSP). */
export function resultRing(percent) {
    const ring = h('div', { class: `result-ring ${percent >= 80 ? 'good' : percent < 50 ? 'bad' : ''}` },
        h('span', null, `${formatNumber(percent)}%`));
    ring.style.setProperty('--p', String(Math.max(0, Math.min(100, percent))));
    return ring;
}

export function verdict(percent) {
    if (percent === 100) {
        return 'Ідеально! 🎉';
    }
    if (percent >= 80) {
        return 'Чудовий результат!';
    }
    if (percent >= 50) {
        return 'Непогано — є що підтягнути';
    }
    return 'Помилився? Розберемось.';
}

/** Кілька десятків кольорових смужок, що падають згори. */
export function confetti() {
    const colors = ['#5b3df5', '#58cc02', '#ffc800', '#ff4b4b', '#1cb0f6'];
    const layer = h('div', { class: 'confetti', 'aria-hidden': 'true' });
    for (let i = 0; i < 40; i++) {
        const piece = h('i');
        piece.style.left = `${Math.random() * 100}%`;
        piece.style.background = colors[i % colors.length];
        piece.style.animationDelay = `${Math.random() * 0.5}s`;
        piece.style.animationDuration = `${1.2 + Math.random() * 0.9}s`;
        layer.append(piece);
    }
    return layer;
}

function percentBar(percent, withLabel = true) {
    const bar = h('span', { class: 'bar' }, h('span', { class: 'bar-fill' }));
    // Ширина задається через CSSOM, а не атрибут style: так дозволяє Content-Security-Policy.
    bar.firstChild.style.width = `${Math.min(100, Math.max(0, percent))}%`;
    return h('span', { class: 'percent' }, bar, withLabel && `${formatNumber(percent)}%`);
}
