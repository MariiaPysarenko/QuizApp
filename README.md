<p align="center">
  <img src="src/main/resources/web/img/logo.svg" alt="Quiz App" height="84">
</p>

<h3 align="center">Помилився? Розберемось.</h3>

<p align="center">
  Система онлайн-тестування, яка не просто ставить оцінку, а доводить до знань:<br>
  розбір кожної відповіді, автоматична робота над помилками й зона ризику для викладача.
</p>

<p align="center">
  <img alt="Java 21" src="https://img.shields.io/badge/Java-21-5124ED?style=for-the-badge&logo=openjdk&logoColor=white">
  <img alt="Maven" src="https://img.shields.io/badge/Maven-build-5124ED?style=for-the-badge&logo=apachemaven&logoColor=white">
  <img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-JDBC-5124ED?style=for-the-badge&logo=postgresql&logoColor=white">
  <img alt="Tomcat" src="https://img.shields.io/badge/Tomcat-10.1-5124ED?style=for-the-badge&logo=apachetomcat&logoColor=white">
  <br>
  <img alt="Tests" src="https://img.shields.io/badge/тести-185_✓-58CC02?style=for-the-badge&logo=junit5&logoColor=white">
  <img alt="TDD" src="https://img.shields.io/badge/TDD-red_→_green_→_refactor-58CC02?style=for-the-badge">
  <img alt="No Spring" src="https://img.shields.io/badge/без_Spring-чиста_Java-221A3F?style=for-the-badge">
</p>

---

## Зміст

