# Бета Kush для iPhone из Windows

Сборка, симулятор и подписание выполняются GitHub Actions на ARM64-раннере macOS. Для работы с GitHub и App Store Connect достаточно браузера в Windows. Членство Apple Developer Program, регистрацию приложения и отправку на TestFlight App Review оформляет владелец Apple-команды.

## Что проверяет CI

- **Android and iOS CI** запускается для PR и при push в `main` или `feature/ios-beta-and-training`. Android собирает debug APK и запускает общие тесты на Android JVM и Desktop JVM. iOS собирает Xcode-проект по общей схеме `Kush`, запускает приложение на iPhone 17 Pro Simulator, выполняет тесты Kotlin/Native и проверку интерфейса XCUITest. Сертификаты и Apple-аккаунт для этой проверки не нужны. При сбое старта журналы появятся в артефакте `ios-startup-failure`. [CI в GitHub Actions](https://github.com/kairagz27/Kush/actions/workflows/ci.yml)
- Обе iOS-сборки используют Xcode 26.4.1 на `macos-26`. Симулятор использует iOS 26.4. С 28 апреля 2026 года Apple принимает загрузки, собранные с Xcode 26 и iOS 26 SDK или новее. Минимальную версию iOS для установки отдельно задаёт `IPHONEOS_DEPLOYMENT_TARGET`. [Требования Apple](https://developer.apple.com/support/upcoming-requirements/requirement-20260428a) · [Образ macOS](https://github.com/actions/runner-images/blob/main/images/macos/macos-26-arm64-Readme.md) · [Совместимость Kotlin](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html#version-compatibility)

## Настройте Apple-команду

1. В Apple Developer выберите команду и скопируйте её **Team ID** из **Membership details**. Владелец команды оформляет членство и принимает действующие соглашения Apple.
2. В **Certificates, Identifiers & Profiles → Identifiers** найдите `kz.kush`. Если идентификатор уже зарегистрирован вашей командой, используйте его. Иначе попробуйте зарегистрировать **App IDs → App → Explicit** с `kz.kush`. Доступность идентификатора подтверждается в портале Apple для вашей команды. Если Apple отклонит его как занятый, зарегистрируйте свой уникальный reverse-DNS ID и укажите его в `IOS_BUNDLE_ID` до первой отправки. Для следующих сборок сохраняйте этот идентификатор, чтобы тестеры могли обновляться. [Регистрация App ID](https://developer.apple.com/help/account/identifiers/register-an-app-id/)
3. В **App Store Connect → Apps → + → New App** выберите iOS, тот же Bundle ID, название Kush, основной язык и внутренний SKU, например `KUSH-IOS`. Владелец команды принимает соглашение в **Business**, если оно блокирует создание записи. [Создание записи приложения](https://developer.apple.com/help/app-store-connect/create-an-app-record/add-a-new-app/)
4. Выпустите сертификат **Apple Distribution** и профиль **App Store Connect** для зарегистрированного App ID с этим сертификатом. При наличии подходящего сертификата используйте его `.p12` вместе с закрытым ключом и паролем. [Создание сертификата](https://developer.apple.com/help/account/certificates/create-a-certificate-signing-request/) · [Профиль App Store Connect](https://developer.apple.com/help/account/provisioning-profiles/create-an-app-store-provisioning-profile/)
5. В **App Store Connect → Users and Access → Integrations → App Store Connect API** владелец или администратор включает API, если он ещё недоступен. Создайте отдельный **Team Key** с ролью **Developer** для загрузки билдов. Сохраните **Issuer ID**, **Key ID** и скачайте `AuthKey_<KEY_ID>.p8` при создании. Права командного ключа распространяются на приложения команды. Храните ключ в защищённом окружении GitHub. [Ключи API и роли](https://developer.apple.com/help/app-store-connect/get-started/app-store-connect-api/) · [Роли для загрузки](https://developer.apple.com/help/app-store-connect/manage-builds/upload-builds/)

### Создание сертификата с Windows

В PowerShell перейдите в отдельный локальный каталог для ключей вне репозитория. Подставьте путь к установленному OpenSSL. Пример использует OpenSSL из Git for Windows.

```powershell
$openssl = "$env:ProgramFiles\Git\usr\bin\openssl.exe"
$email = Read-Host "Email владельца Apple Developer"
& $openssl req -new -newkey rsa:2048 -keyout kush-distribution.key -out kush-distribution.csr -subj "/CN=Kush iOS Distribution/emailAddress=$email"
```

Загрузите `kush-distribution.csr` при создании **Apple Distribution**. Скачайте выданный сертификат как `distribution.cer` в тот же каталог. Введите пароль закрытого ключа и новый пароль архива по запросу OpenSSL.

```powershell
& $openssl x509 -inform DER -in distribution.cer -out distribution.pem
& $openssl pkcs12 -export -inkey kush-distribution.key -in distribution.pem -out kush-distribution.p12
```

Скачайте профиль как `Kush.mobileprovision`. Оставьте закрытый ключ и материалы для восстановления подписи в защищённом хранилище.

## Настройте GitHub Environment

В **Settings → Environments** создайте `ios-testflight`. В **Deployment branches and tags** выберите **Selected branches and tags** и добавьте только ветку `main`. Защитите `main` проверками PR. Если есть второй доверенный участник, назначьте его в **Required reviewers** и включите **Prevent self-review**. [Защита окружения GitHub](https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/manage-environments)

| Переменная окружения | Значение |
| --- | --- |
| `IOS_TEAM_ID` | Apple Team ID |
| `IOS_BUNDLE_ID` | Идентификатор из записи App Store Connect. По умолчанию `kz.kush`. |

| Секрет окружения | Значение |
| --- | --- |
| `IOS_DISTRIBUTION_P12` | Base64 файла `kush-distribution.p12` |
| `IOS_DISTRIBUTION_PASSWORD` | Пароль архива `.p12` |
| `IOS_PROVISIONING_PROFILE` | Base64 файла `Kush.mobileprovision` |
| `ASC_KEY_ID` | Key ID ключа App Store Connect |
| `ASC_ISSUER_ID` | Issuer ID команды App Store Connect |
| `ASC_API_PRIVATE_KEY` | Base64 файла `AuthKey_<KEY_ID>.p8` |

Каждая команда кладёт данные для одного секрета в буфер обмена. Вставьте содержимое в соответствующее поле **Environment secrets** до следующей команды.

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path ".\kush-distribution.p12").Path)) | Set-Clipboard
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path ".\Kush.mobileprovision").Path)) | Set-Clipboard
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path ".\AuthKey_YOUR_KEY_ID.p8").Path)) | Set-Clipboard
```

Workflow импортирует сертификат во временную связку ключей. Ключ App Store Connect доступен только шагу загрузки. Номер билда формируется из номера запуска и номера его попытки. Для следующей отправки запускайте новый workflow, чтобы номер был больше номера предыдущей отправленной сборки. [Подпись Xcode на GitHub Actions](https://docs.github.com/en/actions/how-tos/deploy/deploy-to-third-party-platforms/sign-xcode-applications)

## Соберите и пригласите тестеров

1. После проверки PR объедините готовую версию дневника в `main`. На GitHub выберите **Actions → iOS TestFlight → Run workflow → main**. Оставьте **Upload the signed build to App Store Connect** выключенным для пробной подписанной сборки. Для отправки запустите новый workflow с отмеченной опцией. Если для окружения настроено подтверждение, дождитесь его. [Ручная сборка](https://github.com/kairagz27/Kush/actions/workflows/ios-testflight.yml)
2. Откройте запуск в **Actions → iOS TestFlight → Sign iOS beta**. В шагах **Archive and export signed iOS app** и **Upload to App Store Connect** видны сообщения Xcode и загрузки. В итогах запуска указан номер билда. В обычном CI артефакт `ios-simulator-ci` содержит снимок симулятора, журналы Xcode и результаты тестов. Подписанный IPA остаётся во временном каталоге раннера.
3. В **App Store Connect → Apps → Kush → TestFlight → iOS → Build Uploads** проверьте состояние этого номера. При **Failed** откройте подробности и проверьте письмо Apple. Для пустого списка сверьте успешное выполнение шага загрузки, выбранную Apple-команду и Bundle ID записи приложения. Для статуса **Missing Compliance** заполните сведения об экспортном контроле в TestFlight. Если обработка длится более 24 часов, обратитесь в Apple с номером сборки и записью загрузки. [Загрузка сборок](https://developer.apple.com/help/app-store-connect/manage-builds/upload-builds/) · [Статусы загрузки](https://developer.apple.com/help/app-store-connect/reference/app-uploads/build-upload-statuses/)
4. В **TestFlight** создайте внутреннюю группу. Затем создайте внешнюю группу в **External Testing**, добавьте обработанную сборку и заполните **What to Test**, данные для связи и сведения для проверки. Владелец нажимает **Submit Review** для первого внешнего билда. После одобрения включите распространение и пригласите друзей по email либо создайте **Public Link** с ограничением числа участников. Друзья открывают приглашение на iPhone и устанавливают Kush через TestFlight. [Внешние тестировщики](https://developer.apple.com/help/app-store-connect/test-a-beta-version/invite-external-testers)

## Проверка на физических устройствах

Повторите на iPhone из TestFlight и на Android с подписанным APK соответствующей версии.

- На чистой установке назначьте тренировку на сегодня, вернитесь на главный экран и запустите её из плана.
- Проверьте цифровую клавиатуру и десятичную клавишу в русской и английской системных локалях. По очереди введите `60,5` и `60.5` в одно поле веса (при необходимости вставьте значение) и проверьте, что оба разделителя дают один вес. Введите 8 повторений и отметьте подход одним нажатием.
- В светлой и тёмной темах проверьте читаемость чисел, системные отступы iPhone и кнопки возврата. Перетащите карточку упражнения за заголовок и убедитесь, что подходы переместились вместе с ней. Пройдите фокусом VoiceOver или TalkBack от полей веса и повторений до отметки подхода и кнопки завершения.
- Включите отдых на 60 секунд в карточке упражнения и отметьте ещё один подход. Сверните приложение, подождите несколько секунд и вернитесь. Сверьте остаток таймера с прошедшим временем. Принудительно закройте приложение и запустите снова. Проверьте упражнение, порядок карточек, вес, повторы и отметки.
- Быстро нажмите «Завершить» дважды. В истории должна появиться одна тренировка с правильным подходом. Перезапустите и проверьте её ещё раз.
- Включите авиарежим и выключите Wi-Fi перед просмотром видео. Повторите сценарий тренировки и откройте журнал с графиком общего объёма. На iPhone откройте сетевой ролик впервые и проверьте сообщение об ошибке и текстовую технику. На Android откройте встроенный ролик приседа и проверьте его воспроизведение.
- Установите следующий билд поверх предыдущего через тот же канал. Убедитесь, что журнал, план, черновик и настройки сохранились. Для Android нужен тот же пакет и сертификат подписи, для iPhone — тот же Bundle ID в TestFlight.
