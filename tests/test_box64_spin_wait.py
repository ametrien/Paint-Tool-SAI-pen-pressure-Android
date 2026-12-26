"""Tests for tools/box64_spin_wait.py: our rule gets into Box64 at one place,
nothing else of the file changes, and any other Box64 is refused.

    python3 -I tests/test_box64_spin_wait.py

Run by ./build.sh with the other tests that need no Winlator. The files are
small stand-ins built here: a "Box64" with FillBlock64 and native_pass2, and a
"spin-wait.o" with one jump to native_pass2. The real ones go through the
same tool in build.sh, and --check looks at what goes into the APK.
"""
import contextlib
import hashlib
import importlib.util
import io
import os
import struct
import subprocess
import sys
import tarfile
import tempfile
import types
import unittest

sys.dont_write_bytecode = True                  # no __pycache__ in tools/
HERE = os.path.dirname(os.path.abspath(__file__))
TOOL = os.path.join(HERE, "..", "tools", "box64_spin_wait.py")
spec = importlib.util.spec_from_file_location("box64_spin_wait", TOOL)
tool = importlib.util.module_from_spec(spec)
spec.loader.exec_module(tool)

BASE = 0x34800000
TEXT = 0x200                                    # where the code starts, in the file and behind BASE
NOP, RET, MOV = 0xD503201F, 0xD65F03C0, 0x52800020
CODE_END = 0x301                                # an odd end, so the new code has to be aligned


def words(*w):
    return struct.pack(f"<{len(w)}I", *w)


def elf(kind, sections, symbols, segments=()):
    """sections: [(name, type, addr, offset or None, bytes, info)]. .symtab, .strtab and .shstrtab are added;
    symbols: [(name, section index, value, size)]."""
    names, strings = b"\0", b"\0"
    table = b"\0" * 24
    for name, shndx, value, size in symbols:
        table += struct.pack("<IBBHQQ", len(strings), 0x12, 0, shndx, value, size)
        strings += name.encode() + b"\0"
    all_ = [("", 0, 0, 0, b"", 0)] + list(sections) + [(".symtab", 2, 0, None, table, 0), (".strtab", 3, 0, None, strings, 0)]
    for name in [s[0] for s in all_] + [".shstrtab"]:
        names += name.encode() + b"\0"
    all_.append((".shstrtab", 3, 0, None, names, 0))
    out = bytearray(0x2000)
    end = 0x2000
    heads = b""
    at = 1
    for name, typ, addr, off, data, info in all_:
        if off is None:
            off, end = end, end + len(data)
            out.extend(b"\0" * (end - len(out)))
        if typ != 8:
            out[off:off + len(data)] = data
        link = len(all_) - 2 if typ == 2 else len(all_) - 3 if typ == 4 else 0
        heads += struct.pack("<IIQQQQIIQQ", at if name else 0, typ, 0, addr, off, len(data), link, info, 0, 0)
        at += len(name) + 1 if name else 0
    names_fixed = b"\0" + b"".join(s[0].encode() + b"\0" for s in all_ if s[0])
    shoff = len(out)
    out += heads
    off = struct.unpack_from("<Q", out, shoff + 64 * (len(all_) - 1) + 24)[0]
    out[off:off + len(names_fixed)] = names_fixed
    out[:64] = struct.pack("<16sHHIQQQIHHHHHH", b"\x7fELF\x02\x01\x01", kind, 183, 1, 0, 64 if segments else 0, shoff, 0,
                           64, 56, len(segments), 64, len(all_), len(all_) - 1)
    for i, (typ, flags, o, addr, size, mem) in enumerate(segments):
        struct.pack_into("<IIQQQQQQ", out, 64 + 56 * i, typ, flags, o, addr, addr, size, mem, 0x10000)
    return bytes(out)


def bl(at, to):
    return struct.unpack("<I", tool.branch(at, to, True))[0]


PASS2, FILL = BASE + TEXT, BASE + TEXT + 0x10


