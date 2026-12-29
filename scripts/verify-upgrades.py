#!/usr/bin/env python3
"""Verify compatibility scenarios in temporary copies; preserve the vulnerable baseline."""
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[1]
LOGS = ROOT / ".verification"
REPO = Path(os.environ.get("MAVEN_REPO_LOCAL", str(ROOT / ".cache" / "m2"))).resolve()
MAVEN = os.environ.get("MAVEN", "mvn")
OLD = "new Constructor(Recipe.class)"
NEW = "new Constructor(Recipe.class, new org.yaml.snakeyaml.LoaderOptions())"
CASES = [
    ("baseline", {}, False, False),
    ("text-only", {"commons-text": "1.10.0"}, False, False),
    ("io-only", {"commons-io": "2.14.0"}, False, False),
    ("both-version-only", {"commons-text": "1.10.0", "commons-io": "2.14.0"}, False, False),
    ("yaml-version-only", {"snakeyaml": "2.0"}, False, True),
    ("all-with-code-change", {"snakeyaml": "2.0", "commons-text": "1.10.0", "commons-io": "2.14.0"}, True, False),
]


def main():
    LOGS.mkdir(exist_ok=True)
    REPO.mkdir(parents=True, exist_ok=True)
    results = []
    for name, versions, migrate, expect_failure in CASES:
        with tempfile.TemporaryDirectory(prefix="upgrade-lab-") as directory:
            project = Path(directory)
            shutil.copy2(ROOT / "pom.xml", project / "pom.xml")
            shutil.copytree(ROOT / "src", project / "src")
            if migrate:
                source = project / "src/main/java/com/example/upgradelab/RecipeService.java"
                text = source.read_text()
                if text.count(OLD) != 1:
                    raise RuntimeError("Expected one legacy constructor in baseline")
                source.write_text(text.replace(OLD, NEW))
            command = [MAVEN, "-B", "-ntp", f"-Dmaven.repo.local={REPO}"]
            command += [f"-D{key}.version={value}" for key, value in versions.items()]
            command += ["clean", "verify"]
            log = LOGS / f"{name}.log"
            print(f"Running {name} (log: {log})", flush=True)
            try:
                with log.open("w") as output:
                    result = subprocess.run(command, cwd=project, stdout=output,
                                            stderr=subprocess.STDOUT, timeout=600)
            except (OSError, subprocess.TimeoutExpired) as error:
                print(f"BLOCKED: {error}", file=sys.stderr)
                return 1
            output = log.read_text()
            if expect_failure:
                # A download error or test failure must never count as the intended break.
                passed = (result.returncode != 0 and "COMPILATION ERROR" in output
                          and "RecipeService.java" in output
                          and "org.yaml.snakeyaml.LoaderOptions" in output
                          and ("incompatible types" in output or "no suitable constructor" in output))
            else:
                passed = result.returncode == 0 and "BUILD SUCCESS" in output
            results.append((name, passed))
            print(f"{'PASS' if passed else 'FAIL'}: {name}", flush=True)
            if not passed:
                print(output[-5000:], file=sys.stderr)
                break
    summary = "\n".join(f"{'PASS' if passed else 'FAIL'} {name}" for name, passed in results) + "\n"
    (LOGS / "summary.txt").write_text(summary)
    return 0 if len(results) == len(CASES) and all(passed for _, passed in results) else 1


if __name__ == "__main__":
    sys.exit(main())
