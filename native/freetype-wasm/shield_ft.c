// Utily Shield: the small C side of FreeType in WebAssembly.
//
// FreeType is compiled to wasm32-wasip1 and runs inside the JVM (Chicory). Fonts from resource packs are parsed,
// hinted and rendered only here, in the module's own linear memory: a crafted font that makes FreeType write out of
// bounds can at worst damage this memory or make the module trap, never the game or the computer.
//
// Java talks to FreeType only through these functions, with plain numbers and pointers into the module's memory, so it
// never has to know FreeType's struct layouts. Pointers are offsets into the memory; 0 means "none" or an error.

#include <ft2build.h>
#include FT_FREETYPE_H
#include FT_FONT_FORMATS_H
#include <stdlib.h>
#include <string.h>

#define EXPORT(name) __attribute__((export_name(name)))

static FT_Library library;

// ---------------------------------------------------------------------------------------------------- memory

EXPORT("sf_alloc") void *sf_alloc(int size) { return malloc((size_t)size); }
EXPORT("sf_free") void sf_free(void *p) { free(p); }

// ---------------------------------------------------------------------------------------------------- library

// 0 when FreeType is ready
EXPORT("sf_init") int sf_init(void) {
	if (library) return 0;
	return FT_Init_FreeType(&library);
}

// FreeType's version as major * 10000 + minor * 100 + patch
EXPORT("sf_version") int sf_version(void) {
	FT_Int major = 0, minor = 0, patch = 0;
	if (library) FT_Library_Version(library, &major, &minor, &patch);
	return major * 10000 + minor * 100 + patch;
}

// ---------------------------------------------------------------------------------------------------- faces

// Opens a font from bytes that already lie in the module's memory (they must stay there while the face is open).
// Returns the face, or 0 with FreeType's error in *error.
EXPORT("sf_open") FT_Face sf_open(const unsigned char *data, int length, int index, int *error) {
	FT_Face face = NULL;
	int err = FT_New_Memory_Face(library, data, (FT_Long)length, (FT_Long)index, &face);
	if (error) *error = err;
	return err ? NULL : face;
}

EXPORT("sf_close") void sf_close(FT_Face face) {
	if (face) FT_Done_Face(face);
}

EXPORT("sf_set_pixel_sizes") int sf_set_pixel_sizes(FT_Face face, int width, int height) {
	return FT_Set_Pixel_Sizes(face, (FT_UInt)width, (FT_UInt)height);
}

// size in 26.6 fixed point at the given resolution, like FT_Set_Char_Size
EXPORT("sf_set_char_size") int sf_set_char_size(FT_Face face, int width, int height, int hres, int vres) {
	return FT_Set_Char_Size(face, width, height, (FT_UInt)hres, (FT_UInt)vres);
}

// a shift of the glyphs in 26.6 fixed point, no matrix (Minecraft only shifts)
EXPORT("sf_set_shift") void sf_set_shift(FT_Face face, int x, int y) {
	FT_Vector delta = { x, y };
	FT_Set_Transform(face, NULL, &delta);
}

// The face in numbers, written to out[0..11]: face flags, style flags, number of glyphs, units per em, ascender,
// descender, height, max advance width, and of the current size: x ppem, y ppem, ascender (26.6), descender (26.6).
EXPORT("sf_face_info") void sf_face_info(FT_Face face, int *out) {
	out[0] = (int)face->face_flags;
	out[1] = (int)face->style_flags;
	out[2] = (int)face->num_glyphs;
	out[3] = face->units_per_EM;
	out[4] = face->ascender;
	out[5] = face->descender;
	out[6] = face->height;
	out[7] = face->max_advance_width;
	if (face->size) {
		out[8] = face->size->metrics.x_ppem;
		out[9] = face->size->metrics.y_ppem;
		out[10] = (int)face->size->metrics.ascender;
		out[11] = (int)face->size->metrics.descender;
	} else {
		out[8] = out[9] = out[10] = out[11] = 0;
	}
}

// the family name as a C string in the module's memory, or 0
EXPORT("sf_family") const char *sf_family(FT_Face face) { return face->family_name; }

// "TrueType", "CFF", … as a C string, or 0
EXPORT("sf_format") const char *sf_format(FT_Face face) { return FT_Get_Font_Format(face); }

// ---------------------------------------------------------------------------------------------------- characters

// FT_Select_Charmap: 0 or FreeType's error. The encoding is FreeType's tag, e.g. FT_ENCODING_UNICODE ('unic').
EXPORT("sf_select_charmap") int sf_select_charmap(FT_Face face, int encoding) {
	return FT_Select_Charmap(face, (FT_Encoding)encoding);
}

EXPORT("sf_char_index") int sf_char_index(FT_Face face, int codepoint) {
	return (int)FT_Get_Char_Index(face, (FT_ULong)codepoint);
}

// The first character of the font's charmap; its glyph index goes to *glyph (0 when there is none).
EXPORT("sf_first_char") int sf_first_char(FT_Face face, int *glyph) {
	FT_UInt g = 0;
	FT_ULong c = FT_Get_First_Char(face, &g);
	*glyph = (int)g;
	return (int)c;
}

EXPORT("sf_next_char") int sf_next_char(FT_Face face, int codepoint, int *glyph) {
	FT_UInt g = 0;
	FT_ULong c = FT_Get_Next_Char(face, (FT_ULong)codepoint, &g);
	*glyph = (int)g;
	return (int)c;
}

// ---------------------------------------------------------------------------------------------------- glyphs

EXPORT("sf_load_glyph") int sf_load_glyph(FT_Face face, int glyph, int flags) {
	return FT_Load_Glyph(face, (FT_UInt)glyph, flags);
}

// renders the loaded glyph as 8-bit coverage (FT_RENDER_MODE_NORMAL)
EXPORT("sf_render") int sf_render(FT_Face face) {
	return FT_Render_Glyph(face->glyph, FT_RENDER_MODE_NORMAL);
}

// The loaded glyph in numbers, written to out[0..9]: advance x and y (26.6), metrics width, height, bearing x and y
// (26.6), and of its bitmap: left, top, width, rows. The pitch of the bitmap is in sf_bitmap_pitch.
EXPORT("sf_glyph_info") void sf_glyph_info(FT_Face face, int *out) {
	FT_GlyphSlot slot = face->glyph;
	out[0] = (int)slot->advance.x;
	out[1] = (int)slot->advance.y;
	out[2] = (int)slot->metrics.width;
	out[3] = (int)slot->metrics.height;
	out[4] = (int)slot->metrics.horiBearingX;
	out[5] = (int)slot->metrics.horiBearingY;
	out[6] = slot->bitmap_left;
	out[7] = slot->bitmap_top;
	out[8] = (int)slot->bitmap.width;
	out[9] = (int)slot->bitmap.rows;
}

EXPORT("sf_bitmap_pitch") int sf_bitmap_pitch(FT_Face face) { return face->glyph->bitmap.pitch; }

// the rendered bitmap's first row in the module's memory, or 0
EXPORT("sf_bitmap") unsigned char *sf_bitmap(FT_Face face) { return face->glyph->bitmap.buffer; }
