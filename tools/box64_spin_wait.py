"""Put box64/spin-wait.c into Winlator's Box64. A tar stream goes in and comes out.

    zstd -dc box64-0.4.4.tzst | python3 -I tools/box64_spin_wait.py spin-wait.o > box64-0.4.4.tar
    zstd -dc box64-0.4.4.tzst | python3 -I tools/box64_spin_wait.py --check

What it is for: a loop that waits for another thread keeps the order of its
reads (box64/spin-wait.c says why). Box64 is open source under the MIT licence.

Why not build all of Box64: this is the very file Winlator ships, compiled on
Ubuntu for its glibc, and it has run on everybody's device. All of it stays as it
is, except

 1. the compiled code goes into the empty bytes behind Box64's own code
    (the file does not grow, nothing moves),
 2. the code segment's size in the program header takes it in,
 3. the one call of native_pass2, in FillBlock64, goes to our code, and that goes
    on to native_pass2.

THE TRAP: spin-wait.c finds things in Box64's structures by their offsets, and
those change from one Box64 to the next. So this takes only the Box64 it was
written for, byte for byte. For another one: compare the offsets in spin-wait.c
with its dynarec_arm64_private.h, run box64/freeze-test, then add its SHA-256.

--check says whether the Box64 in the archive has it, and fails if not.
"""
import hashlib
import io
import struct
import sys
import tarfile

KNOWN = {"9c1517392d5d1824cd64e8d26f7aed9fb28402b4fa23cbb24f564cf6e2608ca9": "0.4.4, Winlator 11.2"}
MEMBER = "usr/local/bin/box64"
CALLER, CALLED, OURS = "FillBlock64", "native_pass2", "spin_wait"
EXEC, REL, AARCH64 = 2, 1, 183
PT_LOAD, PF_X, SHT_SYMTAB, SHT_RELA = 1, 1, 2, 4
JUMP26, CALL26 = 282, 283


class Refused(Exception):
    pass


class Elf:
    """Just enough of a 64-bit ARM ELF file."""

    def __init__(self, data, kind):
        if data[:6] != b"\x7fELF\x02\x01" or struct.unpack_from("<HH", data, 16) != (kind, AARCH64):
            raise Refused("not the kind of ARM64 file expected here")
        self.data = data
        self.phoff, self.shoff = struct.unpack_from("<QQ", data, 32)
        self.phnum, _, self.shnum, names = struct.unpack_from("<HHHH", data, 56)
        self.sections = []
        for i in range(self.shnum):
            name, typ, _, addr, off, size, link, info = struct.unpack_from("<IIQQQQII", data, self.shoff + 64 * i)
            self.sections.append(dict(name=name, type=typ, addr=addr, off=off, size=size, link=link, info=info))
        for s in self.sections:
            s["name"] = self._text(self.sections[names]["off"] + s["name"])

    def _text(self, at):
        return bytes(self.data[at:self.data.index(0, at)]).decode("latin-1")

    def section(self, name):
        found = [s for s in self.sections if s["name"] == name]
        if len(found) != 1:
            raise Refused(f"{len(found)} sections {name}")
        return found[0]

    def symbols(self):
        """[(name, section index, value, size)], in the file's own order."""
        out = []
        for s in self.sections:
            if s["type"] != SHT_SYMTAB:
                continue
            text = self.sections[s["link"]]["off"]
            for at in range(s["off"], s["off"] + s["size"], 24):
                name, _, _, shndx, value, size = struct.unpack_from("<IBBHQQ", self.data, at)
                out.append((self._text(text + name), shndx, value, size))
        return out

    def function(self, name):
        found = [s for s in self.symbols() if s[0] == name and s[1]]
        if len(found) != 1:
            raise Refused(f"{len(found)} functions {name}")
        return found[0][2], found[0][3]

    def segments(self):
        """[(where its header is, flags, file offset, address, file size, memory size)] of what is loaded."""
        out = []
        for i in range(self.phnum):
            at = self.phoff + 56 * i
            typ, flags, off, addr, _, filesz, memsz = struct.unpack_from("<IIQQQQQ", self.data, at)
            if typ == PT_LOAD:
                out.append((at, flags, off, addr, filesz, memsz))
        return out


def branch(at, to, link):
    """The instruction at address `at` that goes to `to`: BL (link) or B."""
    away = to - at
    if away % 4 or not -(1 << 27) <= away < 1 << 27:
        raise Refused("too far for one branch")
    return struct.pack("<I", (0x94000000 if link else 0x14000000) | (away >> 2) & 0x3FFFFFF)