- [Навіщо цей проєкт](#навіщо-цей-проєкт)
- [Чим Quiz App відрізняється](#чим-quiz-app-відрізняється)
- [Можливості](#можливості)
- [Швидкий старт](#швидкий-старт)
- [Перші кроки після запуску](#перші-кроки-після-запуску)
- [Архітектура й патерни](#архітектура-й-патерни)
- [Тести](#тести)
- [Налаштування](#налаштування)
- [Імпорт із Google Forms](#імпорт-із-google-forms)
- [API](#api)
- [Документація](#документація)

## Навіщо цей проєкт

Звичайний онлайн-тест закінчується оцінкою: студент бачить «6 з 10» і йде далі, а помилки так і лишаються незрозумілими. Викладач бачить таблицю відсотків, але не бачить, хто почав відставати і чому.

Quiz App закриває обидві прогалини:

- **студенту** — розбір кожної відповіді й робота над помилками, доки запитання не буде розв'язане правильно;
- **викладачу** — рейтинг групи й зона ризику з конкретною причиною, а також імпорт готових Google Forms без передруковування.

Це навчальний пет-проєкт із дисципліни «Програмування на Java». Мета — побудувати повноцінний вебзастосунок без фреймворків: власні шари й маршрутизація на сервлетах, JDBC і PostgreSQL, патерни GoF із трьох груп (Builder, Adapter, Strategy, Template Method), розробка за TDD і процес за Scrum.

## Чим Quiz App відрізняється

**Робота над помилками.** Кожне запитання, на яке студент востаннє відповів неправильно, потрапляє в його особисту добірку. Щойно відповідь стає правильною, запитання зникає з неї.

**Зона ризику.** Викладач одразу бачить, кому потрібна допомога, і чому саме: «Результати падають 3 спроби поспіль: 75% → 43% → 29%», «Не виправлено помилок: 12», «Немає активності 11 днів».

**Імпорт із Google Forms.** Тести, які викладач уже має у формі в режимі «Тест», переносяться за одним посиланням через Google Forms API. Непідтримувані типи запитань пропускаються зі звітом.

## Можливості

<table>
<tr>
<td width="50%" valign="top">

### 🎓 Студентам

- Квізи з таймером: коли час вийшов, відповіді надсилаються самі
- Результат одразу: кільце відсотків, розбір і пояснення до кожного запитання
- Робота над помилками з особистою добіркою
- Головна з наступним кроком: скільки помилок чекає, які квізи нові
- Історія спроб

</td>
<td width="50%" valign="top">

### 🧑‍🏫 Викладачам

- Створення квізу: бали, пояснення, обмеження часу, оцінювання за балами або зі штрафом
- Імпорт Google Form за посиланням
- Рейтинг групи: середній і кращий результат, помилки, практика, час, міні-графік динаміки
- Зона ризику з чотирма правилами й конкретними числами
- Чернетки й публікація

</td>
</tr>
</table>

Для гостя є головна сторінка з демо-квізом на 3 запитання (працює без реєстрації, лише в браузері) і реєстрація у два кроки: спершу роль, потім форма. Викладач реєструється з кодом запрошення.

## Швидкий старт

Потрібні **Java 21** і **Maven**. PostgreSQL — за бажанням.

**1. Найшвидше — без бази** (дані зберігаються в пам'яті до зупинки сервера). PowerShell, у корені проєкту:

```powershell
$env:TEACHER_INVITE_CODE = "teacher-2026"
mvn compile exec:java
```

Відкрийте **http://localhost:8080**.

**2. З PostgreSQL.** Один раз створіть базу (pgAdmin → Query Tool від імені `postgres`):

```sql
CREATE USER quizapp WITH PASSWORD 'quizapp';
CREATE DATABASE quizapp OWNER quizapp;
CREATE DATABASE quizapp_test OWNER quizapp;   -- для тестів репозиторіїв
```

Далі запуск:

```powershell
$env:TEACHER_INVITE_CODE = "teacher-2026"
$env:DB_URL = "jdbc:postgresql://localhost:5432/quizapp"
$env:DB_USER = "quizapp"
$env:DB_PASSWORD = "quizapp"
mvn compile exec:java
```

Таблиці створюються автоматично під час запуску (`src/main/resources/db/schema.sql`).

**В IntelliJ IDEA:** запустіть `com.quizapp.Main`, а змінні задайте в *Run → Edit Configurations → Environment variables*:

```
TEACHER_INVITE_CODE=teacher-2026;DB_URL=jdbc:postgresql://localhost:5432/quizapp;DB_USER=quizapp;DB_PASSWORD=quizapp
```

Під час запуску сервер пише в консоль, де зберігаються дані та чи ввімкнено імпорт із Google.

## Перші кроки після запуску

База порожня, тож заповніть її за кілька хвилин:

1. **Викладач:** на головній натисніть «Я викладач» і зареєструйтеся з кодом `teacher-2026` (значення `TEACHER_INVITE_CODE`).
2. Створіть квіз («Новий квіз») або імпортуйте Google Form, потім натисніть «Опублікувати».
3. **Студент:** в іншому браузері або в анонімному вікні натисніть «Я студент» і зареєструйтеся.
4. Пройдіть квіз, навмисно помилившись у кількох запитаннях, — подивіться результат і «Роботу над помилками».
5. Поверніться до викладача: сторінка «Студенти» покаже рейтинг і, якщо результати низькі, зону ризику.

Увесь сценарій можна прогнати й автоматично через API (сервер має бути запущений):

```powershell
powershell -ExecutionPolicy Bypass -File demo\demo.ps1
```

## Архітектура й патерни

Модульний моноліт на чистій Java 21: сервлети (вбудований Tomcat), сервіси, доменна модель, репозиторії на JDBC. Вебінтерфейс — HTML, CSS і JavaScript-модулі без фреймворків і збирання; його віддає той самий сервер.

```mermaid
flowchart LR
    UI["Вебінтерфейс<br/>HTML + CSS + JS"] -->|JSON| API["ApiServlet → Router"]
    API --> S["Сервіси<br/>auth · quiz · attempt<br/>practice · analytics · importing"]
    S --> R["Репозиторії<br/>(інтерфейси)"]
    R --> M["In-memory"]
    R --> J["JDBC → PostgreSQL"]
    S -.->|OAuth 2.0| G["Google Forms API"]
```

| Група | Патерн | Де в коді |
|---|---|---|
| Породжувальний | **Builder** | `QuizBuilder` — покрокова збірка квізу з перевіркою інваріантів у `build()` |
| Структурний | **Adapter** | `GoogleFormsApiQuizAdapter` — форма Google стає квізом; `ServletSession` — `HttpSession` як `ApiSession` |
| Поведінковий | **Strategy** | `WeightedScoring`, `PenaltyScoring`; чотири правила зони ризику (`RiskRule`) |
| Поведінковий | **Template Method** | `AbstractScoringStrategy` — спільний скелет оцінювання |
| Архітектурні | Repository, Front Controller, Composition Root | `*Repository`, `Router`, `QuizApp` / `Main` |

Безпека: паролі — PBKDF2 із сіллю (600 000 ітерацій); нова сесія після входу; студент не отримує правильних відповідей до здачі; SQL лише через `PreparedStatement`; інтерфейс вставляє дані тільки як текст, а Content-Security-Policy дозволяє скрипти лише з цього сервера.

## Тести

```powershell
mvn clean test       # 185 тестів; звіт покриття: target/site/jacoco/index.html
```

- Бізнес-логіка написана за **TDD**: в історії комітів видно `test:` → `feat:` → `refactor:`.
- **Контрактні тести репозиторіїв**: один набір перевіряє і in-memory, і PostgreSQL-реалізації. Тести на PostgreSQL запускаються, якщо задано `TEST_DB_URL`, `TEST_DB_USER` і `TEST_DB_PASSWORD`; інакше вони пропускаються.
- Тестова база очищається перед кожним тестом, тому не вказуйте в `TEST_DB_URL` робочу базу.

## Налаштування

| Змінна | Приклад | Для чого |
|---|---|---|
| `TEACHER_INVITE_CODE` | `teacher-2026` | код для реєстрації викладачів; без нього реєстрацію викладачів вимкнено |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/quizapp` | PostgreSQL; без `DB_URL` дані в пам'яті |
| `GOOGLE_CREDENTIALS` | `C:\Users\<ви>\QuizApp_secrets\credentials.json` | імпорт із Google Forms; без неї імпорт вимкнено |
| `GOOGLE_TOKENS_DIR` | за замовчуванням `~/.quizapp/google-tokens` | де зберігаються токени Google |
| `PORT` | `8080` | порт сервера |
| `TEST_DB_URL`, `TEST_DB_USER`, `TEST_DB_PASSWORD` | `jdbc:postgresql://localhost:5432/quizapp_test` | тести репозиторіїв на PostgreSQL |

## Імпорт із Google Forms

<details>
<summary><b>Як налаштувати</b> (потрібно лише для імпорту)</summary>

1. [Google Cloud Console](https://console.cloud.google.com): створіть проєкт і увімкніть **Google Forms API**.
2. **Google Auth Platform**: налаштуйте екран згоди (Audience — External) і додайте свій Gmail у **Test users**.
3. **Clients → Create client → Desktop app**: завантажте JSON і збережіть його **поза репозиторієм**.
4. Задайте `GOOGLE_CREDENTIALS` з повним шляхом до цього файлу.

Під час першого імпорту на комп'ютері з сервером відкриється вікно входу в Google. Доступ надається лише на читання форм (`forms.body.readonly`). Потрібне посилання на **редагування** форми (`/forms/d/<id>/edit`), а не «для відповідей». Форма має бути в режимі «Тест» із позначеними правильними відповідями. Імпортуються запитання «Один із списку» та «Спадний список»; квіз створюється чернеткою.

Перевірка з командного рядка:

```powershell
powershell -ExecutionPolicy Bypass -File demo\import-google-form.ps1 -FormUrl "https://docs.google.com/forms/d/<id>/edit"
```

</details>

## API

<details>
<summary><b>Ендпоінти REST API</b> (JSON, сесія через cookie)</summary>

| Метод | Шлях | Хто |
|---|---|---|
| POST | `/api/auth/register` | гість (email, ім'я, пароль, роль; викладач — з `inviteCode`) |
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

Помилки повертаються як `{"error": "..."}` з кодами 400, 401, 403, 404, 405, 409 і 503.

</details>

## Документація

- 📄 [SDD](docs/SDD.md) — вимоги, архітектура, модель даних, патерни, API
- 📄 [SDLC](docs/SDLC.md) — методологія, фази, таймлайн

---

<p align="center">
  Навчальний проєкт з дисципліни «Програмування на Java», 2026. Ліцензія MIT.<br>
  Шрифт Montserrat — ліцензія SIL OFL (<code>src/main/resources/web/fonts/OFL.txt</code>).
</p>
