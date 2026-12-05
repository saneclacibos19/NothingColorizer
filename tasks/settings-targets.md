# Каталог изменяемых элементов Nothing Accent Icons

Дата: 2026-11-13.
Источник: чтение всех `*Tint.java` в `app/src/main/java/dev/astra/nothingaccenticons/`.
Назначение: единый справочник для схемы настроек, транспорта, UI и тестов.
Формат: стабильный ID, название, группа, процесс, текущий цвет/роль, светлая/тёмная ветвь, ограничения, способ обновления.

---

## 1. Launcher (com.nothing.launcher)

### 1.1 Моно-иконки приложений

| Поле | Значение |
|------|----------|
| **Stable ID** | `launcher.mono_icon_foreground` |
| **Название** | Цвет моно-иконок приложений |
| **Группа** | Иконки приложений |
| **Процесс** | `com.nothing.launcher` |
| **Ресурс** | `com.nothing.launcher:color/mono_nothing_foreground_color` |
| **Текущая политика (0.4.1)** | Замена на `mono_color_foreground_color` лаунчера (системный акцент) |
| **Светлая/тёмная** | Один ресурс, тема учитывается через `Resources.Theme` в `getColor` |
| **Ограничения** | Не меняет форму/маску/фоны иконок, не затрагивает сторонние icon packs |
| **Способ обновления** | Хук `Resources.getColor(int, Theme)` — применяется при следующем запросе цвета (при пересоздании иконки/обновлении лаунчера) |
| **Источник в коде** | `IconTintModule.tint()` → `ForegroundTint.isTargetResource()` → `ForegroundTint.apply()` |

### 1.2 Жестовая навигация (полоска)

| Поле | Значение |
|------|----------|
| **Stable ID** | `launcher.nav_handle_light` |
| **Название** | Цвет полоски навигации (светлый вариант) |
| **Группа** | Жестовая навигация |
| **Процесс** | `com.nothing.launcher` |
| **Ресурс** | `com.nothing.launcher:color/taskbar_stashed_handle_light_color` |
| **Текущая политика (0.4.1)** | `android.R.color.system_accent1_100` |
| **Светлая/тёмная** | Явно светлый ресурс |
| **Ограничения** | Геометрия и обработка жестов не меняются |
| **Способ обновления** | Тот же хук `Resources.getColor` |
| **Источник в коде** | `IconTintModule.tint()` → `ForegroundTint.isNavigationHandleResource()` → ветка `shade = system_accent1_100` |

| Поле | Значение |
|------|----------|
| **Stable ID** | `launcher.nav_handle_dark` |
| **Название** | Цвет полоски навигации (тёмный вариант) |
| **Группа** | Жестовая навигация |
| **Процесс** | `com.nothing.launcher` |
| **Ресурс** | `com.nothing.launcher:color/taskbar_stashed_handle_dark_color` |
| **Текущая политика (0.4.1)** | `android.R.color.system_accent1_700` |
| **Светлая/тёмная** | Явно тёмный ресурс |
| **Ограничения** | То же |
| **Способ обновления** | Тот же хук |
| **Источник в коде** | `IconTintModule.tint()` → ветка `shade = system_accent1_700` |

### 1.3 Виджеты — ресурсные цвета текста/даты/погоды

> Все ресурсы ниже проходят через `WidgetTint.shouldTint()` — только светлые нейтральные цвета (min≥180, max-min≤16, alpha>0). Сохраняется альфа оригинала.

