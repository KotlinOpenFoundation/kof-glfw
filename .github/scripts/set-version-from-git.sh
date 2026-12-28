#!/bin/sh
# Sets settings.publishing.version of the given module.yaml or module template from the git tags (vX.Y.Z) and prints it,
# as Kotlin Toolchain only supports a fixed version string:
#   - commit with tag vX.Y.Z (clean checkout)  -> X.Y.Z
#   - commits after the latest tag              -> X.Y.(Z+1)-dev
#   - uncommitted changes                       -> X.Y.(Z+1)-local
#   - no tag yet                                -> 0.0.0, 0.0.0-dev or 0.0.0-local
# Requires the full git history (actions/checkout with fetch-depth: 0).
set -eu

module_file=${1:?usage: $0 <module.yaml or module template>}

if tag=$(git describe --tags --abbrev=0 --match 'v[0-9]*.[0-9]*.[0-9]*' 2>/dev/null); then
  base=${tag#v}
  distance=$(git rev-list --count "$tag"..HEAD)
  next=$(echo "$base" | awk -F. '{ printf "%d.%d.%d", $1, $2, $3 + 1 }')
else
  base=0.0.0
  distance=$(git rev-list --count HEAD)
  next=$base
fi

if [ -n "$(git status --porcelain --untracked-files=no)" ]; then
  version="$next-local"
elif [ "$distance" -gt 0 ]; then
  version="$next-dev"
else
  version=$base
fi

# replace the first "version:" inside the "publishing:" block of settings
awk -v version="$version" '
  /^  publishing:/ { in_publishing = 1; print; next }
  in_publishing && /^  [^ ]/ { in_publishing = 0 }
  in_publishing && !done && /^    version:/ { print "    version: " version; done = 1; next }
  { print }
  END { if (!done) exit 1 }
' "$module_file" > "$module_file.tmp"
mv "$module_file.tmp" "$module_file"

echo "$version"
