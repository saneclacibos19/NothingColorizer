# Системная палитра: первичная проверка 2026-11-14

Задачи 01–03. Это отчёт исследования, не подтверждение трёх независимых акцентов.
Владелец разрешил временную смену темы/палитры и перезапуск целевых процессов.
Новый root-доступ не запрашивался и не использовался.

## Эталон и восстановление

К архиву `releases/baseline-0.8.0-before-palette-redesign-20261114-022003/`
добавлен `remote-settings.txt`: успешный режим `SettingsInstrument remote`, код -1,
без failure. Контрольная сумма добавлена в SHA256SUMS, файл имеет права 0600.
После эксперимента повторный вывод полностью совпал с сохранённым.

У текущего приложения уже есть активный palette_journal: его `before` относится
к прежней зелёной теме. Поэтому существующий режим `roundtrip` не запускался:
он обоснованно отказывается заменять действующий журнал. Вместо этого временная
запись через ADB сохраняла текущий JSON, восстанавливала его только при совпадении
с нашей последней записью, затем проверяла точное совпадение JSON, трёх ресурсов
и существующего журнала. Настройки приложения не перезаписывались.

## Одиночный источник: подтверждён на реальных ресурсах

Протокол: `releases/palette-capability-check-20261114-022254.txt`.
Чтение `cmd overlay lookup --user 0 android android:color/system_accentN_100`:

| Состояние | accent1 | accent2 | accent3 |
|---|---|---|---|
| Исходное | #FFFFDAD9 | #FFFFDAD9 | #FFFFDDAF |
| Временный seed 0077ff | #FFD8E2FF | #FFDBE2F9 | #FFFCD7FB |
| Восстановлено | #FFFFDAD9 | #FFFFDAD9 | #FFFFDDAF |

Это доказательство изменения ресурсов Android, не визуальная приёмка виджетов.
Проверялось временное изменение существующего managed JSON через shell;
сам `PaletteController.applySeed` в этом эксперименте не вызывался.

## Независимые три акцента: пока блокируют зависимые задачи

`applySeed` записывает одинаковый источник в system_palette/accent_color.
Он не передаёт три независимых источника. AOSP документирует разворачивание
источника в пять тональных палитр. На актуальном APK прошивки подтверждена та же
структура `ThemeOverlayController`: `createOverlays(int)` создаёт light/dark
ColorScheme из одного int, `createAccentOverlay()` получает accent1/2/3 этой схемы.
Создаются также семантические system_primary/secondary/tertiary ресурсы через
MaterialDynamicColors: замены только трёх отдельных ресурсов недостаточно.

Исследован APK `/system_ext/priv-app/NothingSystemUI/NothingSystemUI.apk`, SHA-256:
`1a7f0156871c35db3558309facc90ba8ff0007f0e4ce1ad530686b4acd095d16`.
Локальная выборочная декомпиляция: `/tmp/opencode/NothingThemeOverlayController.java`.
JADX 1.5.6 завершился с одной ошибкой; неполную декомпиляцию нельзя считать полным
доказательством поведения прошивки. Исследовательские hooks не добавлялись.

Возможные пути, ни один ещё не принят:

1. Расширить существующий SystemUI/libxposed путь построения палитры, согласовав
   тональные и семантические ресурсы обеих тем. Дополнительный root не обязателен
   как предположение, но реализуемость и безопасный откат ещё не доказаны.
2. Fabricated overlays через root. `cmd overlay help` телефона прямо требует root;
   AOSP OverlayManagerShellCommand проверяет ROOT_UID. Текущий скрытый
   `applyOverrides()` вызывает su и не считается проверенным. Не запускался.

Не выдавать root за единственный возможный путь и не обещать, что WRITE_SECURE_SETTINGS
само по себе разрешает независимую тройку. Задачи 06/09 и редактор троек пока заблокированы.

## Светлая/тёмная тема: shell работает, приложение пока не подтверждено

