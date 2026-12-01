/**
 * Головна сторінка для гостя: що це за застосунок, демо-квіз без реєстрації і два блоки —
 * для викладачів і для студентів. Демо працює лише в браузері: на сервер нічого не надсилається.
 */
import { h, mount } from './dom.js';
import { confetti, resultRing, verdict } from './student.js';

const DEMO = [
    {
        text: 'Що виконує байт-код Java?',
        options: ['javac', 'JVM', 'JDK'],
        correct: 1,
        explanation: 'javac лише компілює код у байт-код, а виконує його віртуальна машина — JVM.',
    },
    {
        text: 'Скільки байтів займає int у Java?',
        options: ['2', '4', '8'],
        correct: 1,
        explanation: 'int — це завжди 32 біти, тобто 4 байти, на будь-якій платформі.',
    },
    {
        text: 'Що виведе System.out.println(1 + 2 + "3")?',
        options: ['123', '33', '6'],
        correct: 1,
        explanation: 'Спочатку 1 + 2 = 3 як числа, потім 3 + "3" — склеювання рядків. Виходить «33».',
    },
];

export function landingPage(page) {
    page.classList.add('landing');
    const demo = demoCard();
    mount(page,
        h('section', { class: 'hero' },
            h('div', { class: 'hero-text' },
                h('h1', null, 'Помилився?', h('br'), h('span', { class: 'accent' }, 'Розберемось.')),
                h('p', { class: 'hero-lead' },
                    'Проходь квізи, дивись розбір кожної відповіді й закривай помилки, поки вони не стануть знаннями. ' +
                    'Викладач бачить прогрес усієї групи.'),
                h('div', { class: 'actions' },
                    h('button', { class: 'primary big', type: 'button', onclick: () => demo.start() }, 'Пройти демо'),
                    h('a', { class: 'button big', href: '#/register/teacher' }, 'Я викладач'))),
            demo.element),

        h('section', { class: 'steps', id: 'how' },
            h('h2', { class: 'section-title' }, 'Як це працює'),
            h('div', { class: 'steps-grid' },
                step('1', 'Викладач створює квіз',
                    'Вручну або імпортом із Google Forms за посиланням — без перенабору запитань.'),
                step('2', 'Студент проходить і бачить розбір',
                    'Результат одразу після здачі: що правильно, що ні і чому.'),
                step('3', 'Помилки повертаються',
                    'Неправильні відповіді потрапляють у «Роботу над помилками», доки не виправиш.'))),

        h('section', { class: 'audiences' },
            audience('teachers', '🧑‍🏫', 'Викладачам', [
                'Імпорт квізу з Google Forms за одним посиланням',
                'Рейтинг групи й зона ризику з поясненням причин',
                'Оцінювання за балами або зі штрафом, обмеження часу',
            ], h('a', { class: 'button primary', href: '#/register/teacher' }, 'Створити акаунт викладача')),
            audience('students', '🎓', 'Студентам', [
                'Результат і розбір кожної відповіді одразу після здачі',
                'Робота над помилками: запитання повертаються, доки не виправиш',
                'Історія спроб і динаміка результатів',
            ], h('a', { class: 'button good', href: '#/register/student' }, 'Почати навчання'))),

        h('footer', { class: 'footer' }, 'Quiz App · навчальний проєкт · 2026'));
}

function step(number, title, text) {
    return h('div', { class: 'card step' },
        h('span', { class: 'step-number' }, number),
        h('h3', null, title),
        h('p', { class: 'muted' }, text));
}

function audience(id, icon, title, points, action) {
    return h('div', { class: 'card audience', id },
        h('span', { class: 'audience-icon', 'aria-hidden': 'true' }, icon),
        h('h2', null, title),
        h('ul', { class: 'checks' }, points.map(point => h('li', null, point))),
        action);
}

/** Демо з миттєвою перевіркою кожної відповіді, як у мовних застосунках. */
function demoCard() {
    const element = h('div', { class: 'card demo', id: 'demo' });
    let index = 0;
    let correctCount = 0;

    function showQuestion() {
        const question = DEMO[index];
        const progress = h('div', { class: 'progress' }, h('span', { class: 'progress-fill' }));
        progress.firstChild.style.width = `${(index / DEMO.length) * 100}%`;
        const feedback = h('div', { class: 'demo-feedback' });
        const buttons = question.options.map((text, i) =>
            h('button', { class: 'demo-option', type: 'button', onclick: () => answer(i) }, text));

        function answer(chosen) {
            const right = chosen === question.correct;
            if (right) {
                correctCount += 1;
            }
            buttons.forEach((button, i) => {
                button.disabled = true;
                button.classList.toggle('is-correct', i === question.correct);
                button.classList.toggle('is-wrong', i === chosen && !right);
            });
            progress.firstChild.style.width = `${((index + 1) / DEMO.length) * 100}%`;
            const next = h('button', { class: right ? 'good' : 'primary', type: 'button', onclick: nextStep },
                index + 1 < DEMO.length ? 'Далі' : 'Результат');
            feedback.className = `demo-feedback ${right ? 'right' : 'wrong'}`;
            mount(feedback,
                h('p', { class: 'demo-verdict' }, right ? 'Правильно! 🎉' : 'Не зовсім.'),
                h('p', null, question.explanation),
                next);
            next.focus();
        }

        mount(element,
            h('p', { class: 'eyebrow' }, `Демо · питання ${index + 1} з ${DEMO.length}`),
            progress,
            h('h3', { class: 'demo-question' }, question.text),
            h('div', { class: 'demo-options' }, buttons),
            feedback);
    }

    function nextStep() {
        index += 1;
        if (index < DEMO.length) {
            showQuestion();
        } else {
            showResult();
        }
    }

    function showResult() {
        const percent = Math.round((correctCount / DEMO.length) * 100);
        mount(element,
            h('p', { class: 'eyebrow' }, 'Демо завершено'),
            resultRing(percent),
            h('h3', { class: 'center' }, verdict(percent)),
            h('p', { class: 'muted center' }, correctCount === DEMO.length
                ? 'У справжньому квізі такий результат потрапить в історію, а викладач побачить твій прогрес.'
                : 'У Quiz App ці помилки потрапили б у «Роботу над помилками» і поверталися б, доки не виправиш.'),
            h('div', { class: 'actions center' },
                h('a', { class: 'button primary', href: '#/register/student' }, 'Створити акаунт'),
                h('button', { type: 'button', onclick: restart }, 'Ще раз')));
        if (percent >= 80) {
            element.append(confetti());
        }
    }

    function restart() {
        index = 0;
        correctCount = 0;
        showQuestion();
    }

    showQuestion();
    return {
        element,
        start() {
            element.scrollIntoView({ behavior: 'smooth', block: 'center' });
            element.querySelector('button')?.focus({ preventScroll: true });
        },
    };
}
