"""Prints the call/field lines of chosen Minecraft methods: python3 bytecode.py mc.jar bytecode.txt"""
import re, subprocess, sys
for line in open(sys.argv[2]):
    cls, *methods = line.split()
    out = subprocess.run(["javap", "-p", "-c", "-cp", sys.argv[1], cls], capture_output=True, text=True).stdout
    for block in out.split("\n\n"):
        head = next((l for l in block.splitlines() if l.startswith("  ") and l.rstrip().endswith(";") and "(" in l), "")
        name = head.split("(")[0].split()[-1] if "(" in head else ""
        if name in methods or ("<init>" in methods and name == cls):
            print("##", cls, head.strip())
            for l in block.splitlines():
                if re.search(r"invoke|field|static|if|goto|return|ldc|const", l):
                    print(re.sub(r"\s+", " ", re.sub(r"#\d+(,\s*\d+)?\s*(//)?", "", l)).strip())