| Stable ID | Название | Ресурс (пакет:тип/имя) | Группа | Текущий акцент |
|-----------|----------|------------------------|--------|----------------|
| `widget.text_common_simple` | Общий простой текст | `com.nothing.hearthstone:color/common_simple_text_color` | Виджеты → Текст | `system_accent1_100` |
| `widget.text_common_bold` | Жирный общий текст | `com.nothing.hearthstone:color/common_text_color_bold` | Виджеты → Текст | `system_accent1_100` |
| `widget.text_common_normal` | Обычный общий текст | `com.nothing.hearthstone:color/common_text_color_normal` | Виджеты → Текст | `system_accent1_100` |
| `widget.clock_digital` | Цифровые часы | `com.nothing.hearthstone:color/digital_clock_text_color` | Виджеты → Часы | `system_accent1_100` |
| `widget.clock_analog_bold_hour` | Аналоговые часы:-bold hour | `com.nothing.hearthstone:color/analog_clock_bold_hour_color` | Виджеты → Часы | `system_accent1_100` |
| `widget.clock_analog_bold_minute` | Аналоговые часы: bold minute | `com.nothing.hearthstone:color/analog_clock_bold_minute_color` | Виджеты → Часы | `system_accent1_100` |
| `widget.clock_analog_scale_dial` | Циферблат: шкала dial | `com.nothing.hearthstone:color/analog_clock_scale_dial_color` | Виджеты → Часы | `system_accent1_100` |
| `widget.clock_analog_scale_hour` | Циферблат: часовые засечки | `com.nothing.hearthstone:color/analog_clock_scale_hour_color` | Виджеты → Часы | `system_accent1_100` |
| `widget.clock_analog_scale_hour_simple` | Циферблат: упрощ. часовые | `com.nothing.hearthstone:color/analog_clock_scale_hour_color_simple` | Виджеты → Часы | `system_accent1_100` |
| `widget.clock_analog_scale_minute` | Циферблат: минутные засечки | `com.nothing.hearthstone:color/analog_clock_scale_minute_color` | Виджеты → Часы | `system_accent1_100` |
| `widget.clock_analog_scale_minute_simple` | Циферблат: упрощ. минутные | `com.nothing.hearthstone:color/analog_clock_scale_minute_color_simple` | Виджеты → Часы | `system_accent1_100` |
| `widget.world_clock_city` | Мировые часы: город | `com.nothing.hearthstone:color/world_clock_city_color` | Виджеты → Часы | `system_accent1_100` |
| `widget.world_clock_text` | Мировые часы: текст | `com.nothing.hearthstone:color/world_clock_text_color` | Виджеты → Часы | `system_accent1_100` |
| `widget.date_date` | Дата: основной текст | `com.nothing.hearthstone:color/date_date_text_color` | Виджеты → Дата | `system_accent1_100` |
| `widget.date_contact` | Дата: контакт | `com.nothing.hearthstone:color/date_contact_text_color` | Виджеты → Дата | `system_accent1_100` |
| `widget.battery_text` | Батарея: текст | `com.nothing.hearthstone:color/battery_text_color` | Виджеты → Батарея | `system_accent1_100` |
| `widget.battery_device_primary` | Батарея: устройство primary | `com.nothing.hearthstone:color/battery_device_primary_color` | Виджеты → Батарея | `system_accent1_100` |
| `widget.battery_device_secondary` | Батарея: устройство secondary | `com.nothing.hearthstone:color/battery_device_secondary_color` | Виджеты → Батарея | `system_accent1_100` |
| `widget.battery_preview_primary` | Батарея: превью primary | `com.nothing.hearthstone:color/battery_preview_primary_color` | Виджеты → Батарея | `system_accent1_100` |
| `widget.battery_preview_secondary` | Батарея: превью secondary | `com.nothing.hearthstone:color/battery_preview_secondary_color` | Виджеты → Батарея | `system_accent1_100` |
| `widget.battery_small_preview_primary` | Батарея: маленькое превью primary | `com.nothing.hearthstone:color/battery_small_preview_primary_color` | Виджеты → Батарея | `system_accent1_100` |
| `widget.battery_small_preview_secondary` | Батарея: маленькое превью secondary | `com.nothing.hearthstone:color/battery_small_preview_secondary_color` | Виджеты → Батарея | `system_accent1_100` |
| `widget.pedometer_text` | Шагомер: текст | `com.nothing.hearthstone:color/pedometer_text_color` | Виджеты → Шагомер | `system_accent1_100` |
| `widget.pedometer_person_dot` | Шагомер: точка человека | `com.nothing.hearthstone:color/pedometer_person_dot_color` | Виджеты → Шагомер | `system_accent1_100` |
| `widget.pedometer_walking_circle` | Шагомер: круг ходьбы | `com.nothing.hearthstone:color/pedometer_walking_circle_color` | Виджеты → Шагомер | `system_accent1_100` |
| `widget.compass_font` | Компас: шрифт | `com.nothing.hearthstone:color/compass_font_color` | Виджеты → Компас | `system_accent1_100` |

**Погода (com.nothing.weather):**

