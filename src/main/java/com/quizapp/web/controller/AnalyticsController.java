package com.quizapp.web.controller;

import com.quizapp.analytics.AnalyticsService;
import com.quizapp.web.CurrentUser;
import com.quizapp.web.Router;

/**
 * Статистика для викладача: рейтинг студентів і зона ризику.
 */
public class AnalyticsController {

    private final AnalyticsService analytics;
    private final CurrentUser currentUser;

    public AnalyticsController(AnalyticsService analytics, CurrentUser currentUser) {
        this.analytics = analytics;
        this.currentUser = currentUser;
    }

    public void routes(Router router) {
    }
}
