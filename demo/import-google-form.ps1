# Імпорт Google Form за посиланням через Google Forms API.
#
# Сервер має бути запущений зі змінною GOOGLE_CREDENTIALS (див. README).
# Під час першого імпорту на цьому комп'ютері відкриється браузер для входу в Google.
#
#   powershell -ExecutionPolicy Bypass -File demo\import-google-form.ps1 -FormUrl "https://docs.google.com/forms/d/<id>/edit"

param(
    [Parameter(Mandatory = $true)][string]$FormUrl,
    [string]$BaseUrl = "http://localhost:8080/api",
    [string]$InviteCode = "teacher-2026"
)

$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

function Call($Method, $Path, $Session, $Body) {
    $json = $Body | ConvertTo-Json -Depth 10
    Invoke-RestMethod -Method $Method -Uri "$BaseUrl$Path" -WebSession $Session `
        -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($json)) `
        -TimeoutSec 300
}

$session = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$email = "teacher$(Get-Date -Format 'HHmmss')@example.com"
Call POST "/auth/register" $session @{ email = $email; name = "Викладач"; password = "secret-password"; role = "TEACHER"; inviteCode = $InviteCode } | Out-Null
Call POST "/auth/login" $session @{ email = $email; password = "secret-password" } | Out-Null
Write-Host "Викладач: $email"
Write-Host "Імпорт форми... (якщо відкрився браузер — увійдіть у Google і дозвольте доступ)" -ForegroundColor Cyan

try {
    $result = Call POST "/quizzes/import/google-forms-api" $session @{ formUrl = $FormUrl }
} catch {
    $status = [int]$_.Exception.Response.StatusCode
    Write-Host "Помилка HTTP $status $($_.ErrorDetails.Message)" -ForegroundColor Red
    exit 1
}

Write-Host "Квіз «$($result.quiz.title)» (id $($result.quiz.id), $($result.quiz.status))" -ForegroundColor Green
Write-Host "Імпортовано запитань: $($result.importedCount)"
foreach ($s in $result.skipped) {
    Write-Host "Пропущено #$($s.position) «$($s.title)»: $($s.reason)" -ForegroundColor Yellow
}
