#!/usr/bin/env python3
"""核对 Flyway 与 docs/sql/pgsql 是否同名同内容、版本连续。只读。"""

from __future__ import annotations

import hashlib
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DOCS_SQL = ROOT / "docs" / "sql" / "pgsql"
MIGRATION = ROOT / "backend" / "cssd-app" / "src" / "main" / "resources" / "db" / "migration"
README = ROOT / "docs" / "sql" / "README.md"
VERSION_RE = re.compile(r"V(\d+)__")


def sha(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def versions(folder: Path) -> dict[int, Path]:
    out: dict[int, Path] = {}
    for path in folder.glob("V*.sql"):
        matched = VERSION_RE.match(path.name)
        if matched:
            out[int(matched.group(1))] = path
    return out


def main() -> int:
    docs = versions(DOCS_SQL)
    mig = versions(MIGRATION)
    errors: list[str] = []
    if set(docs) != set(mig):
        errors.append("版本集合不一致: docs=" + ",".join(f"V{n}" for n in sorted(docs))
                      + " mig=" + ",".join(f"V{n}" for n in sorted(mig)))
    names_docs = {p.name for p in docs.values()}
    names_mig = {p.name for p in mig.values()}
    if names_docs != names_mig:
        errors.append("文件名不一致: " + ", ".join(sorted(names_docs ^ names_mig)))
    for num in sorted(set(docs) & set(mig)):
        if docs[num].name != mig[num].name:
            errors.append(f"V{num} 文件名不一致: {docs[num].name} / {mig[num].name}")
        elif sha(docs[num]) != sha(mig[num]):
            errors.append(f"V{num} 内容不一致: {mig[num].name}")
    if mig:
        missing = [i for i in range(1, max(mig) + 1) if i not in mig]
        if missing:
            errors.append("版本号不连续: " + ", ".join(f"V{n}" for n in missing))
    if not README.exists():
        errors.append("缺少 docs/sql/README.md 版本目录")
    else:
        text = README.read_text(encoding="utf-8", errors="replace")
        for path in sorted(mig.values(), key=lambda p: p.name):
            if path.name not in text:
                errors.append("目录未登记: " + path.name)
    if errors:
        for row in errors:
            print(row)
        print(f"TOTAL\t{len(errors)}")
        return 1
    latest = max(mig) if mig else 0
    print(f"SQL SYNC OK\tV1-V{latest}\t{len(mig)} files")
    return 0


if __name__ == "__main__":
    sys.exit(main())