def linked(obj, at, box):
    """spin-wait.o's code, ready to run at address `at`, and where spin_wait is in it."""
    elf = Elf(obj, REL)
    text = elf.section(".text")
    code = bytearray(obj[text["off"]:text["off"] + text["size"]])
    symbols = elf.symbols()
    index = elf.sections.index(text)
    for s in elf.sections:
        if s["type"] != SHT_RELA or s["info"] != index:
            continue
        for r in range(s["off"], s["off"] + s["size"], 24):
            off, info, add = struct.unpack_from("<QQq", obj, r)
            name, kind = symbols[info >> 32][0], info & 0xFFFFFFFF
            if name != CALLED or kind not in (JUMP26, CALL26) or add:
                raise Refused(f"spin-wait.o needs {name}, which this cannot give it")
            code[off:off + 4] = branch(at + off, box.function(CALLED)[0], kind == CALL26)
    for s in elf.sections:
        if s["name"].startswith((".data", ".rodata", ".bss")) and s["size"]:
            raise Refused("spin-wait.o has data of its own, only code fits")
    return bytes(code), elf.function(OURS)[0]


def changed(box64, obj):
    """Box64 with spin-wait.o in it. Same size."""
    elf = Elf(box64, EXEC)
    segments = elf.segments()
    code = [s for s in segments if s[1] & PF_X]
    if len(code) != 1:
        raise Refused(f"{len(code)} code segments")
    header, _, off, addr, filesz, memsz = code[0]
    if filesz != memsz:
        raise Refused("the code segment is longer in memory than in the file")
    skip = -(addr + filesz) % 16
    at = addr + filesz + skip
    ours, entry = linked(obj, at, elf)
    end = off + filesz + skip + len(ours)
    # Free are the zeros up to the next segment, and its first page in memory is its own.
    after = [s for s in segments if s[2] > off]
    if not after or end > min(s[2] for s in after) or at + len(ours) > min(s[3] for s in after) & ~0xFFFF:
        raise Refused("no room behind the code")
    if any(box64[off + filesz:end]):
        raise Refused("the bytes behind the code are not empty")

    first, size = elf.function(CALLER)
    want = elf.function(CALLED)[0]
    calls = [a for a in range(first, first + size, 4)
             if bytes(box64[off + a - addr:off + a - addr + 4]) == branch(a, want, True)]
    if len(calls) != 1:
        raise Refused(f"{len(calls)} calls of {CALLED} in {CALLER}")

    out = bytearray(box64)
    out[off + filesz + skip:end] = ours
    struct.pack_into("<QQ", out, header + 32, filesz + skip + len(ours), memsz + skip + len(ours))
    call = off + calls[0] - addr
    out[call:call + 4] = branch(calls[0], at + entry, True)
    return bytes(out)


def has_it(box64):
    """Does this Box64 go through our code? Its FillBlock64 then calls something behind Box64's own code."""
    elf = Elf(box64, EXEC)
    _, _, off, addr, filesz, _ = next(s for s in elf.segments() if s[1] & PF_X)
    own_end = max(s["addr"] + s["size"] for s in elf.sections if addr <= s["addr"] < addr + filesz)
    first, size = elf.function(CALLER)
    targets = []
    for a in range(first, first + size, 4):
        word = struct.unpack_from("<I", box64, off + a - addr)[0]
        if word >> 26 == 0x25:                                  # BL
            away = (word & 0x3FFFFFF) - ((word & 0x2000000) << 1)
            targets.append(a + 4 * away)
    ours = [t for t in targets if own_end <= t < addr + filesz]
    return len(ours) == 1 and elf.function(CALLED)[0] not in targets


def main(argv):
    if len(argv) != 2:
        sys.exit(__doc__)
    stream = bytearray(sys.stdin.buffer.read())
    with tarfile.open(fileobj=io.BytesIO(stream)) as tar:
        found = [m for m in tar if m.isfile() and m.name.lstrip("./") == MEMBER]
    if len(found) != 1:
        raise Refused(f"{len(found)} files {MEMBER} in the archive")
    start, size = found[0].offset_data, found[0].size
    box64 = bytes(stream[start:start + size])
    if argv[1] == "--check":
        if not has_it(box64):
            raise Refused("this Box64 does not have our rule for loops that wait")
        return
    with open(argv[1], "rb") as f:
        obj = f.read()
    sha = hashlib.sha256(box64).hexdigest()
    if sha not in KNOWN:
        raise Refused(f"this Box64 is not known ({sha}): see THE TRAP in tools/box64_spin_wait.py")
    stream[start:start + size] = changed(box64, obj)
    sys.stdout.buffer.write(stream)


if __name__ == "__main__":
    try:
        main(sys.argv)
    except Refused as e:
        sys.exit(f"box64_spin_wait: {e}")
