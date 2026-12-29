#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/wasm"
for mode in scalar simd relaxed; do
  case $mode in
    scalar) features="-simd128,-relaxed-simd"; suffix="-scalar";;
    simd) features="+simd128"; suffix="";;
    relaxed) features="+simd128,+relaxed-simd"; suffix="-relaxed";;
  esac
  for mt in "" -mt; do
    target="target/$mode$mt"
    flags="-C target-feature=$features"
    args=()
    if [[ -n "$mt" ]]; then
      args=(+nightly build -Z build-std=std,panic_abort)
      flags+=",+atomics,+bulk-memory,+mutable-globals -C link-arg=--shared-memory -C link-arg=--import-memory"
      flags+=" -C link-arg=--initial-memory=67108864 -C link-arg=--max-memory=1073741824"
      for e in __wasm_init_tls __tls_size __tls_align __stack_pointer; do flags+=" -C link-arg=--export=$e"; done
    else
      args=(build)
    fi
    RUSTFLAGS="$flags" cargo "${args[@]}" --locked --release --target wasm32-unknown-unknown --target-dir "$target"
    cp "$target/wasm32-unknown-unknown/release/tinytranslate_web.wasm" "../tinytranslate$mt$suffix.wasm"
  done
done
