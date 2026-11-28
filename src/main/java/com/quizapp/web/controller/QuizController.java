package com.quizapp.web.controller;

import com.quizapp.common.ServiceUnavailableException;
import com.quizapp.domain.Quiz;
import com.quizapp.domain.Role;
import com.quizapp.domain.User;
import com.quizapp.importing.ImportResult;
import com.quizapp.importing.QuizImportService;
import com.quizapp.importing.googleforms.api.ApiForm;
import com.quizapp.importing.googleforms.api.FormIds;
import com.quizapp.importing.googleforms.api.GoogleFormsApiQuizAdapter;
import com.quizapp.importing.googleforms.api.GoogleFormsClient;
import com.quizapp.quiz.QuizService;
import com.quizapp.web.ApiRequest;
import com.quizapp.web.ApiResponse;
import com.quizapp.web.CurrentUser;
import com.quizapp.web.Router;
import com.quizapp.web.dto.CreateQuizRequest;
import com.quizapp.web.dto.GoogleFormsApiImportRequest;
import com.quizapp.web.dto.ImportView;
import com.quizapp.web.dto.QuizSummaryView;
import com.quizapp.web.dto.QuizView;

/**
 * Квізи: список, перегляд, створення, публікація, імпорт із Google Forms через API.
 */
public class QuizController {

    private final QuizService quizzes;
    private final QuizImportService importer;
    private final GoogleFormsClient googleForms;
    private final CurrentUser currentUser;

    /** @param googleForms клієнт Google Forms API; {@code null}, якщо імпорт через API не налаштовано */
    public QuizController(QuizService quizzes, QuizImportService importer, GoogleFormsClient googleForms,
                          CurrentUser currentUser) {
        this.quizzes = quizzes;
        this.importer = importer;
        this.googleForms = googleForms;
        this.currentUser = currentUser;
    }

    public void routes(Router router) {
        router.add("GET", "/api/quizzes", this::list);
        router.add("POST", "/api/quizzes", this::create);
        router.add("POST", "/api/quizzes/import/google-forms-api", this::importGoogleFormViaApi);
        router.add("GET", "/api/quizzes/{id}", this::get);
        router.add("POST", "/api/quizzes/{id}/publish", this::publish);
    }

    private ApiResponse list(ApiRequest request) {
        User user = currentUser.require(request);
        return ApiResponse.ok(quizzes.list(user).stream()
                .map(QuizSummaryView::from)
                .toList());
    }

    private ApiResponse get(ApiRequest request) {
        User user = currentUser.require(request);
        Quiz quiz = quizzes.get(user, request.longParam("id"));
        QuizView view = quiz.isCreatedBy(user.id()) ? QuizView.forAuthor(quiz) : QuizView.forStudent(quiz);
        return ApiResponse.ok(view);
    }

    private ApiResponse create(ApiRequest request) {
        User teacher = currentUser.requireRole(request, Role.TEACHER);
        CreateQuizRequest body = request.body(CreateQuizRequest.class);
        Quiz quiz = quizzes.create(teacher.id(), body.toBuilder());
        return ApiResponse.created(QuizView.forAuthor(quiz));
    }

    private ApiResponse publish(ApiRequest request) {
        User teacher = currentUser.requireRole(request, Role.TEACHER);
        Quiz quiz = quizzes.publish(teacher.id(), request.longParam("id"));
        return ApiResponse.ok(QuizSummaryView.from(quiz));
    }

    private ApiResponse importGoogleFormViaApi(ApiRequest request) {
        User teacher = currentUser.requireRole(request, Role.TEACHER);
        if (googleForms == null) {
            throw new ServiceUnavailableException(
                    "Імпорт через Google Forms API не налаштовано: задайте змінну GOOGLE_CREDENTIALS");
        }
        String formId = FormIds.parse(request.body(GoogleFormsApiImportRequest.class).formUrl());
        ApiForm form = googleForms.fetch(formId);
        ImportResult result = importer.importQuiz(new GoogleFormsApiQuizAdapter(form), teacher.id());
        return ApiResponse.created(ImportView.from(result));
    }
}
