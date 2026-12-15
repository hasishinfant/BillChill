"""Builds BillChill.pdf: inlines the SVG diagrams into the HTML and prints it with headless Chrome."""
import re, subprocess, sys
from pathlib import Path

here = Path(__file__).resolve().parent
subprocess.run([sys.executable, str(here / "diagrams.py")], check=True)
html = (here / "billchill.html").read_text()
html = re.sub(r"\{\{svg:(\w+)\}\}", lambda m: (here.parent / "diagrams" / f"{m.group(1)}.svg").read_text(), html)
built = here / "build" / "billchill.built.html"
built.parent.mkdir(exist_ok=True)
built.write_text(html)
pdf = here.parent / "BillChill.pdf"
chrome = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
subprocess.run([chrome, "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                f"--print-to-pdf={pdf}", built.as_uri()], check=True, capture_output=True)
print("wrote", pdf)
