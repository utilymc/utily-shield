#!/usr/bin/env bash
# Builds FreeType as WebAssembly for Utily Shield: build/freetype.wasm (wasm32-wasip1, a reactor module that exports
# the sf_* functions of shield_ft.c). Runs on Linux (GitHub Actions, see .github/workflows/freetype-wasm.yml).
#
#   WASI_SDK=/opt/wasi-sdk native/freetype-wasm/build.sh
#
# FreeType comes as the release tarball from the official download server; its SHA-256 is checked when FREETYPE_SHA256
# is set and printed in any case.
set -euo pipefail

FREETYPE_VERSION="${FREETYPE_VERSION:-2.15.0}"
HERE="$(cd "$(dirname "$0")" && pwd)"
WORK="$HERE/build"
WASI_SDK="${WASI_SDK:?set WASI_SDK to the wasi-sdk directory}"
CC="$WASI_SDK/bin/clang"

rm -rf "$WORK" && mkdir -p "$WORK" && cd "$WORK"

tarball="freetype-$FREETYPE_VERSION.tar.xz"
curl -fsSL -o "$tarball" "https://download.savannah.gnu.org/releases/freetype/$tarball"
sha="$(sha256sum "$tarball" | cut -d' ' -f1)"
echo "FreeType $FREETYPE_VERSION sha256 $sha"
if [ -n "${FREETYPE_SHA256:-}" ] && [ "$sha" != "$FREETYPE_SHA256" ]; then
	echo "checksum mismatch, expected $FREETYPE_SHA256" >&2
	exit 1
fi
tar xf "$tarball"
SRC="$WORK/freetype-$FREETYPE_VERSION"

# FreeType as a static library for WASI: no zlib, bzip2, png, brotli or HarfBuzz from outside
cmake -S "$SRC" -B "$WORK/ft" -G Ninja \
	-DCMAKE_TOOLCHAIN_FILE="$WASI_SDK/share/cmake/wasi-sdk.cmake" \
	-DWASI_SDK_PREFIX="$WASI_SDK" \
	-DCMAKE_BUILD_TYPE=Release \
	-DCMAKE_C_FLAGS="-O2" \
	-DBUILD_SHARED_LIBS=OFF \
	-DFT_DISABLE_ZLIB=ON -DFT_DISABLE_BZIP2=ON -DFT_DISABLE_PNG=ON \
	-DFT_DISABLE_HARFBUZZ=ON -DFT_DISABLE_BROTLI=ON
cmake --build "$WORK/ft"

# the module: shield_ft.c and FreeType, as a reactor (no main; the host calls _initialize once, then the sf_* functions)
"$CC" --target=wasm32-wasip1 -O2 -mexec-model=reactor \
	-I "$SRC/include" \
	"$HERE/shield_ft.c" "$WORK/ft/libfreetype.a" \
	-Wl,--strip-all \
	-o "$WORK/freetype.wasm"

ls -l "$WORK/freetype.wasm"
sha256sum "$WORK/freetype.wasm"
