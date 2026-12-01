"""Deleting folders on Windows, where a read-only file would stop shutil.rmtree."""

import os
import shutil
import stat
from collections.abc import Callable
from pathlib import Path


def removeTree(path: Path) -> None:
    """
    Delete a folder and everything in it, if it exists. Read-only files are made writable.

    Parameters:
        Mandatory:
            - path (Path): The folder.
    Raises:
        OSError: A file is still in use, e.g. open in another program.
    """

    if path.exists():
        shutil.rmtree(path, onexc = clearReadOnly)


def clearReadOnly(
    function: Callable[[str], object],
    path: str,
    error: BaseException,
) -> None:
    """
    shutil.rmtree error hook: clear the read-only flag and try the delete once more.

    Parameters:
        Mandatory:
            - function (Callable[[str], object]): The os function that failed, os.unlink.
            - path (str): The file it failed on.
            - error (BaseException): Why; raised again if the file was not read-only.
    Raises:
        BaseException: The original error, when clearing the flag cannot help.
    """

    if os.access(path, os.W_OK):
        raise error

    os.chmod(path, stat.S_IWRITE)
    function(path)
