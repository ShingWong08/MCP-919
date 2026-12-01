"""
The synthetic access$ methods of a jar, listed so reobfuscation can match those javac wrote
against those in the vanilla jar. MCInjector 3.4 logged them; 3.8 no longer does.
"""

import struct
import zipfile
from pathlib import Path

from mcp.settings import IGNORED_PACKAGES

ACCESSOR_PREFIX = "access$"
# The instructions an access$ method is told apart by: what it reads, writes or calls.
MEMBER_OPCODES = {
    0xB2: "GETSTATIC", 0xB3: "PUTSTATIC", 0xB4: "GETFIELD", 0xB5: "PUTFIELD",
    0xB6: "INVOKEVIRTUAL", 0xB7: "INVOKESPECIAL", 0xB8: "INVOKESTATIC",
    0xB9: "INVOKEINTERFACE",
}
# Bytes after the tag of each fixed-size constant pool entry (JVM spec 4.4).
CONSTANT_SIZES = {
    3: 4, 4: 4, 5: 8, 6: 8, 7: 2, 8: 2, 9: 4, 10: 4, 11: 4, 12: 4, 15: 3, 16: 2, 17: 4,
    18: 4, 19: 2, 20: 2,
}
# Instructions longer than one byte, opcode included (JVM spec 6.5); the switches
# (0xAA, 0xAB) and wide (0xC4) vary and are measured in instructionLength.
TWO_BYTES = (0x10, 0x12, 0xA9, 0xBC, *range(0x15, 0x1A), *range(0x36, 0x3B))
THREE_BYTES = (
    0x11, 0x13, 0x14, 0x84, 0xBB, 0xBD, 0xC0, 0xC1, 0xC6, 0xC7,
    *range(0x99, 0xA9), *range(0xB2, 0xB9),
)
FIVE_BYTES = (0xB9, 0xBA, 0xC8, 0xC9)
INSTRUCTION_LENGTHS = {
    **dict.fromkeys(TWO_BYTES, 2), **dict.fromkeys(THREE_BYTES, 3), 0xC5: 4,
    **dict.fromkeys(FIVE_BYTES, 5),
}


def writeAccessors(
    jarPath: Path,
    listFile: Path,
) -> None:
    """
    Write one line per access$ method of a jar: "Access: owner/name(desc) [ops]". The
    libraries bundled in the vanilla jars are left out, as MCInjector 3.4 left them out.
    Lines keep the jar's class and method order, as MCInjector 3.4 logged them: when two
    access$ methods do the same thing, srg.writeReobfSrg pairs them in this order.

    Parameters:
        Mandatory:
            - jarPath (Path): The classes, e.g. temp/client_rg.jar.
            - listFile (Path): The list to write, e.g. temp/client_meta.log.
    Example:
        "Access: net/minecraft/client/Minecraft/access$000(Lnet/minecraft/client/Minecraft;)
        Ljava/lang/String; [GETFIELD net/minecraft/client/Minecraft/field_110447_Z
        Ljava/lang/String;]"
    """

    lines = []
    with zipfile.ZipFile(jarPath) as jar:
        for eachName in jar.namelist():
            if not eachName.endswith(".class") or eachName.startswith(IGNORED_PACKAGES):
                continue
            data = jar.read(eachName)
            if ACCESSOR_PREFIX.encode() in data:
                lines += classAccessors(data)

    listFile.write_text("".join(f"Access: {eachLine}\n" for eachLine in lines),
                        encoding = "utf-8")


def classAccessors(data: bytes) -> list[str]:
    """
    The access$ methods of one class file, each as "owner/name(desc) [ops]".

    Parameters:
        Mandatory:
            - data (bytes): The class file.
    Returns:
        list[str]: One entry per access$ method, [] when it has none.
    """

    utf8, references, offset = readConstants(data)
    thisClass = utf8[references[struct.unpack_from(">H", data, offset + 2)[0]][0]]
    interfaceCount = struct.unpack_from(">H", data, offset + 6)[0]
    offset += 8 + 2 * interfaceCount
    offset = skipMembers(data, offset)

    accessors = []
    methodCount = struct.unpack_from(">H", data, offset)[0]
    offset += 2
    for _ in range(methodCount):
        nameIndex, descIndex, attributeCount = struct.unpack_from(">HHH", data, offset + 2)
        offset += 8
        for _ in range(attributeCount):
            attributeName, length = struct.unpack_from(">HI", data, offset)
            isCode = utf8.get(attributeName) == "Code"
            if isCode and utf8[nameIndex].startswith(ACCESSOR_PREFIX):
                codeLength = struct.unpack_from(">I", data, offset + 10)[0]
                code = data[offset + 14:offset + 14 + codeLength]
                ops = ", ".join(memberInstructions(code, utf8, references))
                accessors.append(f"{thisClass}/{utf8[nameIndex]}{utf8[descIndex]} [{ops}]")
            offset += 6 + length

    return accessors


