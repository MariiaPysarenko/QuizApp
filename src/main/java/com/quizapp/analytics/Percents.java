package com.quizapp.analytics;

/** Відсотки для повідомлень викладачу: ціле число зі знаком %. */
final class Percents {

    private Percents() {
    }

    static String format(double percent) {
        return Math.round(percent) + "%";
    }
}
