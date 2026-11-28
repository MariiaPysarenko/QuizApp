package com.quizapp;

import com.quizapp.auth.PasswordHasher;
import com.quizapp.auth.Pbkdf2PasswordHasher;
import com.quizapp.importing.googleforms.api.GoogleFormsClient;
import com.quizapp.importing.googleforms.api.GoogleOAuthTokenProvider;
import com.quizapp.importing.googleforms.api.HttpGoogleFormsClient;
import com.quizapp.persistence.jdbc.Database;
import com.quizapp.persistence.jdbc.JdbcAttemptRepository;
import com.quizapp.persistence.jdbc.JdbcQuizRepository;
import com.quizapp.persistence.jdbc.JdbcUserRepository;
import com.quizapp.persistence.jdbc.SchemaInitializer;
import com.quizapp.web.QuizApp;
import com.quizapp.web.http.ApiServlet;
import com.quizapp.web.http.JsonMapper;
import com.quizapp.web.staticfiles.StaticResources;
import com.quizapp.web.staticfiles.StaticServlet;
import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;

/**
 * Запуск Quiz App: вбудований Tomcat із сервлетом API ({@code /api/*}) і сервлетом вебінтерфейсу (усе інше).
 * Якщо задано DB_URL — дані в PostgreSQL, інакше — у пам'яті.
 * Якщо задано GOOGLE_CREDENTIALS — увімкнено імпорт через Google Forms API.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.fromEnvironment();
        QuizApp app = createApp(config);

        Path workDir = Files.createTempDirectory("quizapp-tomcat");
        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(workDir.toString());
        tomcat.setPort(config.port());
        tomcat.getConnector();

        Context context = tomcat.addContext("", workDir.toAbsolutePath().toString());
        Tomcat.addServlet(context, "api", new ApiServlet(app.router(), new JsonMapper()));
        context.addServletMappingDecoded("/api/*", "api");
        Tomcat.addServlet(context, "web", new StaticServlet(new StaticResources("web")));
        context.addServletMappingDecoded("/", "web");

        tomcat.start();
        System.out.println("Quiz App запущено: http://localhost:" + config.port()
                + " (вебінтерфейс), API — http://localhost:" + config.port() + "/api");
        if (config.teacherInviteCode() == null || config.teacherInviteCode().isBlank()) {
            System.out.println("Увага: TEACHER_INVITE_CODE не задано — реєстрацію викладачів вимкнено.");
        }
        tomcat.getServer().await();
    }

    private static QuizApp createApp(AppConfig config) {
        PasswordHasher hasher = new Pbkdf2PasswordHasher();
        Clock clock = Clock.systemUTC();
        GoogleFormsClient googleForms = createGoogleFormsClient(config);
        if (!config.usesDatabase()) {
            System.out.println("Дані зберігаються в пам'яті й зникнуть після зупинки сервера (DB_URL не задано).");
            return QuizApp.inMemory(hasher, config.teacherInviteCode(), clock, googleForms);
        }
        Database database = new Database(config.dbUrl(), config.dbUser(), config.dbPassword());
        new SchemaInitializer(database).run();
        System.out.println("Дані зберігаються в PostgreSQL: " + config.dbUrl());
        return QuizApp.create(new JdbcQuizRepository(database), new JdbcAttemptRepository(database),
                new JdbcUserRepository(database), hasher, config.teacherInviteCode(), clock, googleForms);
    }

    private static GoogleFormsClient createGoogleFormsClient(AppConfig config) {
        if (!config.usesGoogleFormsApi()) {
            System.out.println("Імпорт через Google Forms API вимкнено (GOOGLE_CREDENTIALS не задано).");
            return null;
        }
        System.out.println("Імпорт через Google Forms API увімкнено. Під час першого імпорту відкриється браузер для входу в Google.");
        return new HttpGoogleFormsClient(
                new GoogleOAuthTokenProvider(Path.of(config.googleCredentials()), config.googleTokensDir()));
    }
}
