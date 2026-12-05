import subprocess
import copy
import unittest
from unittest.mock import patch

from palette_resource_snapshot import snapshot, verify_independent_change


class PaletteResourceSnapshotTest(unittest.TestCase):
    def answer(self, argv, **kwargs):
        command = argv[2:]
        if command == ["am", "get-current-user"]:
            text = "0\n"
        elif command == ["cmd", "uimode", "night"]:
            text = "Night mode: yes\n"
        elif command[:2] == ["settings", "--user"]:
            text = '{"existing":"theme"}\n'
        elif command[:3] == ["cmd", "overlay", "lookup"]:
            self.assertEqual(command[3:6], ["--user", "0", "android"])
            text = "#ff123456\n"
        else:
            self.fail(f"Unexpected device command: {command}")
        return subprocess.CompletedProcess(argv, 0, text, "")

    def test_reads_all_five_tonal_palettes_and_both_theme_roles(self):
        with patch("palette_resource_snapshot.subprocess.run", side_effect=self.answer):
            result = snapshot("/adb")
        self.assertEqual(len(result["colors"]), 71)
        self.assertEqual(result["colors"]["system_accent3_900"], "#FF123456")
        self.assertEqual(result["colors"]["system_secondary_dark"], "#FF123456")
        self.assertEqual(result["theme"], '{"existing":"theme"}')

    def pair(self, accent=2):
        with patch("palette_resource_snapshot.subprocess.run", side_effect=self.answer):
            before = snapshot("/adb")
        after = copy.deepcopy(before)
        role = ("primary", "secondary", "tertiary")[accent - 1]
        for name in (f"system_accent{accent}_500", f"system_{role}_light", f"system_{role}_dark"):
            after["colors"][name] = "#FF654321"
        return before, after

    def test_independent_change_requires_tonal_and_both_semantic_roles(self):
        for accent in (1, 2, 3):
            before, after = self.pair(accent)
            self.assertEqual(len(verify_independent_change(before, after, accent)), 3)

    def test_explicit_work_profile_snapshot_and_same_profile_comparison(self):
        def profile_answer(argv, **kwargs):
            normalized = list(argv)
            if argv[2:5] == ["cmd", "overlay", "lookup"]:
                self.assertEqual(argv[6], "11")
                normalized[6] = "0"
            elif argv[2:4] == ["settings", "--user"]:
                self.assertEqual(argv[4], "11")
            return self.answer(normalized, **kwargs)
        with patch("palette_resource_snapshot.subprocess.run", side_effect=profile_answer):
            self.assertEqual(snapshot("/adb", user=11)["user"], 11)
        before, after = self.pair()
        before["user"] = after["user"] = 11
        self.assertEqual(len(verify_independent_change(before, after, 2)), 3)

    def test_rejects_noop_and_tonal_only_changes(self):
        before, after = self.pair()
        with self.assertRaises(ValueError):
            verify_independent_change(before, before, 2)
        for name in ("system_secondary_light", "system_secondary_dark"):
            after["colors"][name] = before["colors"][name]
            with self.assertRaises(ValueError):
                verify_independent_change(before, after, 2)

    def test_rejects_changes_to_other_accents_neutrals_or_roles(self):
        for name in ("system_accent1_500", "system_accent3_100", "system_neutral2_700", "system_primary_dark"):
            before, after = self.pair()
            after["colors"][name] = "#FFABCDEF"
            with self.assertRaises(ValueError):
                verify_independent_change(before, after, 2)

    def test_rejects_incomplete_snapshots_and_changed_settings(self):
        for field, value in (("user", 11), ("theme", "{}"), ("night_mode", "Night mode: no")):
            before, after = self.pair()
            after[field] = value
            with self.assertRaises(ValueError):
                verify_independent_change(before, after, 2)
        before, after = self.pair()
        del after["colors"]["system_neutral1_0"]
        with self.assertRaises(ValueError):
            verify_independent_change(before, after, 2)

    def test_rejects_failed_command_instead_of_reporting_success(self):
        with patch("palette_resource_snapshot.subprocess.run",
                   side_effect=subprocess.CalledProcessError(1, "adb")):
            with self.assertRaises(subprocess.CalledProcessError):
                snapshot("/adb")

    def test_rejects_non_owner_user(self):
        with patch("palette_resource_snapshot.subprocess.run",
                   return_value=subprocess.CompletedProcess([], 0, "10\n", "")):
            with self.assertRaisesRegex(RuntimeError, "user 0"):
                snapshot("/adb")

    def test_rejects_unresolved_resource(self):
        def unresolved(argv, **kwargs):
            if argv[2:5] == ["cmd", "overlay", "lookup"]:
                return subprocess.CompletedProcess(argv, 0, "Error: missing resource\n", "")
            return self.answer(argv, **kwargs)
        with patch("palette_resource_snapshot.subprocess.run", side_effect=unresolved):
            with self.assertRaisesRegex(RuntimeError, "resource"):
                snapshot("/adb")

    def test_rejects_concurrent_theme_change_without_writing_anything(self):
        reads = 0

        def changed(argv, **kwargs):
            nonlocal reads
            if argv[2:4] == ["settings", "--user"]:
                reads += 1
                if reads == 2:
                    return subprocess.CompletedProcess(argv, 0, "{}\n", "")
            return self.answer(argv, **kwargs)
        with patch("palette_resource_snapshot.subprocess.run", side_effect=changed):
            with self.assertRaisesRegex(RuntimeError, "changed"):
                snapshot("/adb")


if __name__ == "__main__":
    unittest.main()
