"""Static regression: no Android automatic backup or transfer of routing state."""
from pathlib import Path
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1] / "app/src/main"
ANDROID = "{http://schemas.android.com/apk/res/android}"
DOMAINS = {"root", "file", "database", "sharedpref", "external",
           "device_root", "device_file", "device_database", "device_sharedpref"}

class BackupPolicy(unittest.TestCase):
    def assert_exclusions(self, node):
        self.assertEqual({(e.get("domain"), e.get("path")) for e in node},
                         {(domain, ".") for domain in DOMAINS})
        self.assertEqual(len(node), len(DOMAINS))
        self.assertTrue(all(e.tag == "exclude" for e in node))

    def test_manifest(self):
        app = ET.parse(ROOT / "AndroidManifest.xml").getroot().find("application")
        self.assertEqual(app.get(ANDROID + "allowBackup"), "false")
        self.assertEqual(app.get(ANDROID + "fullBackupContent"), "@xml/backup_rules")
        self.assertEqual(app.get(ANDROID + "dataExtractionRules"), "@xml/data_extraction_rules")

    def test_legacy(self):
        rules = ET.parse(ROOT / "res/xml/backup_rules.xml").getroot()
        self.assertEqual(rules.tag, "full-backup-content")
        self.assert_exclusions(rules)

    def test_modern(self):
        rules = ET.parse(ROOT / "res/xml/data_extraction_rules.xml").getroot()
        self.assertEqual(rules.tag, "data-extraction-rules")
        self.assertEqual([n.tag for n in rules], ["cloud-backup", "device-transfer"])
        for node in rules:
            self.assert_exclusions(node)

if __name__ == "__main__":
    unittest.main()
