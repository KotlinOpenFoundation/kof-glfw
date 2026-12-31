#!/bin/bash
# Runs the Linux x64 test binaries with kcov, writes a merged report to build/coverage
# and fails if less than minimum_coverage percent of the lines are covered.
# Kover cannot be used, as it only supports the JVM; kcov reads the debug information of the native binaries.
#
# Requires the binaries built by "./kotlin build -p linuxX64", a display and kcov (see install-kcov.sh).
set -euo pipefail

# raise it when the coverage has grown, never lower it to get a change merged
minimum_coverage=80
# the modules with tests of the Kotlin sources; kof-glfw-interop only contains generated bindings
modules=(kof-glfw-wrapper kof-glfw-vulkan-wrapper kof-glfw)

project_dir=$(cd "$(dirname "$0")/../.." && pwd)
coverage_dir=$project_dir/build/coverage
rm -rf "$coverage_dir"
mkdir -p "$coverage_dir"

include_path=$(printf '%s,' "$project_dir"/kof-*/src "$project_dir"/kof-*/src@linux)

for module in "${modules[@]}"; do
  binary=$project_dir/build/tasks/_${module}_linkLinuxX64TestDebug/${module}_test.kexe
  # run from the module directory, like kotlin test does
  (cd "$project_dir/$module" && kcov --include-path="${include_path%,}" "$coverage_dir/$module" "$binary")
done

kcov --merge "$coverage_dir/merged" "${modules[@]/#/$coverage_dir/}"

# the name of the merged report differs between the kcov versions
report_dir=$(dirname "$(find "$coverage_dir/merged" -name cobertura.xml -type f | head -n 1)")
cp "$report_dir/cobertura.xml" "$coverage_dir/cobertura.xml"

python3 - "$report_dir/coverage.json" "$minimum_coverage" <<'PYTHON'
import json
import os
import sys

report_path, minimum = sys.argv[1], float(sys.argv[2])
with open(report_path) as report_file:
    report = json.load(report_file)
covered, total = int(report["covered_lines"]), int(report["total_lines"])
# compared unrounded, so 79.99 % does not pass as 80 %
percentage = 100 * covered / total if total else 0
summary = f"Line coverage: {percentage:.2f} % ({covered} of {total} lines), minimum: {minimum:g} %"
print(summary)

if "GITHUB_STEP_SUMMARY" in os.environ:
    with open(os.environ["GITHUB_STEP_SUMMARY"], "a") as step_summary:
        files = sorted(report["files"], key=lambda file: float(file["percent_covered"]))
        incomplete = [file for file in files if int(file["covered_lines"]) < int(file["total_lines"])]
        step_summary.write(f"### Test coverage\n\n{summary}\n\n| File | Covered lines | |\n|---|---:|---:|\n")
        for file in incomplete:
            name = os.path.relpath(file["file"])
            step_summary.write(f"| {name} | {file['covered_lines']} of {file['total_lines']} | {file['percent_covered']} % |\n")

if percentage < minimum:
    prefix = "::error::" if "GITHUB_ACTIONS" in os.environ else ""
    sys.exit(f"{prefix}Line coverage {percentage:.2f} % is below the minimum of {minimum:g} %")
PYTHON
