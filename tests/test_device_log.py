from pathlib import Path
import runpy
import unittest

valid = runpy.run_path(str(Path(__file__).with_name("verify-device.py")))["valid_tint_log"]

def line(pid, message):
    return f"11-10 14:49:24.238 {pid} {pid} I NothingAccentIcons: {message}\n"

class DeviceLogTest(unittest.TestCase):
    def test_text_does_not_prove_graphics_work(self):
        text = line(1234, "Foreground applied: ffd3ee83")
        self.assertFalse(valid(text, "1234", graphics=["icon_ql_weather"]))
        graphic = line(1234, "Widget graphic applied: icon_ql_weather; image tint")
        self.assertTrue(valid(text + graphic, "1234", graphics=["icon_ql_weather"]))
        self.assertFalse(valid(text + graphic, "1234", graphics=["icon_ql_weather", "lottie_view"]))
        self.assertFalse(valid(text + line(5678, "Widget graphic applied: icon_ql_weather; image tint"),
                               "1234", graphics=["icon_ql_weather"]))

    def test_current_process_tinted(self):
        self.assertTrue(valid(line(1234, "Foreground applied: ffd3ee83"), "1234"))

    def test_old_process_does_not_prove_current_process_works(self):
        log = line(1234, "Foreground applied: ffd3ee83") + line(5678, "Hook installed")
        self.assertFalse(valid(log, "5678"))

    def test_error_or_crash_cannot_pass(self):
        for error in ["Tint unavailable", "Process: com.nothing.launcher, PID: 1234"]:
            self.assertFalse(valid(line(1234, "Foreground applied: ffd3ee83")
                                   + line(1234, error), "1234"))

    def test_widget_error_cannot_pass_even_after_a_successful_tint(self):
        success = line(1234, "Foreground applied: ffd3ee83")
        success += line(1234, "Widget graphic applied: lv_news; cached line paint")
        error = "Widget view tint skipped"
        self.assertFalse(valid(success + line(1234, error), "1234", graphics=["lv_news"]))
        self.assertTrue(valid(success + line(5678, error), "1234", graphics=["lv_news"]))

    def test_wrong_or_missing_pid_cannot_pass(self):
        self.assertFalse(valid(line(1234, "Foreground applied: ffd3ee83"), ""))
        self.assertFalse(valid(line(1234, "Foreground applied: ffd3ee83"), "234"))

    def test_icons_alone_do_not_prove_widgets_work(self):
        icons = line(1234, "Foreground applied: ffd3ee83")
        self.assertFalse(valid(icons, "1234", require_widgets=True))
        self.assertTrue(valid(icons + line(1234, "Widget foreground applied: ffd3ee83"),
                              "1234", require_widgets=True))

    def test_date_alone_does_not_prove_clocks_work(self):
        date = line(1234, "Foreground applied: ffd3ee83") + line(1234, "Widget foreground applied: date")
        self.assertFalse(valid(date, "1234", require_widgets=True, require_clock=True))
        entering_draw = line(1234, "Widget literal text applied: com.nothing.cardwidget.NTTextClock")
        self.assertFalse(valid(date + entering_draw, "1234", require_clock=True))
        clock = line(1234, "Widget paint applied: com.nothing.cardwidget.NTTextClock")
        self.assertTrue(valid(date + clock, "1234", require_widgets=True, require_clock=True))
