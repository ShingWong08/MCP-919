"""Failures the user can act on: MCP prints the message and exits, without a traceback."""


class McpError(Exception):
    """A failure the user can act on; the command prints it and exits, no traceback."""


class ToolFailed(McpError):
    """An external tool exited with an error; output holds what it printed."""

    def __init__(
        self,
        tool: str,
        exitCode: int,
        output: str,
    ) -> None:
        """
        Parameters:
            Mandatory:
                - tool (str): Its name, e.g. "javac".
                - exitCode (int): Its exit code.
                - output (str): Its stdout and stderr.
        """

        super().__init__(f"{tool} failed with exit code {exitCode}")
        self.output = output
