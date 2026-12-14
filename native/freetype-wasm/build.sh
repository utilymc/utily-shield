#!/usr/bin/env bash
# Builds FreeType as WebAssembly for Utily Shield: build/freetype.wasm (wasm32-wasip1, a reactor module that exports
# the sf_* functions of shield_ft.c). Runs on Linux (GitHub Actions, see .github/workflows/freetype-wasm.yml).
#
#   WASI_SDK=/opt/wasi-sdk native/freetype-wasm/build.sh
#
# FreeType comes as the release tarball from the official download server (or its mirrors), checked against
# FREETYPE_SHA256. It is compiled file by file as FreeType's docs/INSTALL.ANY describes, with only the modules in
# config/ftmodule.h (TrueType, CFF, hinting, the smooth renderer).
set -euo pipefail

FREETYPE_VERSION="${FREETYPE_VERSION:-2.15.0}"
FREETYPE_SHA256="${FREETYPE_SHA256:-93cd47eb719c325107f2d3cf087d06299e944c3b48a40b55537302304dea1dd5}"
HERE="$(cd "$(dirname "$0")" && pwd)"
WORK="$HERE/build"
WASI_SDK="${WASI_SDK:?set WASI_SDK to the wasi-sdk directory}"
CC="$WASI_SDK/bin/clang"

rm -rf "$WORK" && mkdir -p "$WORK/obj" && cd "$WORK"

tarball="freetype-$FREETYPE_VERSION.tar.xz"
# the official download server first, then its mirror and FreeType's SourceForge page: the checksum below decides
for url in "https://download.savannah.gnu.org/releases/freetype/$tarball" \
	"https://download-mirror.savannah.gnu.org/releases/freetype/$tarball" \
	"https://downloads.sourceforge.net/project/freetype/freetype2/$FREETYPE_VERSION/$tarball"; do
	if curl -fsSL --retry 2 --max-time 120 -o "$tarball" "$url"; then break; fi
	echo "download failed: $url" >&2
	rm -f "$tarball"
done
[ -f "$tarball" ] || { echo "FreeType $FREETYPE_VERSION could not be downloaded" >&2; exit 1; }
sha="$(sha256sum "$tarball" | cut -d' ' -f1)"
echo "FreeType $FREETYPE_VERSION sha256 $sha"
if [ "$sha" != "$FREETYPE_SHA256" ]; then
	echo "checksum mismatch, expected $FREETYPE_SHA256" >&2
	exit 1
fi
tar xf "$tarball"
SRC="$WORK/freetype-$FREETYPE_VERSION"

# FreeType's smooth renderer uses setjmp/longjmp: in WebAssembly that needs the exception handling proposal (exnref),
# which Chicory runs; libsetjmp comes with wasi-sdk.
CFLAGS=(--target=wasm32-wasip1 -O2 -DFT2_BUILD_LIBRARY '-DFT_CONFIG_MODULES_H=<ftmodule.h>'
	-mllvm -wasm-enable-sjlj -mllvm -wasm-use-legacy-eh=false
	-I "$HERE/config" -I "$SRC/include")

files=(
	base/ftsystem.c base/ftinit.c base/ftdebug.c base/ftbase.c
	base/ftbbox.c base/ftbitmap.c base/ftglyph.c base/ftmm.c base/ftgasp.c base/ftsynth.c
	sfnt/sfnt.c truetype/truetype.c cff/cff.c
	psaux/psaux.c pshinter/pshinter.c psnames/psnames.c
	smooth/smooth.c autofit/autofit.c
	gzip/ftgzip.c
)
objs=()
for f in "${files[@]}"; do
	o="$WORK/obj/$(echo "$f" | tr '/' '_').o"
	"$CC" "${CFLAGS[@]}" -c "$SRC/src/$f" -o "$o"
	objs+=("$o")
done

# the module: shield_ft.c and FreeType, as a reactor (no main; the host calls _initialize once, then the sf_* functions)
"$CC" "${CFLAGS[@]}" -mexec-model=reactor \
	"$HERE/shield_ft.c" "${objs[@]}" -lsetjmp \
	-Wl,--strip-all \
	-o "$WORK/freetype.wasm"

ls -l "$WORK/freetype.wasm"
sha256sum "$WORK/freetype.wasm"