| Stable ID | Название | Ресурс | Группа | Текущий акцент |
|-----------|----------|--------|--------|----------------|
| `weather.widget_text` | Текст погоды | `com.nothing.weather:color/widget_text_color` | Виджеты → Погода | `system_accent1_100` |
| `weather.widget_icon` | Иконка погоды | `com.nothing.weather:color/widget_icon_color` | Виджеты → Погода | `system_accent1_100` |
| `weather.widget_icon_fill` | Иконка погоды fill | `com.nothing.weather:color/widget_icon_fill_color` | Виджеты → Погода | `system_accent1_100` |
| `weather.widget_low_temp` | Низкая температура | `com.nothing.weather:color/widget_rectangle_low_temp_txt_color` | Виджеты → Погода | `system_accent1_100` |
| `weather.widget_sunset_line` | Линия заката | `com.nothing.weather:color/widget_sunset_line_color` | Виджеты → Погода | `system_accent1_100` |
| `weather.widget_sunset_line_revert` | Линия заката revert | `com.nothing.weather:color/widget_sunset_line_revert_color` | Виджеты → Погода | `system_accent1_100` |

**Общие ограничения виджетов (ресурсные):**
- Процесс: `com.nothing.launcher` (виджеты запускаются в процессе лаунчера)
- Хуки: `Resources.getColor`, `Resources.getColorStateList`, `TypedArray.getColor`, `TypedArray.getColorStateList`
- `WidgetTint.isLightNeutral()` фильтрует: не перекрашивает цветные, тёмные, полностью прозрачные, stateful списки
- `WidgetTint.EXCLUDED_FIELDS` исключает: background, bg, shadow, border, photo, album, cover, thumbnail, avatar, artwork, preview
- Альфа оригинала сохраняется (`WidgetTint.apply`: `(original & 0xff000000) | (accent & 0x00ffffff)`)
- **Способ обновления**: следующий вызов `getColor`/`getColorStateList` после смены настроек — требует пересоздания виджета или обновления RemoteViews

### 1.4 Виджеты — View/Drawable/Paint пути (WidgetViews.java)

> Эти цели не являются ресурсами; они перехватываются в `WidgetViews.install()` через хуки отрисовки/полей. Требуют отдельного каталогизирования по типам виджетов.

| Stable ID (предложенный) | Название | Тип перехвата | Группа | Примечание |
|--------------------------|----------|---------------|--------|------------|
| `widget.views.textview_color` | TextView текст виджетов | `TextView.setTextColor` / поле `mTextColor` | Виджеты → Draw-перехват | Нужен устойчивый идентификатор роли |
| `widget.views.imageview_tint` | ImageView tint | `ImageView.setImageTintList` | Виджеты → Draw-перехват | |
| `widget.views.paint_color` | Paint цвет | `Paint.setColor` / `Paint.setColorFilter` | Виджеты → Draw-перехват | |
| `widget.views.analog_clock_hands` | Стрелки аналоговых часов | `AnalogClock` отрисовка | Виджеты → Часы | |
| `widget.views.lottie_tint` | Lottie анимации | `LottieAnimationView` / `LottieDrawable` | Виджеты → Анимации | |
| `widget.views.photo_tint` | Тонировка фото-виджетов | `WidgetTint.photoWidgetTint` (static volatile) | Виджеты → Фото | **Сейчас static volatile — не межпроцессная настройка** |

**Критические заметки:**
- `WidgetTint.photoWidgetTint` — `static volatile boolean`, сейчас `true`. Изменение в Activity **не** изменит значение в процессе лаунчера. Требует настоящего канала настроек (задача 02–03).
- `WidgetViews.java` делает полный обход карточки в `onLayout`, повторный поиск методов, обход кадров `AnimationDrawable` каждый кадр. Это предмет оптимизации (plan.md), но для каталога — это путь обновления «при отрисовке».
- Некоторые виджеты сбрасывают цвет в `onDraw` — нужен fallback до доказанной событийной замены.

---

## 2. SystemUI (com.android.systemui)

### 2.1 Быстрые настройки (Quick Settings) — ресурсные поверхности

