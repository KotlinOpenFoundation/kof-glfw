#!/bin/bash
# Compares the public ABI of the library modules with the checked-in api/<module>.klib.api files and fails if it differs.
# With --update it writes these files instead, so the diff of a pull request shows how the API changes.
#
# kof-glfw-interop is not checked, as its API is generated from the GLFW header.
set -euo pipefail

modules=(kof-geometry kof-glfw-wrapper kof-glfw-vulkan-wrapper)

mode=${1:---check}
case $mode in
  --check | --update) ;;
  *) echo "usage: $0 [--check | --update]" >&2; exit 2 ;;
esac

cd "$(dirname "$0")/../.."
case $(uname -s) in
  MINGW* | MSYS*) kotlin=./kotlin.bat ;;
  *) kotlin=./kotlin ;;
esac

# the dump contains "§", which the JVM of the klib tool would write in the encoding of the system, e.g. on Windows
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8"

dump_dir=build/abi
mkdir -p "$dump_dir"
changed_modules=()

for module in "${modules[@]}"; do
  # the modules have the same API on all platforms; every host can compile the library for Linux x64
  "$kotlin" task ":$module:compileLinuxX64Debug"

  dump=$dump_dir/$module.klib.api
  # skips messages of the toolchain before the dump, e.g. about its download
  "$kotlin" tool klib -- dump-abi "build/tasks/_${module}_compileLinuxX64Debug/$module.klib" |
    tr -d '\r' | sed -n '/^\/\/ Rendering settings/,$p' > "$dump"
  if ! grep -q '^// Library unique name' "$dump"; then
    echo "The klib tool returned no ABI of $module" >&2
    exit 1
  fi

  expected=$module/api/$module.klib.api
  if [ "$mode" = --update ]; then
    mkdir -p "$module/api"
    cp "$dump" "$expected"
  elif [ ! -f "$expected" ]; then
    echo "$expected is missing"
    changed_modules+=("$module")
  elif ! diff -u "$expected" "$dump"; then
    changed_modules+=("$module")
  fi
done

if [ ${#changed_modules[@]} -gt 0 ]; then
  [ -z "${GITHUB_ACTIONS:-}" ] || printf '::error::'
  echo "The public ABI changed in: ${changed_modules[*]}." \
    "If this is intended, run 'bash .github/scripts/check-abi.sh --update' and commit the api files."
  exit 1
fi
