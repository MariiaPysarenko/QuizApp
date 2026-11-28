/**
 * Точка входу вебінтерфейсу: поточний користувач, шапка й маршрутизація за хешем (#/quizzes).
 * Кожна сторінка — функція view(page, params, ctx), яка заповнює елемент <main>.
 */
import { api, ApiError } from './api.js';
import { h, mount, notice } from './dom.js';
import { authView } from './auth.js';
import { teacherPages } from './teacher.js';

const ROLE_LABELS = { TEACHER: 'Викладач', STUDENT: 'Студент' };

/** Сторінки ролей з'являться в наступних комітах; поки після входу — привітання. */
const welcomePages = {
    home: '/',
    nav: [],
    routes: {
        '/': (page, params, ctx) => mount(page,
            h('h1', null, 'Вітаємо в Quiz App'),
            h('p', { class: 'lead' }, `Ви увійшли як ${ctx.user.email} (${ROLE_LABELS[ctx.user.role]}).`)),
    },
};
const PAGES_BY_ROLE = { TEACHER: teacherPages, STUDENT: welcomePages };

const root = document.getElementById('app');
let currentUser = null;
let cleanups = [];

/** Те, що отримує кожна сторінка: користувач і способи керувати застосунком. */
const ctx = {
    get user() {
        return currentUser;
    },
    navigate(path) {
        if (location.hash === '#' + path) {
            render();
        } else {
            location.hash = path;
        }
    },
    /** Функція, яка виконається, коли користувач піде зі сторінки (напр. зупинити таймер). */
    onLeave(cleanup) {
        cleanups.push(cleanup);
    },
    onLogin(user) {
        currentUser = user;
        location.hash = PAGES_BY_ROLE[user.role].home;
        render();
    },
};

async function start() {
    try {
        currentUser = await api('GET', '/me');
    } catch (error) {
        if (!(error instanceof ApiError && error.status === 401)) {
            mount(root, h('main', { class: 'page' }, notice('error', error.message)));
            return;
        }
    }
    window.addEventListener('hashchange', render);
    render();
}

function render() {
    cleanups.forEach(cleanup => cleanup());
    cleanups = [];

    if (!currentUser) {
        mount(root, header(), h('main', { class: 'page' }, authView(ctx)));
        return;
    }
    const pages = PAGES_BY_ROLE[currentUser.role];
    const path = location.hash.slice(1) || pages.home;
    const match = findPage(pages.routes, path);
    if (!match) {
        location.replace('#' + pages.home);
        return;
    }

    const page = h('main', { class: 'page' });
    mount(root, header(pages.nav, path), page);
    Promise.resolve()
        .then(() => match.view(page, match.params, ctx))
        .catch(error => showError(page, error));
}

/** Шукає сторінку за шаблоном шляху, напр. "/quizzes/:id" → { id: "7" }. */
function findPage(routes, path) {
    const segments = path.split('/').filter(Boolean);
    for (const [pattern, view] of Object.entries(routes)) {
        const parts = pattern.split('/').filter(Boolean);
        if (parts.length !== segments.length) {
            continue;
        }
        const params = {};
        const matches = parts.every((part, i) => {
            if (part.startsWith(':')) {
                params[part.slice(1)] = decodeURIComponent(segments[i]);
                return true;
            }
            return part === segments[i];
        });
        if (matches) {
            return { view, params };
        }
    }
    return null;
}

function showError(page, error) {
    if (error instanceof ApiError && error.status === 401) {
        currentUser = null;
        render();
        return;
    }
    console.error(error);
    mount(page, notice('error', error instanceof ApiError ? error.message : 'Щось пішло не так. Оновіть сторінку.'));
}

function header(nav = [], path = '') {
    return h('header', { class: 'topbar' },
        h('a', { class: 'brand', href: '#/' }, h('span', { class: 'brand-mark' }, '✓'), 'Quiz App'),
        currentUser && h('nav', { class: 'nav' },
            nav.map(([label, href]) => h('a', {
                href: '#' + href,
                class: path === href ? 'active' : null,
            }, label))),
        currentUser && h('div', { class: 'account' },
            h('span', { class: 'account-email' }, currentUser.email),
            h('span', { class: 'badge' }, ROLE_LABELS[currentUser.role]),
            h('button', { class: 'link', type: 'button', onclick: logout }, 'Вийти')));
}

async function logout() {
    try {
        await api('POST', '/auth/logout');
    } finally {
        currentUser = null;
        history.replaceState(null, '', location.pathname);
        render();
    }
}

start();