| Stable ID | Название | Ресурс | Группа | Текущий акцент | Примечание |
|-----------|----------|--------|--------|----------------|------------|
| `qs.tile_active_bg` | Активная плитка фон | `com.android.systemui:color/qs_tile_active_background_color` | Шторка → Плитки | `system_accent1_100` | Только светлые нейтральные |
| `qs.brightness_foreground` | Яркость: foreground ползунка | `com.android.systemui:color/brightness_color_foreground` | Шторка → Яркость | `system_accent1_100` | |
| `qs.volume_n1_100` | Громкость: цвет n1_100 | `com.android.systemui:color/volume_color_n1_100` | Звук → Панель | `system_accent1_100` | |
| `qs.volume_slider` | Громкость: слайдер | `com.android.systemui:color/volume_slider_color` | Звук → Панель | `system_accent1_50` | |
| `qs.volume_select_bg` | Громкость: фон выделения | `com.android.systemui:color/volume_select_bg_color` | Звук → Панель | `system_accent1_50` | |
| `qs.volume_drawer_icon` | Громкость: иконка drawer | `com.android.systemui:color/volume_drawer_icon_color` | Звук → Панель | `system_accent1_100` | |
| `qs.page_indicator_active` | Индикатор страниц QS | `com.android.systemui:color/qs_page_indicator_active_color` | Шторка → Навигация | `system_accent1_100` | |
| `qs.bluetooth_device_bg` | Bluetooth: фон устройства | `com.android.systemui:color/bluetooth_page_nothing_device_background_color` | Шторка → Bluetooth | `system_accent1_100` | |
| `qs.bluetooth_icon_container` | Bluetooth: контейнер иконки | `com.android.systemui:color/bluetooth_page_icon_container_open_color` | Шторка → Bluetooth | `system_accent1_50` | |
| `qs.status_bar_clock` | Часы в статус-баре (QS) | `com.android.systemui:color/status_bar_clock_color` | Статус-бар → Часы | `system_accent1_100` | |
| `qs.status_bar_icon` | Иконки статус-бара (QS) | `com.android.systemui:color/qs_status_bar_icon_color` | Статус-бар → Иконки | `system_accent1_100` | |
| `qs.light_mode_icon_single` | Light mode иконка single-tone | `com.android.systemui:color/light_mode_icon_color_single_tone` | Статус-бар → Иконки | `system_accent1_100` | |

**Ограничения QS:**
- Процесс: `com.android.systemui`
- Фильтр: `WidgetTint.isLightNeutral()` — только светлые нейтральные
- `ColorStateList` с `isStateful()` не меняются (сохраняются disabled/pressed состояния)
- **Способ обновления**: хуки `Resources.getColor*`, `TypedArray.getColor*` — следующий запрос ресурса

### 2.2 Громкость — in-place Drawable/View хуки (VolumeColors.java + QuickSettingsTint.hookVolume)

> Эти цели меняют уже созданные объекты (GradientDrawable, ImageView tint), а не ресурсы.

| Stable ID | Название | Точка перехвата | Группа | Текущая логика |
|-----------|----------|-----------------|--------|----------------|
| `volume.row_fill` | Заливка ряда громкости | `VolumeDialogImplEx.setupSeekbar`, `VolumeDialogImpl.initRow` → `GradientDrawable` fill | Звук → Панель | `system_accent1_50`, только light neutral |
| `volume.row_icon` | Иконка ряда громкости | `VolumeDialogImpl.updateVolumeRowTintH` → `ImageView.setImageTintList` | Звук → Панель | `VolumeColors.rowIcon()`: active/enabled → accent, иначе inactive |
| `volume.selection_bg` | Фон выбора рингтона | `VolumeDialogImpl.initDialog` → `selectedRingerContainer` background | Звук → Панель | `system_accent1_50`, light neutral |
| `volume.selection_icon` | Иконка выбора рингтона | `initDialog` → `selectedRingerIcon` | Звук → Панель | `system_accent1_100` |
| `volume.ringer_icon` | Иконка режима звонка | `initDialog` → `ringerIcon` | Звук → Панель | `system_accent1_100` |
| `volume.captions_icon` | Иконка субтитров | `initDialog` → `captionsIcon` | Звук → Панель | `system_accent1_100` |

**Важные состояния (VolumeColors.rowIcon):**
- `expanded` — панель развёрнута
- `active` — текущий поток активен
- `enabled` — seekbar включен
- Сохраняется различие `active/inactive/disabled` — не превращать всё в один цвет

**Способ обновления:** хуки методов создания/обновления рядов — при следующем показе панели громкости или смене строки.

### 2.3 Яркость — BrightnessSliderView