Выполнено `cmd uimode night no`, проверен ответ `Night mode: no`, затем восстановлен
исходный `yes` и проверен ответ. Исходный JSON палитры сохранён точно.
Это не проверка переключателя приложения и не визуальная приёмка.

`dumpsys uimode` сообщает `mNightModeLocked=true`. В AOSP Android 16
`UiModeManagerService.setNightMode` при блокировке требует MODIFY_DAY_NIGHT_MODE;
существующее WRITE_SECURE_SETTINGS не доказывает этот доступ.
`setApplicationNightMode` меняет только приложение, поэтому не заменяет требование.
Нужно проверить разрешённый путь из приложения; новые привилегии отдельно согласовать.

На первом шаге точки уведомлений, часы/дата и декоративный отпечаток ещё не исследовались.
Биометрическая логика/HBM не затрагивались, экран специально не блокировался.

## Продолжение: чтение без изменения телефона

### Дополнение: реальная проверка системной темы из UID приложения

В androidTest добавлен mode=theme_access: вызывает именно UiModeManager.setNightMode,
не setApplicationNightMode и не shell-запись. Проба разрешена только из фиксированного
режима, не трогает automatic/custom расписания; при успешном изменении возвращает
исходный режим в finally. Внешнее изменение на третий режим не перезаписывается.

На текущем устройстве UID=10385, MODIFY_DAY_NIGHT_MODE=false. Вызов обратного режима
вернулся без исключения, но getNightMode остался MODE_NIGHT_YES=2. Внешняя shell-сверка
тоже показала night=yes до/после; JSON палитры не изменился. Код instrumentation=-1
означает успешное выполнение ПРОБЫ, не успех переключения темы. WRITE_SECURE_SETTINGS
действительно недостаточно для этого API на данной прошивке.

По dumpsys package у com.android.systemui MODIFY_DAY_NIGHT_MODE уже granted=true.
Кандидат без root — узкий запрос через существующий SystemUI/libxposed scope, с
проверкой user scope, отказа, восстановления и no-op. Это дополнительная
привилегированная операция по сравнению с существующей командой перезапуска;
её нужно согласовать перед реализацией, не вводить shell/root-обход незаметно.
SystemUI-вызов ещё не реализован и не проверен. Если этот путь не разрешён,
автоматическое системное переключение темы остаётся блокером требований задачи 10.

После отдельного разрешения владельца выполнен debug-only прототип. Реальный
SystemUI UID=10229 через UiModeManager.setNightMode переключил SYSTEM mode
dark → light → dark, затем light → dark → light. Промежуточные значения подтверждены
независимым чтением `cmd uimode night`, а не локальной темой приложения. Оба прогона
theme_bridge завершились кодом -1. Исходный dark, JSON и приватные настройки
восстановлены; APK перед пробой переустановлен обратно и SystemUI перезапущен,
так что диагностический обработчик на телефоне больше не загружен. Root не вызывался.

Протокол: `releases/theme-bridge-capability-20261114.txt`. Классы/entry прототипа
находятся только в src/debug; проверена их фактическая изоляция от release APK.
Это доказательство возможности, не готовый production apply: ещё нужны проверка
профилей, ответ/ошибки/идемпотентность, расписания automatic/custom и визуальное
завершение переключения. Обнаружен также риск lifecycle/чужого classloader в
существующих SystemUI hooks; не объявлять все остальные обработчики проверенными.

После просьбы владельца ничего не менять выполнялись только чтение APK/ресурсов
и локальный анализ. Не выполнялись установка APK, instrumentation, su, запись
настроек, переключение темы, блокировка или перезапуск процессов.

### Воспроизводимый снимок ресурсов

Добавлен `tests/palette_resource_snapshot.py`, только чтение:

```sh
python3 tests/palette_resource_snapshot.py --adb /полный/путь/к/adb
```