def box64(calls=1, behind=b"", next_file=0x1000, next_addr=BASE + 0x11000, segments=None):
    """native_pass2 at PASS2, FillBlock64 at FILL: something, `calls` calls of native_pass2, the end."""
    code = words(NOP, NOP, NOP, RET, NOP, bl(FILL + 4, PASS2 + 8))
    for i in range(calls):
        code += words(bl(FILL + 8 + 4 * i, PASS2))
    fill = 8 + 4 * calls + 4
    code += words(RET)
    data = elf(2, [(".text", 1, BASE + TEXT, TEXT, code, 0), (".data", 1, next_addr, next_file, b"data", 0)],
               [("native_pass2", 1, PASS2, 16), ("FillBlock64", 1, FILL, fill), ("something_else", 1, PASS2 + 8, 4)],
               segments or [(1, 5, 0, BASE, CODE_END, CODE_END), (1, 6, next_file, next_addr, 4, 0x100)])
    out = bytearray(data)
    out[CODE_END:CODE_END + len(behind)] = behind
    return bytes(out)


def obj(needs="native_pass2", kind=282, extra=(), add=0):
    """spin_wait starts at the second word, the last word is the jump to native_pass2."""
    rela = struct.pack("<QQq", 8, 2 << 32 | kind, add)
    return elf(1, [(".text", 1, 0, None, words(NOP, MOV, 0x14000000), 0), (".rela.text", 4, 0, None, rela, 1), *extra],
               [("spin_wait", 1, 4, 8), (needs, 0, 0, 0)])


AT = BASE + 0x310                               # the first 16-byte step behind CODE_END


def archive(data, name="./usr/local/bin/box64"):
    out = io.BytesIO()
    with tarfile.open(fileobj=out, mode="w") as tar:
        for n, d in (("./usr/local/bin/other", b"before"), (name, data), ("./usr/after", b"after")):
            info = tarfile.TarInfo(n)
            info.size, info.mode, info.mtime = len(d), 0o755, 1234567890
            tar.addfile(info, io.BytesIO(d))
    return out.getvalue()


class Stream(io.StringIO):
    def __init__(self, data=b""):
        super().__init__()
        self.buffer = io.BytesIO(data)


def through(stream, arg):
    """main() as build.sh runs it, but in this process: the stand-in's hash can be made known."""
    out, was = Stream(), sys.stdin
    sys.stdin = types.SimpleNamespace(buffer=io.BytesIO(stream))
    try:
        with contextlib.redirect_stdout(out):
            tool.main(["tool", arg])
    finally:
        sys.stdin = was
    return out.buffer.getvalue()


