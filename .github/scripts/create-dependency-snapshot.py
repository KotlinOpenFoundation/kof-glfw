"""Converts the output of "./kotlin show dependencies" (stdin) to a snapshot for the GitHub dependency graph (stdout).

GitHub cannot read the module files of Kotlin Toolchain, so without a snapshot it neither knows the dependencies
nor raises Dependabot alerts for them.
https://docs.github.com/en/rest/dependency-graph/dependency-submission

Fails on lines it does not know, as an incomplete snapshot would silently close the alerts of the missing dependencies.
"""
import json
import os
import re
import sys
from datetime import datetime, timezone
from pathlib import Path

GLFW_MODULE = "kof-glfw-interop"

MODULE_HEADER = re.compile(r"Dependencies of module (?P<module>\S+):$")
# "├─── Module kof-geometry" or a property of the listed module such as "│ - scope = RUNTIME"
IGNORED_LINE = re.compile(r"\W*$|\W*Module \S+|\W* - ")
# "├─── group:artifact:version", for a direct dependency with the prefix "module:fragment:",
# optionally followed by " -> resolved version" and by a remark such as ", implicit" or " (*)"
DEPENDENCY = re.compile(
    r"\W*(?:(?P<module>[\w.-]+):(?P<fragment>[\w.-]+):)?"
    r"(?P<group>[\w.-]+):(?P<artifact>[\w.-]+):(?P<requested>[\w.+-]+)(?: -> (?P<resolved>[\w.+-]+))?(?:,.*| \(.*)?$"
)


def parse_dependencies(lines):
    """Returns the relationship ("direct" or "indirect") by package URL for each module."""
    modules = {}
    current_module = None
    for line in map(str.rstrip, lines):
        if header := MODULE_HEADER.match(line):
            current_module = header["module"]
            modules[current_module] = {}
            continue
        # messages of the toolchain, e.g. about its download
        if current_module is None:
            continue
        if dependency := DEPENDENCY.match(line):
            version = dependency["resolved"] or dependency["requested"]
            package_url = f"pkg:maven/{dependency['group']}/{dependency['artifact']}@{version}"
            if dependency["module"] == current_module:
                modules[current_module][package_url] = "direct"
            else:
                modules[current_module].setdefault(package_url, "indirect")
        elif not IGNORED_LINE.match(line):
            sys.exit(f"Unknown line in the dependencies of {current_module}: {line}")

    empty_modules = [module for module, dependencies in modules.items() if not dependencies]
    if not modules or empty_modules:
        sys.exit(f"No dependencies found, modules without dependencies: {empty_modules}")
    return modules


def glfw_package_url():
    """GLFW is embedded in the klibs, so it is not in the dependencies of Kotlin Toolchain."""
    module_file = Path(GLFW_MODULE, "module.yaml")
    version = re.search(r'^  glfw-natives:\n(?:    .*\n)*?    version: "(.+)"', module_file.read_text(), re.MULTILINE)
    if not version:
        sys.exit(f"No GLFW version found in {module_file}")
    return f"pkg:github/glfw/glfw@{version[1]}"


def create_manifest(module, dependencies):
    module_file = f"{module}/module.yaml"
    return {
        "name": module_file,
        "file": {"source_location": module_file},
        "resolved": {
            package_url: {"package_url": package_url, "relationship": relationship, "scope": "runtime"}
            for package_url, relationship in sorted(dependencies.items())
        },
    }


def main():
    # the toolchain writes "?" instead of the box characters if the locale does not support them
    sys.stdin.reconfigure(encoding="utf-8", errors="replace")
    modules = parse_dependencies(sys.stdin)
    if GLFW_MODULE not in modules:
        sys.exit(f"The dependencies of {GLFW_MODULE} are missing")
    modules[GLFW_MODULE][glfw_package_url()] = "direct"

    repository_url = f"{os.environ['GITHUB_SERVER_URL']}/{os.environ['GITHUB_REPOSITORY']}"
    snapshot = {
        "version": 0,
        "sha": os.environ["GITHUB_SHA"],
        "ref": os.environ["GITHUB_REF"],
        # a snapshot replaces the previous one with the same correlator and detector name:
        # after renaming one of them, submit an empty snapshot with the old names, or the old dependencies stay forever
        "job": {"id": os.environ["GITHUB_RUN_ID"], "correlator": "kotlin-toolchain-dependencies"},
        "detector": {"name": "kof-dependency-snapshot", "version": "1", "url": repository_url},
        "scanned": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "manifests": {
            f"{module}/module.yaml": create_manifest(module, dependencies) for module, dependencies in modules.items()
        },
    }
    json.dump(snapshot, sys.stdout, indent=2)


if __name__ == "__main__":
    main()
