/**
 * Вхід і реєстрація для гостя. Реєстрація у два кроки: спершу роль, потім лише потрібні поля.
 * Викладач реєструється тільки з кодом запрошення.
 */
import { api } from './api.js';
import { field, h, mount, withStatus } from './dom.js';

const ROLES = {
    student: {
        value: 'STUDENT',
        icon: '🎓',
        title: 'Я студент',
        text: 'Проходжу квізи, дивлюся розбір і виправляю помилки.',
        formTitle: 'Реєстрація студента',
    },
    teacher: {
        value: 'TEACHER',
        icon: '🧑‍🏫',
        title: 'Я викладач',
        text: 'Створюю квізи, імпортую їх із Google Forms і стежу за прогресом групи.',
        formTitle: 'Реєстрація викладача',
    },
};

/** Маршрути для гостя: #/login, #/register, #/register/student, #/register/teacher. */
export const authRoutes = {
    '/login': loginPage,
    '/register': rolePage,
    '/register/:role': registerPage,
};

function loginPage(page, params, ctx) {
    const status = h('div');
    const form = h('form', { class: 'card auth-card', onsubmit: submit },
        h('h1', null, 'З поверненням!'),
        h('p', { class: 'muted' }, 'Увійди, щоб продовжити.'),
        field('Email', h('input', { name: 'email', type: 'email', required: true, autocomplete: 'username', autofocus: true })),
        field('Пароль', h('input', { name: 'password', type: 'password', required: true, autocomplete: 'current-password' })),
        status,
        h('button', { class: 'primary wide', type: 'submit' }, 'Увійти'),
        h('p', { class: 'auth-switch' }, 'Ще немає акаунта? ', h('a', { href: '#/register' }, 'Зареєструватися')));

    async function submit(event) {
        event.preventDefault();
        await withStatus(form, status, async () => {
            const data = new FormData(form);
            ctx.onLogin(await api('POST', '/auth/login', { email: data.get('email'), password: data.get('password') }));
        });
    }

    mount(page, h('div', { class: 'auth-page' }, form));
}

function rolePage(page) {
    mount(page, h('div', { class: 'auth-page wide' },
        h('h1', { class: 'center' }, 'Хто ти?'),
        h('p', { class: 'muted center' }, 'Обери роль — від неї залежить, що ти бачитимеш після входу.'),
        h('div', { class: 'role-grid' }, Object.entries(ROLES).map(([key, role]) =>
            h('a', { class: `card role-card role-${key}`, href: `#/register/${key}` },
                h('span', { class: 'role-icon', 'aria-hidden': 'true' }, role.icon),
                h('h2', null, role.title),
                h('p', { class: 'muted' }, role.text)))),
        h('p', { class: 'auth-switch' }, 'Вже є акаунт? ', h('a', { href: '#/login' }, 'Увійти'))));
}

function registerPage(page, { role: key }, ctx) {
    const role = ROLES[key];
    if (!role) {
        ctx.navigate('/register');
        return;
    }
    const status = h('div');
    const form = h('form', { class: 'card auth-card', onsubmit: submit },
        h('a', { class: 'back', href: '#/register' }, '← Змінити роль'),
        h('h1', null, role.icon, ' ', role.formTitle),
        field('Ім\'я', h('input', { name: 'name', type: 'text', required: true, minlength: 2, maxlength: 60, autocomplete: 'name', autofocus: true }),
            role.value === 'TEACHER' ? 'Так вас бачитимуть студенти.' : 'Так тебе бачитиме викладач у рейтингу.'),
        field('Email', h('input', { name: 'email', type: 'email', required: true, autocomplete: 'username' })),
        field('Пароль', h('input', { name: 'password', type: 'password', required: true, minlength: 8, autocomplete: 'new-password' }),
            'Щонайменше 8 символів.'),
        role.value === 'TEACHER' && field('Код запрошення',
            h('input', { name: 'inviteCode', type: 'text', required: true, autocomplete: 'off' }),
            'Код видає адміністратор застосунку — без нього викладацький акаунт не створити.'),
        status,
        h('button', { class: `${role.value === 'TEACHER' ? 'primary' : 'good'} wide`, type: 'submit' }, 'Створити акаунт'),
        h('p', { class: 'auth-switch' }, 'Вже є акаунт? ', h('a', { href: '#/login' }, 'Увійти')));

    async function submit(event) {
        event.preventDefault();
        await withStatus(form, status, async () => {
            const data = new FormData(form);
            const credentials = { email: data.get('email'), password: data.get('password') };
            await api('POST', '/auth/register', {
                ...credentials,
                name: data.get('name'),
                role: role.value,
                inviteCode: role.value === 'TEACHER' ? data.get('inviteCode') : null,
            });
            ctx.onLogin(await api('POST', '/auth/login', credentials));
        });
    }

    mount(page, h('div', { class: 'auth-page' }, form));
}