| Stable ID | Название | Точка перехвата | Группа | Текущий акцент |
|-----------|----------|-----------------|--------|----------------|
| `brightness.slider_layers` | Слои ползунка яркости | `BrightnessSliderView.initialize()` → `mProgressSliderDrawable` (LayerDrawable) | Шторка → Яркость | `system_accent1_100` для light neutral слоёв |

**Примечание:** `initialize()` — private, может быть инлайнирован. `QuickSettingsTint` делает `deoptimize` всех методов класса.

### 2.4 Статус-бар и заголовок шторки — StatusBarTint.java

#### 2.4.1 Диспетчер иконок (DarkIconDispatcherImpl)

| Stable ID | Название | Поле/метод | Группа | Логика |
|-----------|----------|------------|--------|--------|
| `statusbar.icon_dispatcher_light` | Light mode иконка | `mLightModeIconColorSingleTone` | Статус-бар → Иконки | `foreground(context, original)` → shade 100/700 |
| `statusbar.icon_dispatcher_dark` | Dark mode иконка | `mDarkModeIconColorSingleTone` | Статус-бар → Иконки | то же |
| `statusbar.icon_dispatcher_current` | Текущий тент иконок | `mIconTint` | Статус-бар → Иконки | то же |

**Общая точка:** конструктор `DarkIconDispatcherImpl` — перекрашивает все три поля сразу. Нельзя настроить Wi-Fi/сеть/баттерию отдельно без идентификатора каждой иконки.

#### 2.4.2 Dual-tone иконки (DualToneHandler)

| Stable ID | Название | Поле | Группа | Логика |
|-----------|----------|------|--------|--------|
| `statusbar.dualtone_light` | Dual-tone lightColor | `lightColor.single/background/fill` | Статус-бар → Dual-tone | `foreground()` на каждый компонент |
| `statusbar.dualtone_dark` | Dual-tone darkColor | `darkColor.single/background/fill` | Статус-бар → Dual-tone | то же |

**Метод:** `setColorsFromContext(Context)` — пересоздаёт палитру целиком.

#### 2.4.3 TintedIconManager и StatusBarIconView

| Stable ID | Название | Метод | Группа |
|-----------|----------|-------|--------|
| `statusbar.tinted_icon_manager` | TintedIconManager.setTint | `setTint(int, int)` | Статус-бар → Иконки |
| `statusbar.icon_view_static` | StatusBarIconView.setStaticDrawableColor | `setStaticDrawableColor(int)` | Статус-бар → Иконки |

#### 2.4.4 Заголовок шторки (TextView.setTextAppearance)

| Stable ID | Название | Стиль ресурса | Группа | Условие |
|-----------|----------|---------------|--------|---------|
| `statusbar.header_clock` | Часы заголовка | `TextAppearance.QS.Status.NT_CLOCK` | Статус-бар → Заголовок | `StatusBarColors.headerTextShade` → 100/700 |
| `statusbar.header_date` | Дата заголовка | `TextAppearance.QS.Status.NT_DATE` | Статус-бар → Заголовок | то же |
| `statusbar.header_battery` | Батарея заголовка | `TextAppearance.QS.Status.NT_BATTERY` | Статус-бар → Заголовок | то же |

**Ограничение:** асинхронное `setTextAppearance` после установки контроллером. Не перекрывает stateful цвета.

#### 2.4.5 Carrier (экран блокировки)

| Stable ID | Название | Точка | Группа |
|-----------|----------|-------|--------|
| `statusbar.lockscreen_carrier` | Carrier текст | `KeyguardStatusBarView.updateIconsAndTextColors` → `mCarrierLabel.setTextColor` | Статус-бар → Carrier |

#### 2.4.6 Батарея (BatteryLayersDrawable + BatteryColors Proxy)

> **Важно:** SystemUI сам выбирает профиль Active/Warning/Error/None. Модуль меняет только **палитру цветов** внутри профиля, не логику выбора профиля и не пороги заряда.

| Stable ID | Название | Геттер BatteryColors | Шейд (StatusBarColors.shade) | Акцент |
|-----------|----------|---------------------|------------------------------|--------|
| `battery.active_fill` | Активная заливка | `getActiveFill` | 100 | `system_accent1_100` |
| `battery.error_fill` | Ошибка заливка | `getErrorFill` | 700 | `system_accent1_700` |
| `battery.fg` | Foreground | `getFg` | `foregroundShade(original)` | 100/700 |
| `battery.fill` | Fill | `getFill` | `foregroundShade(original)` | 100/700 |
| `battery.fill_only` | FillOnly | `getFillOnly` | `foregroundShade(original)` | 100/700 |
| `battery.warn_fill` | **Warning (заряжается/энергосбережение)** | `getWarnFill` | **0 (не меняется)** | **stock yellow** |

