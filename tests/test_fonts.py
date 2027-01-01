"""Bundled fonts must draw Turkish themselves, without a per-letter system fallback."""
import pathlib
import struct
import unittest

FONTS = pathlib.Path(__file__).parents[1] / "app/src/main/res/font"


def glyphs(data, text):
    count = struct.unpack_from(">H", data, 4)[0]
    tables = {data[p:p + 4]: struct.unpack_from(">I", data, p + 8)[0] for p in range(12, 12 + 16 * count, 16)}
    cmap = tables[b"cmap"]
    for i in range(struct.unpack_from(">H", data, cmap + 2)[0]):
        start = cmap + struct.unpack_from(">I", data, cmap + 8 + 8 * i)[0]
        if struct.unpack_from(">H", data, start)[0] == 4:
            break
    else:
        raise ValueError("no format 4 cmap")
    n = struct.unpack_from(">H", data, start + 6)[0] // 2
    row = lambda k, kind: struct.unpack_from(f">{n}{kind}", data, start + 14 + 2 * n * k + (2 if k else 0))
    ends, starts, deltas, offsets = row(0, "H"), row(1, "H"), row(2, "h"), row(3, "H")
    found = {}
    for letter in text:
        code, gid = ord(letter), 0
        i = next(i for i, end in enumerate(ends) if end >= code)
        if starts[i] <= code:
            if offsets[i]:
                at = start + 16 + 6 * n + 2 * i + offsets[i] + 2 * (code - starts[i])
                gid = struct.unpack_from(">H", data, at)[0]
                gid = (gid + deltas[i]) & 0xFFFF if gid else 0
            else:
                gid = (code + deltas[i]) & 0xFFFF
        found[letter] = gid
    return found


class FontTest(unittest.TestCase):
    def test_turkish(self):
        files = sorted(FONTS.glob("*.ttf"))
        self.assertEqual(5, len(files))
        for path in files:
            with self.subTest(path.name):
                found = glyphs(path.read_bytes(), "ğĞşŞıIiİçÇöÖüÜâîû₺’“”…")
                self.assertNotIn(0, found.values())
                self.assertEqual(4, len({found[c] for c in "ıIiİ"}))
                self.assertEqual(0, glyphs(path.read_bytes(), "\u4e00")["\u4e00"])


if __name__ == "__main__":
    unittest.main()
