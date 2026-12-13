package dev.astra.nothingaccenticons;

import java.util.Locale;

/**
 * Bilingual validation text for the Android-free model classes. Screens use resources; these
 * classes are host-tested without Android, so they cannot read them.
 */
final class Messages {
    private Messages() { }

    static String get(String key) {
        boolean ru = Locale.getDefault().getLanguage().equals("ru");
        return switch (key) {
            case "color_format" -> ru ? "Цвет должен иметь вид #RRGGBB" : "Colour must look like #RRGGBB";
            case "unknown_role" -> ru ? "Неизвестный цвет темы" : "Unknown theme colour";
            case "source_count" -> ru ? "Нужен один цвет или три акцента" : "Expected one colour or three accents";
            case "source_opaque" -> ru ? "Источник палитры должен быть непрозрачным" : "The palette source must be opaque";
            case "points_invalid" -> ru ? "Недопустимое значение: %1$s" : "Invalid value: %1$s";
            case "settings_too_large" -> ru ? "Файл настроек слишком большой" : "The settings file is too large";
            case "settings_version" -> ru ? "Неизвестная версия настроек" : "Unknown settings version";
            case "settings_string" -> ru ? "Ожидалась строка: %1$s" : "Expected a string: %1$s";
            case "settings_unknown" -> ru ? "Неизвестные поля настроек" : "Unknown settings fields";
            case "settings_master" -> ru ? "Неверное значение общего выключателя" : "Invalid master switch value";
            case "settings_work_badge" -> ru ? "Неверное значение значка рабочего профиля"
                    : "Invalid work profile badge value";
            case "settings_style" -> ru ? "Неизвестный Monet style" : "Unknown Monet style";
            case "shade_too_many" -> ru ? "Слишком много оттенков" : "Too many shades";
            case "shade_format" -> ru ? "Оттенок: accent1_100=#RRGGBB (accent1/2/3, neutral1/2)"
                    : "Shade: accent1_100=#RRGGBB (accent1/2/3, neutral1/2)";
            case "shade_duplicate" -> ru ? "Повторный оттенок: %1$s" : "Repeated shade: %1$s";
            case "palette_too_large" -> ru ? "Файл палитры слишком большой" : "The palette file is too large";
            case "palette_version_int" -> ru ? "Версия палитры должна быть целым числом"
                    : "The palette version must be an integer";
            case "palette_version" -> ru ? "Неизвестная версия палитры" : "Unknown palette version";
            case "palette_kind" -> ru ? "Неизвестный тип палитры" : "Unknown palette kind";
            case "palette_colors" -> ru ? "Неверное число цветов" : "Wrong number of colours";
            case "palette_hex" -> ru ? "Ожидался непрозрачный HEX #RRGGBB" : "Expected an opaque HEX #RRGGBB";
            case "palette_fields" -> ru ? "Неверные поля палитры" : "Wrong palette fields";
            case "palette_unknown" -> ru ? "Неизвестные поля палитры" : "Unknown palette fields";
            case "entry_id" -> ru ? "Неверный ID образца" : "Invalid sample id";
            case "entry_name" -> ru ? "Неверное имя образца" : "Invalid sample name";
            case "file_too_large" -> ru ? "Файл слишком большой" : "The file is too large";
            case "backup_kind" -> ru ? "Это не резервная копия Nothing Colorizer"
                    : "This is not a Nothing Colorizer backup";
            case "collection_kind" -> ru ? "Это не коллекция Nothing Colorizer"
                    : "This is not a Nothing Colorizer collection";
            case "collection_entry" -> ru ? "Неверная запись коллекции" : "Invalid collection entry";
            case "collection_duplicate" -> ru ? "Повторяющийся ID образца" : "Duplicate sample id";
            case "collection_too_large" -> ru ? "Коллекция слишком большая" : "The collection is too large";
            case "collection_format" -> ru ? "Неизвестный формат коллекции" : "Unknown collection format";
            case "collection_unconfirmed" -> ru ? "Сохранение коллекции не подтверждено"
                    : "The collection save was not confirmed";
            case "entry_missing" -> ru ? "Образец не найден" : "Sample not found";
            case "collection_fields" -> ru ? "Неверные поля коллекции" : "Wrong collection fields";
            case "collection_unknown" -> ru ? "Неизвестное поле коллекции" : "Unknown collection field";
            default -> throw new IllegalArgumentException("Unknown message key: " + key);
        };
    }

    static String get(String key, Object argument) {
        return String.format(Locale.ROOT, get(key), argument);
    }
}
