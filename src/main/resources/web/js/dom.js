/**
 * Невеликі помічники для побудови DOM.
 * Текст завжди додається як текстовий вузол, а не як HTML, тож дані з сервера
 * (назви квізів, тексти запитань) не можуть виконати скрипт — захист від XSS.
 */

/**
 * Створює елемент: h('button', { class: 'primary', onclick: fn }, 'Текст').
 * Атрибути on* стають обробниками подій; value, checked, disabled — властивостями.
 */
export function h(tag, props, ...children) {
    const element = document.createElement(tag);
    for (const [key, value] of Object.entries(props ?? {})) {
        if (value === null || value === undefined || value === false) {
            continue;
        }
        if (key.startsWith('on')) {
            element.addEventListener(key.slice(2), value);
        } else if (key === 'class') {
            element.className = value;
        } else if (key === 'value' || key === 'checked' || key === 'disabled') {
            element[key] = value;
        } else {
            element.setAttribute(key, value === true ? '' : value);
        }
    }
    append(element, children);
    return element;
}

/** Додає дітей; null, undefined і false пропускаються, масиви розгортаються. */
export function append(element, children) {
    for (const child of children.flat(Infinity)) {
        if (child === null || child === undefined || child === false) {
            continue;
        }
        element.append(child instanceof Node ? child : String(child));
    }
    return element;
}

/** Замінює весь вміст елемента. */
export function mount(element, ...children) {
    element.replaceChildren();
    return append(element, children);
}

/** Блок із повідомленням про помилку або успіх. */
export function notice(kind, text) {
    return h('div', { class: `notice notice-${kind}`, role: kind === 'error' ? 'alert' : 'status' }, text);
}

/** Дата й час у місцевому форматі. */
export function formatDateTime(iso) {
    return iso ? new Date(iso).toLocaleString('uk-UA', { dateStyle: 'medium', timeStyle: 'short' }) : '—';
}

/** Число без зайвих нулів: 2, 1.5, 0.75. */
export function formatNumber(value) {
    return Number.isInteger(value) ? String(value) : String(Math.round(value * 100) / 100);
}

/** Поле форми з підписом. */
export function field(label, input, hint) {
    return h('label', { class: 'field' },
        h('span', { class: 'field-label' }, label),
        input,
        hint && h('span', { class: 'field-hint' }, hint));
}

/**
 * Виконує дію форми: блокує кнопку, а помилку API показує під полями.
 */
export async function withStatus(form, status, action) {
    const button = form.querySelector('button[type="submit"]');
    button.disabled = true;
    status.replaceChildren();
    try {
        await action();
    } catch (error) {
        status.replaceChildren(notice('error', error.message));
    } finally {
        button.disabled = false;
    }
}
