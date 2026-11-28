package com.quizapp.importing.googleforms.api;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.quizapp.common.ServiceUnavailableException;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.List;

/**
 * OAuth 2.0 для настільного застосунку за офіційною бібліотекою Google.
 * <p>
 * Під час першого імпорту відкривається браузер для входу в Google-акаунт; токени зберігаються
 * в окремій теці й далі оновлюються автоматично. Доступ — лише на читання форм.
 */
public final class GoogleOAuthTokenProvider implements AccessTokenProvider {

    static final List<String> SCOPES = List.of("https://www.googleapis.com/auth/forms.body.readonly");
    private static final int CALLBACK_PORT = 8888;
    private static final long REFRESH_BEFORE_SECONDS = 60;

    private final Path credentialsFile;
    private final Path tokensDir;
    private Credential credential;

    /**
     * @param credentialsFile credentials.json клієнта OAuth (тип «Desktop app») із Google Cloud Console
     * @param tokensDir       тека для збережених токенів
     */
    public GoogleOAuthTokenProvider(Path credentialsFile, Path tokensDir) {
        this.credentialsFile = credentialsFile;
        this.tokensDir = tokensDir;
    }

    @Override
    public synchronized String accessToken() {
        try {
            if (credential == null) {
                credential = authorize();
            }
            Long expiresIn = credential.getExpiresInSeconds();
            if (credential.getAccessToken() == null || expiresIn == null || expiresIn < REFRESH_BEFORE_SECONDS) {
                credential.refreshToken();
            }
            return credential.getAccessToken();
        } catch (IOException | GeneralSecurityException e) {
            throw new ServiceUnavailableException("Не вдалося авторизуватися в Google: " + e.getMessage());
        }
    }

    private Credential authorize() throws IOException, GeneralSecurityException {
        JsonFactory json = GsonFactory.getDefaultInstance();
        NetHttpTransport transport = GoogleNetHttpTransport.newTrustedTransport();
        GoogleClientSecrets secrets;
        try (Reader reader = Files.newBufferedReader(credentialsFile, StandardCharsets.UTF_8)) {
            secrets = GoogleClientSecrets.load(json, reader);
        }
        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(transport, json, secrets, SCOPES)
                .setDataStoreFactory(new FileDataStoreFactory(tokensDir.toFile()))
                .setAccessType("offline")
                .build();
        LocalServerReceiver receiver = new LocalServerReceiver.Builder().setPort(CALLBACK_PORT).build();
        return new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");
    }
}
