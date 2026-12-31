#!/usr/bin/env python3
"""按软著鉴别材料规范整理源程序。"""

from __future__ import annotations

from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_LINE_SPACING
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, Twips

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "docs" / "附件3-源代码-消毒供应追溯系统.docx"
SOFTWARE = "消毒供应追溯系统软件"
VERSION = "V1.0"
LINES_PER_PAGE = 51
FRONT_PAGES = 30
BACK_PAGES = 30

JAVA_PACKAGE_ORDER = [
    "com/cssd/CssdApplication.java",
    "com/cssd/common/",
    "com/cssd/security/",
    "com/cssd/sys/",
    "com/cssd/web/",
    "com/cssd/his/",
    "com/cssd/md/",
    "com/cssd/flow/",
    "com/cssd/infra/",
]


def rel(path: Path) -> str:
    return path.relative_to(ROOT).as_posix()


def java_sort_key(path: Path) -> tuple:
    text = rel(path)
    marker = "/src/main/java/"
    idx = text.find(marker)
    tail = text[idx + len(marker) :] if idx >= 0 else text
    for i, prefix in enumerate(JAVA_PACKAGE_ORDER):
        if tail == prefix or tail.startswith(prefix):
            return (i, tail)
    return (len(JAVA_PACKAGE_ORDER), tail)


def collect_files() -> list[Path]:
    files: list[Path] = []
    java_files = [
        p
        for p in (ROOT / "backend").rglob("*.java")
        if "src/main/java" in p.as_posix() and p.is_file()
    ]
    files.extend(sorted(java_files, key=java_sort_key))

    for name in ("application.yml", "application-local.yml", "application-docker.yml"):
        path = ROOT / "backend" / "cssd-app" / "src" / "main" / "resources" / name
        if path.exists():
            files.append(path)

    sql_dir = ROOT / "backend" / "cssd-app" / "src" / "main" / "resources" / "db" / "migration"
    files.extend(sorted(sql_dir.glob("V*.sql"), key=lambda p: p.name))

    front_first = [
        ROOT / "frontend" / "index.html",
        ROOT / "frontend" / "vite.config.js",
        ROOT / "frontend" / "src" / "main.js",
        ROOT / "frontend" / "src" / "App.vue",
        ROOT / "frontend" / "src" / "router.js",
        ROOT / "frontend" / "src" / "api.js",
        ROOT / "frontend" / "src" / "orgContext.js",
        ROOT / "frontend" / "src" / "theme.js",
        ROOT / "frontend" / "src" / "styles.css",
    ]
    for path in front_first:
        if path.exists():
            files.append(path)
    view_dir = ROOT / "frontend" / "src" / "views"
    files.extend(sorted(view_dir.glob("*.vue"), key=lambda p: p.name.lower()))
    return files


def redact_line(text: str) -> str:
    redacted = text
    redacted = redacted.replace("PLAIN:123456", "PLAIN:******")
    redacted = redacted.replace("cssd-dev-secret-change-me-please-32b", "${CSSD_JWT_SECRET}")
    return redacted


def collect_lines(files: list[Path]) -> list[str]:
    lines: list[str] = []
    for path in files:
        raw = path.read_text(encoding="utf-8", errors="replace").splitlines()
        for row in raw:
            text = redact_line(row.replace("\t", "    ").rstrip())
            if text.strip():
                lines.append(text)
    return lines


def set_run_font(run, size_pt: float, bold: bool = False, ascii_font: str = "宋体") -> None:
    run.bold = bold
    run.font.size = Pt(size_pt)
    run.font.name = ascii_font
    rpr = run._element.get_or_add_rPr()
    rfonts = rpr.get_or_add_rFonts()
    rfonts.set(qn("w:ascii"), ascii_font)
    rfonts.set(qn("w:hAnsi"), ascii_font)
    rfonts.set(qn("w:eastAsia"), "宋体")
    rfonts.set(qn("w:cs"), ascii_font)


def disable_table_borders(table) -> None:
    tbl = table._tbl
    tbl_pr = tbl.tblPr if tbl.tblPr is not None else OxmlElement("w:tblPr")
    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        node = OxmlElement(f"w:{edge}")
        node.set(qn("w:val"), "nil")
        borders.append(node)
    tbl_pr.append(borders)


def add_page_field(paragraph) -> None:
    run1 = paragraph.add_run("第")
    set_run_font(run1, 9)
    fld_begin = OxmlElement("w:fldChar")
    fld_begin.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = " PAGE "
    fld_sep = OxmlElement("w:fldChar")
    fld_sep.set(qn("w:fldCharType"), "separate")
    shown = OxmlElement("w:t")
    shown.text = "1"
    fld_end = OxmlElement("w:fldChar")
    fld_end.set(qn("w:fldCharType"), "end")
    run2 = paragraph.add_run()
    run2._r.append(fld_begin)
    run2._r.append(instr)
    run2._r.append(fld_sep)
    run2._r.append(shown)
    run2._r.append(fld_end)
    set_run_font(run2, 9)
    run3 = paragraph.add_run("页")
    set_run_font(run3, 9)


