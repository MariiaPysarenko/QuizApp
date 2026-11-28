/**
 * Вхід і реєстрація. Викладач реєструється лише з кодом запрошення.
 */
import { api } from './api.js';
import { field, h, withStatus } from './dom.js';

export function authView(ctx) {
    return h('div', { class: 'auth' },
        h('section', { class: 'auth-intro' },
            h('h1', null, 'Онлайн-тестування'),
            h('p', { class: 'lead' },
                'Викладач створює квізи вручну або імпортує їх із Google Forms. ' +
                'Студент проходить квізи, одразу бачить результат і працює над помилками.')),
        h('div', { class: 'auth-forms' }, loginForm(ctx), registerForm(ctx)));
}

function loginForm(ctx) {
    const status = h('div');
    const form = h('form', { class: 'card', onsubmit: submit },
        h('h2', null, 'Вхід'),
        field('Email', h('input', { name: 'email', type: 'email', required: true, autocomplete: 'username' })),
        field('Пароль', h('input', { name: 'password', type: 'password', required: true, autocomplete: 'current-password' })),
        status,
        h('button', { class: 'primary', type: 'submit' }, 'Увійти'));

    async function submit(event) {
        event.preventDefault();
        await withStatus(form, status, async () => {
            const data = new FormData(form);
            const user = await api('POST', '/auth/login', { email: data.get('email'), password: data.get('password') });
            ctx.onLogin(user);
        });
    }

    return form;
}

function registerForm(ctx) {
    const status = h('div');
    const inviteField = field('Код запрошення викладача',
        h('input', { name: 'inviteCode', type: 'text', autocomplete: 'off' }));
    inviteField.hidden = true;

    const form = h('form', { class: 'card', onsubmit: submit },
        h('h2', null, 'Реєстрація'),
        field('Email', h('input', { name: 'email', type: 'email', required: true, autocomplete: 'username' })),
        field('Пароль (щонайменше 8 символів)',
            h('input', { name: 'password', type: 'password', required: true, minlength: 8, autocomplete: 'new-password' })),
        h('fieldset', { class: 'choice' },
            h('legend', null, 'Роль'),
            roleOption('STUDENT', 'Студент', true),
            roleOption('TEACHER', 'Викладач', false)),
        inviteField,
        status,
        h('button', { class: 'primary', type: 'submit' }, 'Зареєструватися'));

    function roleOption(value, label, checked) {
        return h('label', { class: 'choice-option' },
            h('input', {
                type: 'radio', name: 'role', value, checked,
                onchange: () => { inviteField.hidden = value !== 'TEACHER'; },
            }),
            label);
    }

    async function submit(event) {
        event.preventDefault();
        await withStatus(form, status, async () => {
            const data = new FormData(form);
            const role = data.get('role');
            const credentials = { email: data.get('email'), password: data.get('password') };
            await api('POST', '/auth/register', {
                ...credentials,
                role,
                inviteCode: role === 'TEACHER' ? data.get('inviteCode') : null,
            });
            ctx.onLogin(await api('POST', '/auth/login', credentials));
        });
    }

    return form;
}
