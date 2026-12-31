#!/bin/bash
# Compares the public ABI of the library modules with the checked-in api/*.klib.api files and fails if it differs.
# With --update it writes these files instead, so the diff of a pull request shows how the API changes.
#
# api/<module>.klib.api contains the ABI for Linux x64.
# api/<module>.mingwX64.klib.api contains how the one for Windows differs: + only Windows, - only Linux.
# It exists only if they differ, so a common declaration missing on one platform is noticed.
# The declarations only macOS has are not checked, as only a macOS host can compile them.
#
# kof-glfw-interop is not checked, as its API is generated from the GLFW header.
set -euo pipefail

modules=(kof-geometry kof-glfw-wrapper kof-glfw-vulkan-wrapper kof-glfw)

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
changed_files=()

# writes the ABI of module $1, compiled for platform $2 (as in the task names), to file $3
dump_abi() {
  local module=$1 platform=$2 dump=$3
  "$kotlin" task ":$module:compile${platform}Debug"

  # skips messages of the toolchain before the dump, e.g. about its download
  "$kotlin" tool klib -- dump-abi "build/tasks/_${module}_compile${platform}Debug/$module.klib" |
    tr -d '\r' | sed -n '/^\/\/ Rendering settings/,$p' > "$dump"
  if ! grep -q '^// Library unique name' "$dump"; then
    echo "The klib tool returned no ABI of $module for $platform" >&2
    exit 1
  fi
}

# writes how the dump $2 for Windows differs from the dump $1 for Linux to file $3, which is empty if they are equal
compare_platforms() {
  local linux_dump=$1 windows_dump=$2 differences=$3
  { diff "$linux_dump" "$windows_dump" || [ $? -eq 1 ]; } | sed -n 's/^< /-/p; s/^> /+/p' > "$differences"
}

# compares the dump $2 of module $1 with the checked-in file of the same name, or replaces that file;
# an empty dump has no checked-in file
check_dump() {
  local module=$1 dump=$2
  local expected=$module/api/${dump##*/}
  if [ "$mode" = --update ]; then
    if [ -s "$dump" ]; then
      mkdir -p "$module/api"
      cp "$dump" "$expected"
    else
      rm -f "$expected"
    fi
  elif [ -f "$expected" ]; then
    diff -u "$expected" "$dump" || changed_files+=("$expected")
  elif [ -s "$dump" ]; then
    echo "$expected is missing"
    changed_files+=("$expected")
  fi
}

# every host can compile the libraries for Linux x64 and Windows
for module in "${modules[@]}"; do
  linux_dump=$dump_dir/$module.klib.api
  dump_abi "$module" LinuxX64 "$linux_dump"
  check_dump "$module" "$linux_dump"

  windows_differences=$dump_dir/$module.mingwX64.klib.api
  dump_abi "$module" MingwX64 "$windows_differences.full"
  compare_platforms "$linux_dump" "$windows_differences.full" "$windows_differences"
  check_dump "$module" "$windows_differences"
done

if [ ${#changed_files[@]} -gt 0 ]; then
  [ -z "${GITHUB_ACTIONS:-}" ] || printf '::error::'
  echo "The public ABI differs from: ${changed_files[*]}." \
    "If this is intended, run 'bash .github/scripts/check-abi.sh --update' and commit the api files."
  exit 1
fi
