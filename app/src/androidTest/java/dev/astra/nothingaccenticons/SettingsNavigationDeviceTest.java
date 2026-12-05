package dev.astra.nothingaccenticons;

import android.app.Instrumentation;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

final class SettingsNavigationDeviceTest {
    static void run(Instrumentation instrument) throws Exception {
        MainActivity activity = (MainActivity) instrument.startActivitySync(new Intent(instrument.getTargetContext(), MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try {
            instrument.runOnMainSync(() -> {
                View root = activity.findViewById(android.R.id.content);
                for (String text : new String[]{"Элементы", "Экран блокировки", "Рабочий стол",
                        "Шторка уведомлений", "Виджеты", "Сохранить и применить"}) {
                    check(contains(root, text), "Missing section or action: " + text);
                }
                check(contains(root, "Сообщения сканера отпечатка") && contains(root, "Подсказка разблокировки"),
                        "Text-only settings are missing");
                check(contains(root, "Точки при нажатии на отпечаток"), "Missing scanning dots control");
                check(contains(root, "Кольцо отпечатка · блокировка и AOD"), "Missing ring control");
                check(contains(root, "Экранное время") && !contains(root, "Экранное время · яркость точек"),
                        "Point brightness should not be a separate widget row");
                check(!contains(root, "Главная") && !contains(root, "Общий цвет"), "Obsolete palette controls");
                var views = new java.util.ArrayList<View>();
                root.findViewsWithText(views, "Настройки", View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
                check(views.size() == 1 && views.get(0).performClick(), "Settings gear does not open");
            });
            var automation = instrument.getUiAutomation();
            automation.waitForIdle(300, 4000);
            var dialog = automation.getRootInActiveWindow();
            check(dialog != null && !dialog.findAccessibilityNodeInfosByText("Экспортировать настройки").isEmpty()
                    && !dialog.findAccessibilityNodeInfosByText("Импортировать коллекцию").isEmpty()
                    && !dialog.findAccessibilityNodeInfosByText("Сбросить настройки элементов").isEmpty(),
                    "Settings dialog is missing backup or reset actions");
        } finally { instrument.runOnMainSync(activity::finish); }
    }

    private static boolean contains(View view, String text) {
        if (view instanceof TextView label) {
            String value = label.getText().toString();
            return value.equals(text) || value.startsWith(text + "\n");
        }
        if (view instanceof ViewGroup group) for (int i = 0; i < group.getChildCount(); i++) {
            if (contains(group.getChildAt(i), text)) return true;
        }
        return false;
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