def configure_section(section) -> None:
    section.page_width = Cm(21.0)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(1.8)
    section.bottom_margin = Cm(1.4)
    section.left_margin = Cm(1.5)
    section.right_margin = Cm(1.4)
    section.header_distance = Cm(0.6)
    section.footer_distance = Cm(0.4)
    section.different_first_page_header_footer = False

    header = section.header
    header.is_linked_to_previous = False
    hp = header.paragraphs[0]
    hp.text = ""
    table = header.add_table(1, 2, Cm(18.1))
    disable_table_borders(table)
    table.autofit = False
    table.columns[0].width = Cm(14.5)
    table.columns[1].width = Cm(3.6)
    left = table.cell(0, 0).paragraphs[0]
    left.alignment = WD_ALIGN_PARAGRAPH.LEFT
    left.paragraph_format.space_before = Pt(0)
    left.paragraph_format.space_after = Pt(0)
    run = left.add_run(f"{SOFTWARE}  {VERSION}")
    set_run_font(run, 10, bold=True)
    right = table.cell(0, 1).paragraphs[0]
    right.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    right.paragraph_format.space_before = Pt(0)
    right.paragraph_format.space_after = Pt(0)
    add_page_field(right)

    footer = section.footer
    footer.is_linked_to_previous = False
    fp = footer.paragraphs[0]
    fp.text = ""


def add_code_paragraph(doc: Document, text: str) -> None:
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing_rule = WD_LINE_SPACING.EXACTLY
    p.paragraph_format.line_spacing = Pt(11)
    p.paragraph_format.widow_control = False
    p.paragraph_format.left_indent = Twips(0)
    run = p.add_run(text)
    set_run_font(run, 8, ascii_font="Consolas")


def add_page_break(doc: Document) -> None:
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    run = p.add_run()
    br = OxmlElement("w:br")
    br.set(qn("w:type"), "page")
    run._r.append(br)


def build_pages(all_lines: list[str]) -> list[list[str]]:
    if len(all_lines) <= 3000:
        selected = all_lines
    else:
        front = FRONT_PAGES * LINES_PER_PAGE
        back = BACK_PAGES * LINES_PER_PAGE
        selected = all_lines[:front] + all_lines[-back:]
    pages: list[list[str]] = []
    for i in range(0, len(selected), LINES_PER_PAGE):
        chunk = selected[i : i + LINES_PER_PAGE]
        pages.append(chunk)
    if len(all_lines) > 3000 and len(pages) != FRONT_PAGES + BACK_PAGES:
        raise SystemExit(f"提交页数不是60: {len(pages)}")
    for idx, page in enumerate(pages, 1):
        if idx < len(pages) and len(page) < 50:
            raise SystemExit(f"第{idx}页不足50行: {len(page)}")
        if any(not line.strip() for line in page):
            raise SystemExit(f"第{idx}页含空行")
    return pages


def write_docx(pages: list[list[str]]) -> None:
    doc = Document()
    configure_section(doc.sections[0])
    style = doc.styles["Normal"]
    style.font.name = "Consolas"
    style.font.size = Pt(8)
    style._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")

    for page_idx, page in enumerate(pages):
        for line in page:
            add_code_paragraph(doc, line)
        if page_idx < len(pages) - 1:
            add_page_break(doc)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    doc.save(OUT)


def verify_docx(expected_pages: int, last_line: str) -> None:
    doc = Document(OUT)
    pages: list[list[str]] = []
    current: list[str] = []
    for p in doc.paragraphs:
        if 'w:type="page"' in p._p.xml:
            pages.append(current)
            current = []
            continue
        if p.text.strip():
            current.append(p.text)
    if current:
        pages.append(current)
    if len(pages) != expected_pages:
        raise SystemExit(f"页数不符: {len(pages)} expected={expected_pages}")
    short = [i + 1 for i, page in enumerate(pages[:-1]) if len(page) < 50]
    if short:
        raise SystemExit(f"非结束页不足50行: {short}")
    if pages[0][0] != "package com.cssd;":
        raise SystemExit(f"首页未从程序入口开始: {pages[0][0]}")
    if pages[-1][-1] != last_line:
        raise SystemExit(f"末页未落到模块结尾: {pages[-1][-1]}")
    header_text = "".join(p.text for p in doc.sections[0].header.paragraphs)
    header_text += "".join(cell.text for table in doc.sections[0].header.tables for row in table.rows for cell in row.cells)
    if SOFTWARE not in header_text or VERSION not in header_text:
        raise SystemExit(f"页眉缺少软件名称或版本号: {header_text}")
    print(f"DOCX {OUT}")
    print(f"PAGES {expected_pages}")
    print(f"LINES_PER_PAGE min={min(len(p) for p in pages)} max={max(len(p) for p in pages)}")
    print("FIRST_LINE", pages[0][0])
    print("LAST_LINE", pages[-1][-1])
    print("HEADER", header_text.replace("\n", " | "))


def main() -> None:
    files = collect_files()
    lines = collect_lines(files)
    pages = build_pages(lines)
    print(f"FILES {len(files)}")
    print(f"TOTAL_EFFECTIVE_LINES {len(lines)}")
    print(f"SUBMIT_PAGES {len(pages)}")
    print(f"SUBMIT_LINES {sum(len(p) for p in pages)}")
    write_docx(pages)
    verify_docx(len(pages), lines[-1])


if __name__ == "__main__":
    main()