class Changed(unittest.TestCase):
    def test_only_three_places_change(self):
        old = box64()
        new = tool.changed(old, obj())
        self.assertEqual(len(old), len(new))
        differ = [i for i in range(len(old)) if old[i] != new[i]]
        call = TEXT + 0x10 + 8
        allowed = set(range(64 + 32, 64 + 48)) | set(range(call, call + 4)) | set(range(AT - BASE, AT - BASE + 12))
        self.assertLessEqual(set(differ), allowed)

    def test_the_call_goes_to_our_code_and_that_goes_on(self):
        new = tool.changed(box64(), obj())
        call = FILL + 8
        self.assertEqual(new[call - BASE:call - BASE + 4], tool.branch(call, AT + 4, True))     # spin_wait is its second word
        ours = AT - BASE
        self.assertEqual(new[ours:ours + 12], words(NOP, MOV) + tool.branch(AT + 8, PASS2, False))

    def test_the_other_call_stays(self):
        new = tool.changed(box64(), obj())
        self.assertEqual(new[FILL + 4 - BASE:FILL + 8 - BASE], words(bl(FILL + 4, PASS2 + 8)))

    def test_the_segment_takes_the_code_in(self):
        new = tool.changed(box64(), obj())
        typ, flags, off, addr, _, filesz, memsz = struct.unpack_from("<IIQQQQQ", new, 64)
        self.assertEqual((typ, flags, off, addr), (1, 5, 0, BASE))
        self.assertEqual((filesz, memsz), (AT - BASE + 12, AT - BASE + 12))

    def test_it_goes_in_once(self):
        with self.assertRaisesRegex(tool.Refused, "0 calls of native_pass2"):
            tool.changed(tool.changed(box64(), obj()), obj())

    def test_no_place_or_more_than_one(self):
        for n in (0, 2):
            with self.assertRaisesRegex(tool.Refused, f"{n} calls of native_pass2"):
                tool.changed(box64(calls=n), obj())

    def test_bytes_in_the_way(self):
        with self.assertRaisesRegex(tool.Refused, "not empty"):
            tool.changed(box64(behind=b"\0" * 20 + b"\1"), obj())
        tool.changed(box64(behind=b"\0" * 27 + b"\1"), obj())       # the first byte behind ours: not our business

    def test_no_room(self):
        for args in (dict(next_file=0x318), dict(next_addr=BASE + 0x300)):
            with self.assertRaisesRegex(tool.Refused, "no room"):
                tool.changed(box64(**args), obj())

    def test_segments_it_does_not_understand(self):
        data = (1, 6, 0x1000, BASE + 0x11000, 4, 0x100)
        for segments, why in (([(1, 5, 0, BASE, CODE_END, CODE_END), (1, 5, 0x1000, BASE + 0x11000, 4, 4)], "2 code segments"),
                              ([(1, 4, 0, BASE, CODE_END, CODE_END), data], "0 code segments"),
                              ([(1, 5, 0, BASE, CODE_END, CODE_END + 8), data], "longer in memory"),
                              ([(1, 5, 0, BASE, CODE_END, CODE_END)], "no room")):
            with self.assertRaisesRegex(tool.Refused, why):
                tool.changed(box64(segments=segments), obj())

    def test_an_object_that_needs_more_than_that_jump(self):
        for o, why in ((obj(needs="memcpy"), "needs memcpy"), (obj(kind=275), "needs native_pass2"), (obj(add=4), "needs native_pass2"),
                       (obj(extra=[(".rodata", 1, 0, None, b"x", 0)]), "data of its own"),
                       (obj(extra=[(".data.rel", 1, 0, None, b"x", 0)]), "data of its own")):
            with self.assertRaisesRegex(tool.Refused, why):
                tool.changed(box64(), o)

    def test_the_wrong_kind_of_file(self):
        for a, b in ((obj(), obj()), (box64(), box64()), (b"MZ" + b"\0" * 100, obj())):
            with self.assertRaisesRegex(tool.Refused, "not the kind"):
                tool.changed(a, b)

    def test_branch(self):
        self.assertEqual(tool.branch(0x1000, 0x1008, True), words(0x94000002))
        self.assertEqual(tool.branch(0x1008, 0x1000, False), words(0x17FFFFFE))
        for to in (0x1002, 0x1000 + (1 << 27), 0x1000 - (1 << 27) - 4):
            with self.assertRaisesRegex(tool.Refused, "too far"):
                tool.branch(0x1000, to, True)


class Archive(unittest.TestCase):
    def setUp(self):
        with tempfile.NamedTemporaryFile(delete=False) as f:
            f.write(obj())
        self.obj = f.name
        self.addCleanup(os.unlink, f.name)
        sha = hashlib.sha256(box64()).hexdigest()
        tool.KNOWN[sha] = "the stand-in"
        self.addCleanup(tool.KNOWN.pop, sha)

    def test_everything_else_in_the_archive_stays(self):
        old = archive(box64())
        new = through(old, self.obj)
        self.assertEqual(new, old.replace(box64(), tool.changed(box64(), obj())))
        with tarfile.open(fileobj=io.BytesIO(new)) as tar:
            self.assertEqual([m.name for m in tar], ["./usr/local/bin/other", "./usr/local/bin/box64", "./usr/after"])

    def test_check(self):
        old = archive(box64())
        with self.assertRaisesRegex(tool.Refused, "does not have our rule"):
            through(old, "--check")
        self.assertEqual(through(through(old, self.obj), "--check"), b"")

    def test_no_box64_in_it(self):
        with self.assertRaisesRegex(tool.Refused, "0 files"):
            through(archive(box64(), "./usr/bin/box64"), self.obj)

    def test_another_box64_is_refused_and_nothing_comes_out(self):
        other = bytearray(box64())
        other[-1] ^= 1
        r = subprocess.run([sys.executable, "-I", TOOL, self.obj], input=archive(bytes(other)), capture_output=True)
        self.assertEqual((r.returncode, r.stdout), (1, b""))
        self.assertIn(b"this Box64 is not known", r.stderr)


if __name__ == "__main__":
    unittest.main()
