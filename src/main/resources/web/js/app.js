/**
 * Точка входу вебінтерфейсу: поточний користувач, шапка й маршрутизація за хешем (#/quizzes).
 * Кожна сторінка — функція view(page, params, ctx), яка заповнює елемент <main>.
 */
import { api, ApiError } from './api.js';
import { h, mount, notice } from './dom.js';
import { authRoutes } from './auth.js';
import { landingPage } from './landing.js';
import { teacherPages } from './teacher.js';
import { studentPages } from './student.js';

const PAGES_BY_ROLE = { TEACHER: teacherPages, STUDENT: studentPages };
const ROLE_LABELS = { TEACHER: 'Викладач', STUDENT: 'Студент' };

/** Сторінки для гостя: головна з демо, вхід і реєстрація. */
const guestPages = {
    home: '/',
    routes: {
        '/': landingPage,
        ...authRoutes,
    },
};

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
        ctx.navigate(PAGES_BY_ROLE[user.role].home);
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

    const pages = currentUser ? PAGES_BY_ROLE[currentUser.role] : guestPages;
    const path = location.hash.slice(1) || pages.home;
    const match = findPage(pages.routes, path);
    if (!match) {
        location.replace('#' + pages.home);
        return;
    }

    const page = h('main', { class: 'page' });
    mount(root, currentUser ? header(pages.nav, path) : guestHeader(), page);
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
        h('a', { class: 'brand', href: '#/' }, h('img', { class: 'brand-logo', src: 'img/logo.svg', alt: 'Quiz App' })),
        currentUser && h('nav', { class: 'nav' },
            nav.map(([label, href]) => h('a', {
                href: '#' + href,
                class: path === href ? 'active' : null,
            }, label))),
        currentUser && h('div', { class: 'account' },
            h('span', { class: 'account-email', title: currentUser.email }, currentUser.name),
            h('span', { class: 'badge' }, ROLE_LABELS[currentUser.role]),
            h('button', { class: 'link', type: 'button', onclick: logout }, 'Вийти')));
}

function guestHeader() {
    return h('header', { class: 'topbar' },
        h('a', { class: 'brand', href: '#/' }, h('img', { class: 'brand-logo', src: 'img/logo.svg', alt: 'Quiz App' })),
        h('nav', { class: 'nav' },
            h('button', { type: 'button', onclick: () => showSection('how') }, 'Як це працює'),
            h('button', { type: 'button', onclick: () => showSection('teachers') }, 'Викладачам'),
            h('button', { type: 'button', onclick: () => showSection('students') }, 'Студентам')),
        h('div', { class: 'account' },
            h('a', { class: 'button', href: '#/login' }, 'Увійти'),
            h('a', { class: 'button primary', href: '#/register' }, 'Реєстрація')));
}

/** Прокручує головну до розділу; з інших сторінок спершу повертає на головну. */
function showSection(id) {
    const scroll = () => document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    if (location.hash.length > 2) {
        ctx.navigate('/');
        setTimeout(scroll, 60);
    } else {
        scroll();
    }
}

async function logout() {
    try {
        await api('POST', '/auth/logout');
    } finally {
        currentUser = null;
        history.replaceState(null, '', location.pathname + '#/');
        render();
    }
}

start();