Читает все 65 тонов accent1/2/3 и neutral1/2 и по primary/secondary/tertiary для
light/dark — всего 71 ресурс через OverlayManager, а не цвета нашего UI. До/после
сверяет активного пользователя 0, JSON темы и night mode. Не импортирует настройки,
не вызывает приложение, не пишет на устройство. Изменение состояния во время
чтения или неразрешённый ресурс прекращают проверку с ошибкой.
Снимок не атомарен: стабильность JSON/режима не гарантирует завершения асинхронной
регенерации overlays. Для проверки apply требуется отдельно дождаться ожидаемых
ресурсов; этот сценарий не является такой проверкой.

Пять host-тестов сценария проходят; вместе с прежними — 13 Python-тестов.
На телефоне сценарий прошёл, прочитан 71 ресурс. Выборка и SHA APK сохранены в
`releases/palette-readonly-audit-20261114.txt`.

### Конкретный путь для трёх акцентов, требующий следующего эксперимента

Успешно декомпилированы отдельные классы ColorScheme, TonalPalette, DynamicScheme,
DynamicColors и ThemeOverlayApplier из текущего NothingSystemUI.apk.
У `com.google.ux.material.libmonet.dynamiccolor.DynamicScheme` есть конструктор:

`(Hct, Variant, boolean isDark, double contrast, TonalPalette primary,
TonalPalette secondary, TonalPalette tertiary, TonalPalette neutral,
TonalPalette neutralVariant)`.

Это позволяет использовать штатный HCT/Monet и передать три независимые палитры
без самописной цветовой математики. Однако `ColorScheme` отдельно хранит final
`mAccent1/2/3`, `mMaterialScheme`, `mNeutral1/2` и `mError`. Подмена только
DynamicScheme не обновит старые tonal API; подмена только mAccent не обновит
семантические роли. Изменять final-поля не предлагается как доказанное решение.

Безопасный кандидат для прототипа — сформировать согласованные accent и dynamic
FabricatedOverlay на границе `createAccentOverlay` / `createDynamicOverlay`,
сохранив нейтрали/ошибки и существующий штатный ThemeOverlayApplier. Его транзакция
уже регистрирует fabricated overlays и включает их в нужных user scopes из
SystemUI. Это не разрешение расширять scope: нужно отдельно проверить текущего
пользователя, managed-сессию и не затронуть профили, не участвующие в применении.

Дополнительная ловушка: `colorSchemeIsApplied` сверяет реальные ресурсы со старой
`mColorScheme`. Нужно доказать корректность этой проверки и событий обновления;
простое отключение проверки создаст риск ложного успеха. Ни hook, ни privileged
prototype не добавлены, самостоятельные изменения трёх акцентов всё ещё не проверены.

Уточнение дальнейшего анализа: DynamicScheme имеет также десятиаргументный
конструктор с Optional<TonalPalette> errorPalette; девятиаргументный делегирует ему.
Он присваивает final primary/secondary/tertiary/neutral palettes, после чего
ColorScheme создаёт собственные mAccent1/2/3 из этого же DynamicScheme. Поэтому
кандидат безопаснее подмены только готовых overlays — заменить три palette-аргумента
в этой ранней точке, строго в области createOverlays; нейтрали, error, style,
контраст и source HCT не менять без отдельного обоснования. Это ещё не гарантия:
CONTENT/FIDELITY используют source HCT в вычислении некоторых ролей, поэтому
доказательство для TONAL_SPOT не будет автоматически доказательством всех стилей.
Потребуются защита от рекурсии нативного генератора, проверка actual classloader,
повторных callback и отсутствие подстановки в других потребителях DynamicScheme.
Эксперимент ещё не реализован; число независимых доказанных акцентов не увеличилось.

#### Блокирующая граница рабочего профиля перед экспериментом

