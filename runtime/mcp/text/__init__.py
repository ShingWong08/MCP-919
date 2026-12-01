"""
Text fixes for decompiled sources, and the passes that run them in worker interpreters.
Every fix takes the text of one .java file with "\\n" line ends and returns the fixed text.
The workers import these modules on their own, so nothing here may depend on what the
main interpreter set up.
"""
