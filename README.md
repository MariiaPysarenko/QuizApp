<p align="center"><img src="src/main/resources/web/img/logo.svg" alt="Quiz App" height="72"></p>

# Quiz App — система онлайн-тестування

Вебзастосунок для створення квізів (вручну або імпортом із Google Forms),
їх проходження з автоматичним оцінюванням і роботи над помилками.

Навчальний пет-проєкт з дисципліни «Програмування на Java».

## Документація

- [SDLC](docs/SDLC.md) — методологія, фази, таймлайн
- [SDD](docs/SDD.md) — вимоги, архітектура, модель даних, API, патерни

## Технології

Java 21, Maven, Jakarta Servlet (вбудований Tomcat), Jackson, JDBC + PostgreSQL, JUnit 5.
Вебінтерфейс — HTML, CSS і JavaScript-модулі без фреймворків.

## Запуск тестів

```bash
mvn test
```

Звіт про покриття: `target/site/jacoco/index.html`.

## База даних

Застосунок працює з PostgreSQL, якщо задано змінну `DB_URL`; без неї дані зберігаються в пам'яті
(зручно для швидкого запуску й демо). Таблиці створюються автоматично під час запуску (`src/main/resources/db/schema.sql`).

Підготовка бази (один раз, у pgAdmin → Query Tool від імені `postgres`):

```sql
CREATE USER quizapp WITH PASSWORD 'quizapp';
CREATE DATABASE quizapp OWNER quizapp;
CREATE DATABASE quizapp_test OWNER quizapp;
```

| Змінна | Приклад | Для чого |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/quizapp` | база застосунку |
| `DB_USER`, `DB_PASSWORD` | `quizapp`, `quizapp` | облікові дані |
| `TEST_DB_URL`, `TEST_DB_USER`, `TEST_DB_PASSWORD` | `jdbc:postgresql://localhost:5432/quizapp_test`, … | тести репозиторіїв на PostgreSQL; без них ці тести пропускаються |

Тестова база очищається перед кожним тестом — не вказуйте в `TEST_DB_URL` робочу базу.

## Імпорт через Google Forms API

Викладач імпортує квіз за посиланням на Google Form через Google Forms API:
`POST /api/quizzes/import/google-forms-api` з тілом `{"formUrl": "https://docs.google.com/forms/d/<id>/edit"}`.
Імпортуються запитання «Один із списку» та «Спадний список» з позначеною правильною відповіддю;
інші типи пропускаються, причина є у звіті. Квіз створюється чернеткою.

Налаштування (один раз):

