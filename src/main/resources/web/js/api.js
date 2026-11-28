/**
 * Звернення до REST API застосунку.
 * Сесія тримається в cookie JSESSIONID, яку браузер надсилає сам (той самий сервер).
 */

/** Помилка від API: HTTP-статус і повідомлення з поля "error". */
export class ApiError extends Error {
    constructor(status, message) {
        super(message);
        this.status = status;
    }
}

/**
 * @param {string} method HTTP-метод
 * @param {string} path шлях без префікса /api, напр. "/quizzes"
 * @param {object} [body] тіло запиту, надсилається як JSON
 * @returns {Promise<any>} розібраний JSON або null для 204
 */
export async function api(method, path, body) {
    const options = { method, headers: { Accept: 'application/json' } };
    if (body !== undefined) {
        options.headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(body);
    }

    let response;
    try {
        response = await fetch('/api' + path, options);
    } catch {
        throw new ApiError(0, 'Сервер недоступний. Перевірте, чи запущено застосунок.');
    }
    if (response.status === 204) {
        return null;
    }
    const data = await response.json().catch(() => null);
    if (!response.ok) {
        throw new ApiError(response.status, data?.error ?? `Помилка ${response.status}`);
    }
    return data;
}