При подготовке следующего среза read-only проверка показала: пользователь 11 —
MANAGED_PROFILE, RUNNING_UNLOCKED. У пользователей 0 и 11 одновременно включены
ОДНИ И ТЕ ЖЕ идентификаторы `com.android.systemui:neutral`, `:accent`, `:dynamic`.
В коде updateThemeOverlays() собираются enabled profiles и передаются в
ThemeOverlayApplier.applyCurrentUserOverlays(). Поэтому недостаточно ограничить
исполнение hook UID пользователя 0: перерегистрация прежнего fabricated overlay
меняет общую таблицу ресурсов, которой пользуется также рабочий профиль.

Обычный прототип на штатных именах overlay затронет оба профиля; это расширяет
область изменения относительно owner-only пробы темы и требует отдельного согласия.
Никакие overlays в ходе этой проверки не менялись.

Безопасная альтернатива — изолированный прототип с НОВЫМИ идентификаторами overlay,
включением только для пользователя 0, сохранением прежних глобальных регистраций,
и явным отключением/удалением только собственных тестовых overlays при откате.
Простая подмена managedProfiles на пустой Set без новых ID не изолирует изменения.
До согласования области эксперимента не регистрировать/не заменять overlays.

**Решение владельца и результат, 2026-11-15:** основной и рабочий профили должны
иметь одинаковые цвета. После этого согласования выполнен общий debug-only
эксперимент на штатных SystemUI overlays, без root. Каждый из трёх акцентов
поочерёдно изменён; на user 0 и 11 совпали все 71 измеряемых цвета. Изменялись
только выбранная tonal family и её primary/secondary/tertiary light/dark роли;
измеряемые нейтрали/остальные акценты оставались прежними. Native DynamicScheme
получал новые palette-аргументы ДО создания legacy ColorScheme полей, а штатная
colorSchemeIsApplied не перехватывалась и не отключалась.

Способ доказан только для текущей прошивки/TONAL_SPOT. Протокол и ограничения:
`releases/three-accent-capability-20261115.txt`. После каждого изменения обе палитры
точно возвращались. Финальный restart прежнего APK выявил дрейф существующего
startup-пути при неизменном JSON; штатный settings observer принудительно
сигнализирован с обратимым nonce, затем оба полных снимка совпали с исходными.
Причина restart-дрейфа не установлена; это обязательный дефект для задачи 09,
а не готовая production persistence. Диагностический APK снят; прежний APK,
системные цвета, JSON и настройки сверены после фактического восстановления.

Для будущей приёмки расширен read-only probe:

```sh
python3 tests/palette_resource_snapshot.py --adb /путь/к/adb --before before.json --accent 2
```

Принимает только полный owner-снимок, проверяет изменение выбранной tonal-палитры
и основной semantic role в обеих темах, запрещает изменения других измеряемых
палитр/ролей и состояния темы. Это минимальный шлюз из 71 ресурса, а не полная
проверка всех dynamic/fixed/container/error roles; снимки последовательные.
Четыре новых регрессии прошли, всего Python=17. Текущий снимок телефона снова
прочитан без изменений настроек; реальное изменение трёх акцентов ещё не проверено.

### Карта новых целей из APK — кандидаты, не подтверждение активного пути