def readConstants(data: bytes) -> tuple[dict[int, str], dict[int, tuple[int, ...]], int]:
    """
    Read a class file's constant pool.

    Parameters:
        Mandatory:
            - data (bytes): The class file.
    Returns:
        tuple: The UTF-8 entries by index; the class, name-and-type and member reference
        entries by index, as the indexes they point to; the offset just after the pool.
    """

    utf8, references = {}, {}
    count = struct.unpack_from(">H", data, 8)[0]
    offset, index = 10, 1
    while index < count:
        tag = data[offset]
        if tag == 1:
            length = struct.unpack_from(">H", data, offset + 1)[0]
            utf8[index] = data[offset + 3:offset + 3 + length].decode("utf-8", "replace")
            offset += 3 + length
        else:
            if tag == 7:
                references[index] = struct.unpack_from(">H", data, offset + 1)
            elif tag in (9, 10, 11, 12):
                references[index] = struct.unpack_from(">HH", data, offset + 1)
            offset += 1 + CONSTANT_SIZES[tag]
            # Long and double entries take two slots.
            index += tag in (5, 6)
        index += 1

    return utf8, references, offset


def skipMembers(data: bytes, offset: int) -> int:
    """
    Skip the fields of a class file.

    Parameters:
        Mandatory:
            - data (bytes): The class file.
            - offset (int): Where the field count is.
    Returns:
        int: Where the method count is.
    """

    fieldCount = struct.unpack_from(">H", data, offset)[0]
    offset += 2
    for _ in range(fieldCount):
        attributeCount = struct.unpack_from(">H", data, offset + 6)[0]
        offset += 8
        for _ in range(attributeCount):
            offset += 6 + struct.unpack_from(">I", data, offset + 2)[0]

    return offset


def memberInstructions(
    code: bytes,
    utf8: dict[int, str],
    references: dict[int, tuple[int, ...]],
) -> list[str]:
    """
    The field and method instructions of a method body, as MCInjector 3.4 listed them.

    Parameters:
        Mandatory:
            - code (bytes): The Code attribute's bytecode.
            - utf8 (dict[int, str]): From readConstants.
            - references (dict[int, tuple[int, ...]]): From readConstants.
    Returns:
        list[str]: e.g. ["GETFIELD net/minecraft/util/BlockPos/field_1_a I"].
    """

    instructions = []
    position = 0
    while position < len(code):
        opcode = code[position]
        if opcode in MEMBER_OPCODES:
            memberIndex = struct.unpack_from(">H", code, position + 1)[0]
            classIndex, nameAndType = references[memberIndex]
            nameIndex, descIndex = references[nameAndType]
            owner = utf8[references[classIndex][0]]
            instructions.append(f"{MEMBER_OPCODES[opcode]} {owner}/{utf8[nameIndex]} "
                                f"{utf8[descIndex]}")
        position += instructionLength(code, position)

    return instructions


def instructionLength(code: bytes, position: int) -> int:
    """
    The length of the instruction at position, switches and wide included.

    Parameters:
        Mandatory:
            - code (bytes): The bytecode.
            - position (int): Where the instruction starts.
    Returns:
        int: Its length in bytes.
    """

    opcode = code[position]
    if opcode == 0xC4:
        return 6 if code[position + 1] == 0x84 else 4
    if opcode not in (0xAA, 0xAB):
        return INSTRUCTION_LENGTHS.get(opcode, 1)

    # Switch operands start on the next multiple of four.
    table = position + 4 - position % 4
    if opcode == 0xAA:
        low, high = struct.unpack_from(">ii", code, table + 4)
        return table + 12 + 4 * (high - low + 1) - position
    pairs = struct.unpack_from(">i", code, table + 4)[0]
    return table + 8 + 8 * pairs - position
