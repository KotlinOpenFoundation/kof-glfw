#!/bin/sh
# Builds and installs kcov on Ubuntu, as neither Ubuntu nor the kcov project provides a binary package.
# Requires root, git and the build tools (build-essential, cmake).
set -eu

kcov_commit=d58aaa2e4d1e7448a138fb86504f21001d9294f6 # v44

apt-get install -y --no-install-recommends \
  binutils-dev libcurl4-openssl-dev libdw-dev libelf-dev libiberty-dev libssl-dev libzstd-dev python3 zlib1g-dev

source_dir=$(mktemp -d)
trap 'rm -rf "$source_dir"' EXIT

git -C "$source_dir" init --quiet
git -C "$source_dir" fetch --quiet --depth 1 https://github.com/SimonKagstrom/kcov.git "$kcov_commit"
git -C "$source_dir" checkout --quiet FETCH_HEAD

cmake -S "$source_dir" -B "$source_dir/build" -DCMAKE_BUILD_TYPE=Release
cmake --build "$source_dir/build" -j "$(nproc)"
cmake --install "$source_dir/build"
