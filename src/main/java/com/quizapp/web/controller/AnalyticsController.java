package com.quizapp.web.controller;

import com.quizapp.analytics.AnalyticsService;
import com.quizapp.domain.Role;
import com.quizapp.domain.User;
import com.quizapp.web.ApiRequest;
import com.quizapp.web.ApiResponse;
import com.quizapp.web.CurrentUser;
import com.quizapp.web.Router;
import com.quizapp.web.dto.StudentReportView;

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
        router.add("GET", "/api/teacher/students", this::students);
    }

    private ApiResponse students(ApiRequest request) {
        User teacher = currentUser.requireRole(request, Role.TEACHER);
        return ApiResponse.ok(analytics.studentRanking(teacher.id()).stream()
                .map(StudentReportView::from)
                .toList());
    }
}
