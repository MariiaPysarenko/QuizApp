/**
 * Українські підписи для значень з API.
 */
import { h } from './dom.js';

export const QUIZ_STATUS = { DRAFT: 'Чернетка', PUBLISHED: 'Опубліковано', ARCHIVED: 'В архіві' };
export const SCORING_MODE = { WEIGHTED: 'за балами', PENALTY: 'зі штрафом за помилку' };

export function statusBadge(status) {
    return h('span', { class: `badge badge-${status.toLowerCase()}` }, QUIZ_STATUS[status] ?? status);
}

/** «5 запитань · за балами · 10 хв». */
export function quizMeta(quiz) {
    const parts = [plural(quiz.questionCount, 'запитання', 'запитання', 'запитань'), SCORING_MODE[quiz.scoringMode]];
    parts.push(quiz.timeLimitSeconds ? `${Math.round(quiz.timeLimitSeconds / 60)} хв` : 'без обмеження часу');
    return parts.join(' · ');
}

/** Відмінювання за числом: plural(5, 'запитання', 'запитання', 'запитань') → «5 запитань». */
export function plural(count, one, few, many) {
    const mod10 = count % 10;
    const mod100 = count % 100;
    const word = mod10 === 1 && mod100 !== 11 ? one
        : mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14) ? few
            : many;
    return `${count} ${word}`;
}

/** Частина email до @ з великої літери: maria.k@uni.ua → Maria.k */
export function firstName(email) {
    const name = email.split('@')[0];
    return name.charAt(0).toUpperCase() + name.slice(1);
}