**Текстовые элементы батареи (при Error профиле):**
- `battery.text_only`, `battery.space_sharing_text`, `battery.attribution` — tint на `system_accent1_100` для контраста на тёмном фоне.

**Механизм:** `Proxy.newProxyInstance` оборачивает `BatteryColors` — перехватывает геттеры. `deoptimize` на `setColors`, `setColorsSpecific`, `handleUpdateState`.

**Способ обновления:** вызов `setColors(palette)` — при смене профиля/палитры SystemUI.

---

## 3. Групповые и общие цели (для UI наследования)

| Group ID | Название | Включает | Примечание |
|----------|----------|----------|------------|
| `group.launcher.icons` | Иконки приложения | `launcher.mono_icon_foreground` | |
| `group.launcher.nav` | Жестовая навигация | `launcher.nav_handle_light`, `launcher.nav_handle_dark` | |
| `group.widgets.text` | Виджеты: текст/даты | все `widget.text_*`, `widget.date_*`, `widget.world_clock_*` | |
| `group.widgets.clock` | Виджеты: часы | все `widget.clock_*` | |
| `group.widgets.battery` | Виджеты: батарея | все `widget.battery_*` | |
| `group.widgets.pedometer` | Виджеты: шагомер | `widget.pedometer_*` | |
| `group.widgets.compass` | Виджеты: компас | `widget.compass_font` | |
| `group.widgets.weather` | Виджеты: погода | все `weather.*` | |
| `group.qs.tiles` | QS: плитки | `qs.tile_active_bg`, `qs.page_indicator_active` | |
| `group.qs.brightness` | QS: яркость | `qs.brightness_foreground`, `brightness.slider_layers` | |
| `group.volume.panel` | Громкость: панель | все `volume.*` + `qs.volume_*` | |
| `group.qs.bluetooth` | QS: Bluetooth | `qs.bluetooth_device_bg`, `qs.bluetooth_icon_container` | |
| `group.statusbar.icons` | Статус-бар: иконки | `statusbar.icon_dispatcher_*`, `statusbar.dualtone_*`, `statusbar.tinted_icon_manager`, `statusbar.icon_view_static`, `qs.status_bar_icon`, `qs.light_mode_icon_single` | **Общая точка — нельзя честно обещать независимость всех иконок** |
| `statusbar.header` | Статус-бар: заголовок | `statusbar.header_clock`, `statusbar.header_date`, `statusbar.header_battery`, `statusbar.lockscreen_carrier` | |
| `group.battery` | Батарея (статус-бар) | все `battery.*` | Warning намеренно не меняется |

---

## 4. Исследовательские / не подтверждённые цели

> Не включать в настройки до подтверждения. Помечены для задачи 20.

| Область | Описание | Риск / Статус |
|---------|----------|---------------|
| Уведомления: фон карточек | Перекраска фона каждой карточки уведомлений | Нет подтверждённого хука; может задеть чужие приложения |
| Popup-меню (общие) | Фон/акцент всех popup-меню | Слишком широкий захват; нужен конкретный владелец |
| Bluetooth детальная панель | Дополнительные поверхности кроме двух в QS | Требует исследования ресурсов Nothing SystemUI |
| Иконки отдельно (Wi-Fi, сеть, батарея) | Независимая настройка каждой иконки статус-бара | Общий диспетчер — нет идентификатора на ресурсе |
| Замена формы/масок иконок | Icon packs, изменение drawable | Выходит за рамку «только цвет» |
| Third-party виджеты | `com.nothing.thirdparty`, `com.nothing.cardservice`, `com.nothing.camera`, `com.nothing.soundrecorder` | В `WidgetTint.isWidgetPackage` но нет подтверждённых ресурсов в `CONTENT` |

---

## 5. Правила семантики цвета (для схемы настроек)

Для каждой цели (кроме терминального `stock`) должны быть доступны режимы:

| Режим | Описание | Приоритет |
|-------|----------|-----------|
| `custom` | Пользовательский RGB (HEX), альфа элемента сохраняется | 1 (высший) |
| `system_accent` | Динамический системный акцент соответствующей роли/шейда (100/50/700) | 2 |
| `group` | Настройка группы (если задана) | 3 |
| `default` | Политика 0.4.1 (совместимость при обновлении) | 4 |
| `stock` | **Настоящий штатный результат без нашей подстановки** — терминальный, без наследования | 5 (низший, терминальный) |

**Наследование:** элемент → группа → общий акцент → default. `stock` обрывает цепочку.

**Общий выключатель модуля** = обход наших замен (hook возвращает original), а не отключение Vector.

---

## 6. Способы обновления — сводка для транспорта (задача 02)

| Категория | Механизм | Когда применяется | Требует перезапуска процесса? |
|-----------|----------|-------------------|-------------------------------|
| Ресурсные цвета (Resources.getColor*) | Хук перехватывает чтение | Следующий запрос ресурса | Нет (но виджеты/RemoteViews могут требовать обновление) |
| ColorStateList (ресурсные) | Хук getColorStateList | Следующий запрос | Нет |
| In-place Drawable/View (GradientDrawable, ImageView tint) | Хук метода создания/обновления | При следующем показе/пересоздании UI | Нет (панель громкости, QS пересоздаются) |
| Proxy палитры (BatteryColors) | Proxy перехватывает геттеры | При следующем `setColors()` | Нет |
| Static volatile поля (photoWidgetTint) | **НЕ РАБОТАЕТ межпроцессно** | — | **Требует транспорта настроек** |

**Вывод:** транспорт настроек нужен минимум для:
1. Всех ресурсных целей (мгновенно при следующем getColor)
2. In-place целей (при следующем показе UI)
3. **Критично** — для `WidgetTint.photoWidgetTint` и любых static полей

---

## 7. Проверка каталога против исходников

| Исходник | Метод/поле | Соответствует каталогу? |
|----------|------------|-------------------------|
| `IconTintModule.tint()` | `ForegroundTint.isTargetResource` → `mono_nothing_foreground_color` | ✅ `launcher.mono_icon_foreground` |
| `IconTintModule.tint()` | `ForegroundTint.isNavigationHandleResource` → light/dark | ✅ `launcher.nav_handle_light/dark` |
| `IconTintModule.installWidgetColors()` | `WidgetTint.shouldTint` → `CONTENT` + `WEATHER_CONTENT` | ✅ все ресурсные виджеты |
| `IconTintModule.installWidgetColors()` | `TypedArray` хуки | ✅ те же ресурсы |
| `WidgetViews.install()` | View/Drawable/Paint/Lottie хуки | ⚠️ частично (нужен уточнённый каталог по типам виджетов) |
| `QuickSettingsTint.SURFACES` | 12 записей | ✅ все в каталоге QS |
| `QuickSettingsTint.hookVolume()` | 6 точек входа | ✅ все в каталоге Volume |
| `QuickSettingsTint.hookBrightness()` | `BrightnessSliderView.initialize` | ✅ `brightness.slider_layers` |
| `StatusBarTint.hookDispatcher()` | `DarkIconDispatcherImpl` constructor | ✅ 3 поля диспетчера |
| `StatusBarTint.hookDualTone()` | `DualToneHandler.setColorsFromContext` | ✅ light/dark color |
| `StatusBarTint.hookIconSetters()` | `TintedIconManager.setTint`, `StatusBarIconView`, `BatteryMeterView` | ✅ |
| `StatusBarTint.hookCarrier()` | `KeyguardStatusBarView.updateIconsAndTextColors` | ✅ |
| `StatusBarTint.hookBattery()` | `BatteryLayersDrawable.setColors` → Proxy `BatteryColors` | ✅ 6 геттеров + 3 текстовых поля |
| `StatusBarTint.hookHeaderText()` | `TextView.setTextAppearance` → 3 стиля | ✅ |

---

## 8. Следующие шаги (по плану)

1. **Задача 02** — проверить межпроцессный канал (Vector/libxposed API 102) для доставки настроек в Launcher и SystemUI.
2. **Задача 03** — доказать транспорт на одном значении (например, `launcher.mono_icon_foreground`).
3. **Задача 04** — ввести схему настроек (`ThemeSettings.java`, `ColorResolver.java`) на базе этого каталога.