1. [Google Cloud Console](https://console.cloud.google.com): створіть проєкт, увімкніть **Google Forms API**.
2. **Google Auth Platform**: налаштуйте екран згоди (Audience — External) і додайте свій Gmail у **Test users**.
3. **Clients → Create client → Desktop app**, завантажте JSON і збережіть **поза репозиторієм**, напр. `C:\Users\<ви>\QuizApp_secrets\credentials.json`.
4. Задайте змінну `GOOGLE_CREDENTIALS` з повним шляхом до цього файлу.

Під час першого імпорту на комп'ютері з сервером відкриється браузер для входу в Google; токени зберігаються в
`~/.quizapp/google-tokens` (змінна `GOOGLE_TOKENS_DIR`). Доступ лише на читання форм (`forms.body.readonly`).
Імпортувати можна форми, до яких має доступ акаунт, через який виконано вхід. Посилання «для відповідей»
(`/forms/d/e/.../viewform`) не підходить — потрібне посилання на редагування.

Швидка перевірка, коли сервер запущено:

```powershell
powershell -ExecutionPolicy Bypass -File demo\import-google-form.ps1 -FormUrl "https://docs.google.com/forms/d/<id>/edit"
```

## Запуск застосунку

PowerShell, у корені проєкту:

```powershell
$env:TEACHER_INVITE_CODE = "teacher-2026"   # код для реєстрації викладачів
$env:DB_URL = "jdbc:postgresql://localhost:5432/quizapp"   # без цих трьох рядків — дані в пам'яті
$env:DB_USER = "quizapp"
$env:DB_PASSWORD = "quizapp"
mvn compile exec:java
```

Відкрийте в браузері `http://localhost:8080` — це вебінтерфейс. API доступне за адресою `http://localhost:8080/api`
(порт можна змінити змінною `PORT`).

В IntelliJ IDEA: запустіть клас `com.quizapp.Main`, а змінні задайте в
Run → Edit Configurations → Environment variables, наприклад:
`TEACHER_INVITE_CODE=teacher-2026;DB_URL=jdbc:postgresql://localhost:5432/quizapp;DB_USER=quizapp;DB_PASSWORD=quizapp;GOOGLE_CREDENTIALS=C:\Users\<ви>\QuizApp_secrets\credentials.json`.

## Вебінтерфейс

Файли лежать у `src/main/resources/web` і віддаються тим самим сервером, збирати нічого не треба.

- **Головна для гостя:** «Помилився? Розберемось.», демо-квіз із 3 запитань без реєстрації (працює лише
  в браузері) і блоки «Викладачам» / «Студентам».
- **Вхід і реєстрація:** окрема сторінка входу; реєстрація у два кроки — спершу роль, потім форма.
  Викладач реєструється з кодом запрошення (`TEACHER_INVITE_CODE`).
- **Головні після входу:** у студента — помилки до виправлення, нові квізи, останні результати; у викладача —
  зведення, студенти в зоні ризику, чернетки й швидкі дії.
- **Викладач:** мої квізи (чернетки й опубліковані), створення квізу з запитаннями, перегляд із правильними
  відповідями, публікація, імпорт із Google Forms за посиланням зі звітом про пропущені запитання.
  Сторінка «Студенти»: рейтинг за середнім результатом, помилки (зроблені, виправлені, невиправлені), час
  на квізи, міні-графік динаміки і зона ризику з поясненням причини.
- **Студент:** доступні квізи, проходження з таймером (після завершення часу відповіді надсилаються самі),
  результат із розбором і поясненнями, робота над помилками, історія спроб.

Стиль — ігровий: шрифт Montserrat (ліцензія SIL OFL, файл лежить у `web/fonts`), «об'ємні» кнопки, кільце результату
й конфеті за 80%+. Зовнішніх бібліотек і CDN немає. Дані з сервера вставляються в сторінку лише як текст, а заголовок
Content-Security-Policy дозволяє скрипти, стилі й шрифти тільки з цього сервера.

## Демонстрація

Коли сервер запущено, в іншому вікні PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File demo\demo.ps1
```

Скрипт проходить увесь сценарій: реєстрація, створення та публікація квізу,
проходження, перевірка прав доступу, робота над помилками, історія спроб.
Імпорт із Google Forms — окремий скрипт `demo\import-google-form.ps1` (див. вище).

## API

| Метод | Шлях | Хто |
|---|---|---|
| POST | `/api/auth/register` | гість (викладач — з `inviteCode`) |
| POST | `/api/auth/login`, `/api/auth/logout` | гість / користувач |
| GET | `/api/me` | користувач |
| GET | `/api/quizzes`, `/api/quizzes/{id}` | користувач |
| POST | `/api/quizzes` | викладач |
| POST | `/api/quizzes/{id}/publish` | автор квізу |
| POST | `/api/quizzes/import/google-forms-api` | викладач |
| POST | `/api/quizzes/{id}/attempts` | студент |
| POST | `/api/attempts/{id}/submit` | власник спроби |
| GET | `/api/me/attempts` | студент |
| GET | `/api/me/practice`, POST `/api/me/practice/submit` | студент |
| GET | `/api/teacher/students` | викладач |

Помилки повертаються як `{"error": "..."}` з кодами 400, 401, 403, 404, 405, 409, 503.
