"""Whitespace patterns that several fixes share."""

import re

# Spaces and tabs, but also form feeds and the like, before a line end; Vineflower's fix
# strips all of them. The lookbehind starts a match only where a run begins, so indents
# are not rescanned.
TRAILING_WHITESPACE = re.compile(r"(?<![^\S\n])[^\S\n]++$", re.MULTILINE)
# Only spaces and tabs before a line end: what the comment and cleanup passes strip.
TRAILING_SPACES = re.compile(r"(?<![ \t])[ \t]++$", re.MULTILINE)
# Two or more blank lines in a row; replaced with "\n", they become one.
BLANK_LINES = re.compile(r"^\n{2,}", re.MULTILINE)
