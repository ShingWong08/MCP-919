"""
The passes that run text fixes over source files, in one worker interpreter per core.
A pass reads and writes each file once however many fixes it runs. Files on disk keep
Windows line ends, as MCP 9.19 wrote them and as the patches expect.
"""

import itertools
from collections.abc import Callable, Iterable
from concurrent.futures import Executor, InterpreterPoolExecutor
from pathlib import Path

from mcp.settings import RUNTIME_DIR
from mcp.text.vineflowerfix import fixVineflower

type Fix = Callable[[str], str]

# Worker interpreters start without runtime/ on sys.path, so they could not import this
# package. Their initializer is the builtin exec running this line, because an initializer
# of our own would need that very import.
WORKER_SETUP = f"import sys; sys.path.insert(0, {str(RUNTIME_DIR)!r})"
# Enough tasks to keep every worker busy until the end, few enough to keep overhead small.
TASKS_PER_PASS = 64


def makePool() -> Executor:
    """
    One worker interpreter per CPU thread for the text fixes. Each has its own GIL, so the
    fixes really run in parallel, and they start about twice as fast as processes.

    Returns:
        Executor: Use it as a context manager so the workers are shut down.
    """

    return InterpreterPoolExecutor(initializer = exec, initargs = (WORKER_SETUP, {}))


def extractSources(
    pool: Executor,
    decompiledDir: Path,
    srcDir: Path,
) -> None:
    """
    Copy every .java file Vineflower wrote into srcDir, Vineflower fixes applied.

    Parameters:
        Mandatory:
            - pool (Executor): Runs the batches in parallel.
            - decompiledDir (Path): The folder Vineflower wrote, e.g. temp/client_vf.
            - srcDir (Path): Where the sources go, e.g. src/minecraft.
    """

    relativeNames = [eachPath.relative_to(decompiledDir).as_posix()
                     for eachPath in decompiledDir.rglob("*.java")]

    batchSize = max(1, -(-len(relativeNames) // TASKS_PER_PASS))
    batches = itertools.batched(relativeNames, batchSize)
    list(pool.map(extractBatch, itertools.repeat(str(decompiledDir)), batches,
                  itertools.repeat(str(srcDir))))


def fixSources(
    pool: Executor,
    srcDir: Path,
    fixes: tuple[Fix, ...],
) -> None:
    """
    Run fixes over every .java file under srcDir, in parallel.

    Parameters:
        Mandatory:
            - pool (Executor): Runs the batches in parallel.
            - srcDir (Path): The source tree, e.g. src/minecraft.
            - fixes (tuple[Fix, ...]): Applied in order to each file's text.
    """

    paths = [str(eachPath) for eachPath in srcDir.rglob("*.java")]
    batches = itertools.batched(paths, max(1, -(-len(paths) // TASKS_PER_PASS)))
    list(pool.map(fixFiles, batches, itertools.repeat(fixes)))


def extractBatch(
    decompiledDir: str,
    relativeNames: Iterable[str],
    srcDir: str,
) -> None:
    """
    Worker task: copy some Vineflower output files into srcDir, fixVineflower applied.

    Parameters:
        Mandatory:
            - decompiledDir (str): The folder Vineflower wrote.
            - relativeNames (Iterable[str]): e.g. "net/minecraft/block/Block.java".
            - srcDir (str): Where they go.
    """

    madeDirs = set()

    for eachName in relativeNames:
        target = Path(srcDir, eachName)
        if target.parent not in madeDirs:
            target.parent.mkdir(parents = True, exist_ok = True)
            madeDirs.add(target.parent)
        text = readSource(Path(decompiledDir, eachName))
        writeSource(target, fixVineflower(text))


def fixFiles(
    paths: Iterable[str],
    fixes: tuple[Fix, ...],
) -> None:
    """
    Worker task: run fixes over files in place. A file is written only if its bytes change.

    Parameters:
        Mandatory:
            - paths (Iterable[str]): The files.
            - fixes (tuple[Fix, ...]): Applied in order to each file's text.
    """

    for eachPath in map(Path, paths):
        original = eachPath.read_bytes()
        text = original.decode("utf-8", "surrogateescape").replace("\r\n", "\n")
        for eachFix in fixes:
            text = eachFix(text)
        fixed = text.replace("\n", "\r\n").encode("utf-8", "surrogateescape")
        if fixed != original:
            eachPath.write_bytes(fixed)


def readSource(path: Path) -> str:
    """
    Read a source file as text with "\\n" line ends; bytes that are not UTF-8 survive.

    Parameters:
        Mandatory:
            - path (Path): The file.
    Returns:
        str: Its text.
    """

    return path.read_bytes().decode("utf-8", "surrogateescape").replace("\r\n", "\n")


def writeSource(
    path: Path,
    text: str,
) -> None:
    """
    Write text with Windows line ends, the way MCP 9.19 wrote every source file.

    Parameters:
        Mandatory:
            - path (Path): The file.
            - text (str): Its text with "\\n" line ends.
    """

    path.write_bytes(text.replace("\n", "\r\n").encode("utf-8", "surrogateescape"))
