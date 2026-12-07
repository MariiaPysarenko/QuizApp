package com.quizapp.analytics;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Показники одного студента за квізами одного викладача.
 *
 * @param name             ім'я студента для показу викладачу
 * @param quizPercents     результати завершених спроб у відсотках, від найстарішої
 * @param mistakes         скільки разів студент відповів неправильно або пропустив запитання в квізах
 * @param openMistakes     запитання, остання відповідь на які досі неправильна
 * @param fixedMistakes    запитання, на які колись була неправильна відповідь, а остання — правильна
 * @param practiceSessions скільки разів студент працював над помилками з цих квізів
 * @param quizTime         загальний час проходження квізів
 * @param lastActivity     коли студент востаннє щось завершив (квіз або практику)
 */
public record StudentActivity(long studentId,
                              String email,
                              String name,
                              List<Double> quizPercents,
                              int mistakes,
                              int openMistakes,
                              int fixedMistakes,
                              int practiceSessions,
                              Duration quizTime,
                              Instant lastActivity) {

    public StudentActivity {
        quizPercents = List.copyOf(quizPercents);
    }

    public int attempts() {
        return quizPercents.size();
    }

    public double averagePercent() {
        return quizPercents.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    public double bestPercent() {
        return quizPercents.stream().mapToDouble(Double::doubleValue).max().orElse(0);
    }
}
