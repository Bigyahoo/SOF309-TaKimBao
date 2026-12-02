import os
import sys
import xml.etree.ElementTree as ET


def format_params(method_el: ET.Element) -> str:
    params_el = method_el.find("params")
    if params_el is None:
        return "-"
    values = []
    for p in params_el.findall("param"):
        val_el = p.find("value")
        text = (val_el.text or "").strip() if val_el is not None else ""
        values.append(text)
    return ", ".join(values) if values else "-"


def main() -> int:
    results_path = sys.argv[1] if len(sys.argv) > 1 else "target/surefire-reports/testng-results.xml"
    summary_path = os.environ.get("GITHUB_STEP_SUMMARY")
    if not summary_path:
        print("GITHUB_STEP_SUMMARY is not set; skipping summary output.", file=sys.stderr)
        return 0

    with open(summary_path, "a", encoding="utf-8") as out:
        out.write("## TestNG Selenium UI Test Report\n\n")
        if not os.path.exists(results_path):
            out.write(f"No TestNG results found at `{results_path}`.\n\n")
            return 0

        root = ET.parse(results_path).getroot()
        total = int(root.attrib.get("total", 0))
        passed = int(root.attrib.get("passed", 0))
        failed = int(root.attrib.get("failed", 0))
        skipped = int(root.attrib.get("skipped", 0))

        suite = root.find("suite")
        suite_name = suite.attrib.get("name", "TestNG Suite") if suite is not None else "TestNG Suite"
        duration_ms = int(suite.attrib.get("duration-ms", 0)) if suite is not None else 0

        commit_sha = os.environ.get("GITHUB_SHA", "")[:7]
        ref_name = os.environ.get("GITHUB_REF_NAME", "")
        meta_parts = [f"**Suite:** `{suite_name}`"]
        if ref_name:
            meta_parts.append(f"**Branch:** `{ref_name}`")
        if commit_sha:
            meta_parts.append(f"**Commit:** `{commit_sha}`")
        out.write(" | ".join(meta_parts) + "\n\n")

        out.write(
            f"**Total:** {total} | **Passed:** {passed} | **Failed:** {failed} | "
            f"**Skipped:** {skipped} | **Duration:** {duration_ms / 1000.0:.2f}s\n\n"
        )

        # Collect groups
        if suite is not None:
            groups_el = suite.find("groups")
            if groups_el is not None:
                group_names = [g.attrib.get("name", "") for g in groups_el.findall("group") if g.attrib.get("name")]
                if group_names:
                    out.write("**Groups:** " + ", ".join(f"`{g}`" for g in group_names) + "\n\n")

        rows = []
        failures = []

        for method in root.findall(".//test-method"):
            if method.attrib.get("is-config") == "true":
                continue

            name = method.attrib.get("name", "")
            desc = method.attrib.get("description", "").strip() or "-"
            status = method.attrib.get("status", "UNKNOWN")
            dur_s = int(method.attrib.get("duration-ms", 0)) / 1000.0
            params = format_params(method)

            badge = "Passed" if status == "PASS" else ("Skipped" if status == "SKIP" else "Failed")
            rows.append(f"| `{name}` | {desc} | `{params}` | {dur_s:.2f}s | {badge} |")

            if status == "FAIL":
                exc = method.find("exception")
                msg_el = exc.find("message") if exc is not None else None
                msg = (msg_el.text or "").strip().splitlines()[0] if (msg_el is not None and msg_el.text) else "Assertion/WebDriver failure"
                failures.append(f"- **{name}** (`{params}`): `{msg}`")

        if rows:
            out.write("| Test Method | Description | Parameters | Duration | Status |\n")
            out.write("|---|---|---|---:|---|\n")
            out.write("\n".join(rows) + "\n\n")

        if failures:
            out.write("### Failed Test Details\n\n")
            out.write("\n".join(failures) + "\n\n")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
