"""Renders elaborat.html to elaborat.pdf with headless Chromium (Playwright)."""
import pathlib, sys
from playwright.sync_api import sync_playwright
here = pathlib.Path(__file__).resolve().parent
out = sys.argv[1] if len(sys.argv) > 1 else str(here / "elaborat.pdf")
with sync_playwright() as p:
    b = p.chromium.launch()
    pg = b.new_page()
    pg.goto((here / "elaborat.html").as_uri(), wait_until="networkidle")
    pg.pdf(path=out, format="A4", print_background=True, prefer_css_page_size=True,
           display_header_footer=True, header_template="<span></span>",
           footer_template='<div style="font-size:8px;width:100%;text-align:center;color:#888">'
                           '<span class="pageNumber"></span> / <span class="totalPages"></span></div>')
    b.close()
print("written", out)