| Цель | Найденный владелец / точка входа | Граница безопасности |
|---|---|---|
| Точка уведомления Launcher | `DotRenderer.draw(Canvas, DrawParams)` читает `DrawParams.dotColor`; `BubbleTextView` задаёт shortcut_dot_color или bauhaus_dot_color | Менять только цвет точки на время draw с восстановлением; не символ, bitmap тени, геометрию, scale или видимость. Учитывать прозрачный dotColor и preload badge: тот же renderer не всегда означает уведомление |
| Часы Nothing на блокировке | `NTClockFaceController.events.onThemeChanged` → `NTClockView.onThemeChanged`; `GeneralClockView.refreshColor` задаёт цвета дочерним элементам, `NDotClockView.drawClock` задаёт свой Paint color filter | Один hook базового refreshColor недостаточен для всех стилей. Не менять время, draw целого Keyguard, doze/анимации и стили |
| Дата блокировки | `KeyguardSliceView.showSlice` / `updateTextColors` / `setTextColor` | Общая покраска Slice затронет также другие строки/иконки. Дату сначала выделить по структурному идентификатору строки без чтения личного текста; точный активный путь пока не доказан |
| Декоративный отпечаток Nothing | `NTUdfpsView.updateFPColor` задаёт COLOR_FILTER только `mScanningAnimView`, ID nt_fp_scanning | В этом же классе есть HBM/illumination: целиком перехватывать/фильтровать его нельзя. Нужна проверка реального активного drawable и состояний. Наличие класса не доказывает наличие экранного сенсора/значка у A001 |

`UdfpsKeyguardView` в этой прошивке содержит fingerprintDrawablePlaceHolder;
`UdfpsFpDrawable.draw` зависит от isDisplayConfigured. Этот fallback нельзя считать
доказанным реальным значком. Классы NTUdfpsIlluminationController,
NTUdfpsBrightnessController, NTUdfpsDimLayerController, NTUdfpsSurfaceView,
сенсорные bounds, touch overlay и аутентификация исключены из целей окраски.

Уточнение по фактическому дереву текущего SystemUI, 2026-11-15:
`releases/lockscreen-target-audit-20261115.txt`. Attached clock —
NTypeClockView_16B с собственным Paint filter в drawClock. Для даты исходники
подтверждают URI-tag `content://com.android.systemui.keyguard/date`, но tag
ещё не прочитан в живом процессе. DeviceEntryIconView использует выделенный
ntFpDrawable для FINGERPRINT normal/AOD; общий device_entry_icon_fg также
рисует LOCK/UNLOCK/FACE. Наличие старого NTUdfpsView не доказывает его участие.
Эти данные уточняют кандидатов, но не доказывают успешную окраску на блокировке.

### Причина возможного расхождения иконок и виджетов (задачи 04–05)

Контрольная сумма ранее сохранённого launcher.apk совпала с APK, установленным
сейчас: `57ebac65447e0c63a608937f4b1e790c74dd225bbefbf4685c2ec0603746fd5e`.
AAPT2 показывает для `mono_color_foreground_color`:

- обычная конфигурация: `@0x01060033` = `android:color/system_neutral2_700`;
- night: `@0x0106003a` = `android:color/system_accent1_100`.

Соответствие ID проверено по android.R.color SDK 36. Иконки используют этот ресурс,
а WidgetViews и resource-путь виджетов всегда берут accent1_100. Поэтому совпадение
источника в текущей тёмной теме не доказывает совпадение в светлой. Для контекста
карточек дополнительно важно уже существующее чтение из Application Launcher.

В текущем Nothing Widgets `date.ui.DateView` создаёт dayTv программно, задаёт
dayColor и меняет цвет через obtainDayTextColorByPercent при преобразовании карточки.
Есть отдельные smallDayTv, градиенты, holiday/weekday и flip-страница с собственным
Paint фона. Простое добавление date_* ресурса не покрывает весь путь; фильтр всей
карточки недопустим. Для точечного исправления ещё нужен регрессионный тест текущего
рендеринга и сравнение пикселей. Продуктовый код пока не менялся.

## Источники

- https://source.android.com/docs/core/display/dynamic-color
- https://source.android.com/docs/core/display/material
- https://developer.android.com/reference/android/app/UiModeManager
- https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/om/OverlayManagerShellCommand.java
- https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/UiModeManagerService.java
- https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/packages/SystemUI/src/com/android/systemui/theme/ThemeOverlayController.java

Документация получена через Context7; AOSP и APK текущей прошивки сверены отдельно.
Прошивка: Nothing/Galaga/Galaga:16/BP2A.250605.031.A3/2609281137:user/release-keys.
