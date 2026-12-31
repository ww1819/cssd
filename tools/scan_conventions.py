#!/usr/bin/env python3
"""CSSD 只读约定扫描。不连库、不改代码。"""

from __future__ import annotations

import hashlib
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DOCS_SQL = ROOT / "docs" / "sql" / "pgsql"
MIGRATION = ROOT / "backend" / "cssd-app" / "src" / "main" / "resources" / "db" / "migration"
ENTITY_DIR = ROOT / "backend" / "cssd-app" / "src" / "main" / "java" / "com" / "cssd" / "infra" / "entity"
JAVA_ROOT = ROOT / "backend" / "cssd-app" / "src" / "main" / "java"
TEST_ROOT = ROOT / "backend"
FRONTEND = ROOT / "frontend" / "src"
STOCK_COUNT = JAVA_ROOT / "com" / "cssd" / "flow" / "StockCountService.java"
PLACEHOLDER = FRONTEND / "views" / "Placeholder.vue"
README = ROOT / "README.md"
LOCAL_DEV = ROOT / "docs" / "local-dev.md"

findings: list[tuple[str, str, str]] = []


def add(level: str, code: str, message: str) -> None:
    findings.append((level, code, message))


def sha(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def scan_sql_sync() -> None:
    docs = {p.name: p for p in DOCS_SQL.glob("V*.sql")}
    mig = {p.name: p for p in MIGRATION.glob("V*.sql")}
    missing_docs = sorted(set(mig) - set(docs))
    missing_mig = sorted(set(docs) - set(mig))
    if missing_docs:
        add("P1", "SQL-SYNC-001", "Flyway 有、docs/sql/pgsql 缺失: " + ", ".join(missing_docs))
    if missing_mig:
        add("P1", "SQL-SYNC-002", "docs/sql/pgsql 有、Flyway 缺失: " + ", ".join(missing_mig))
    for name in sorted(set(docs) & set(mig)):
        if sha(docs[name]) != sha(mig[name]):
            add("P1", "SQL-SYNC-003", f"同名脚本内容不一致: {name}")
    versions = []
    for name in mig:
        matched = re.match(r"V(\d+)__", name)
        if matched:
            versions.append(int(matched.group(1)))
    if versions:
        missing_nums = [i for i in range(1, max(versions) + 1) if i not in set(versions)]
        if missing_nums:
            add("P1", "SQL-SYNC-004", "Flyway 版本号不连续: " + ", ".join(f"V{n}" for n in missing_nums))
    extra_docs = sorted(p.name for p in DOCS_SQL.iterdir() if p.is_file() and p.suffix.lower() == ".sql" and p.name not in docs)
    extra_mig = sorted(p.name for p in MIGRATION.iterdir() if p.is_file() and p.suffix.lower() == ".sql" and p.name not in mig)
    if extra_docs:
        add("P2", "SQL-SYNC-005", "docs/sql/pgsql 存在非 V 编号脚本: " + ", ".join(extra_docs))
    if extra_mig:
        add("P2", "SQL-SYNC-006", "Flyway 目录存在非 V 编号脚本: " + ", ".join(extra_mig))


def scan_sql_pk() -> None:
    pattern = re.compile(r"\b(serial|bigserial|generated\s+always\s+as\s+identity)\b", re.I)
    for folder in (DOCS_SQL, MIGRATION):
        for path in folder.glob("V*.sql"):
            lines = []
            for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
                stripped = line.strip()
                if stripped.startswith("--"):
                    continue
                lines.append(line)
            if pattern.search("\n".join(lines)):
                add("P0", "SQL-PK-001", f"疑似自增主键: {path.relative_to(ROOT)}")


def scan_raw_delete() -> None:
    pattern = re.compile(r"\bdelete\s+from\b", re.I)
    for path in list(JAVA_ROOT.rglob("*.java")) + list(JAVA_ROOT.rglob("*.xml")):
        text = path.read_text(encoding="utf-8", errors="replace")
        if pattern.search(text):
            add("P0", "DEL-001", f"源码含 DELETE FROM: {path.relative_to(ROOT)}")


def scan_entities() -> None:
    for path in sorted(ENTITY_DIR.glob("Cssd*.java")):
        text = path.read_text(encoding="utf-8", errors="replace")
        if "extends BaseEntity" not in text:
            add("P1", "ENT-001", f"实体未继承 BaseEntity: {path.name}")
    base = ENTITY_DIR / "BaseEntity.java"
    text = base.read_text(encoding="utf-8", errors="replace")
    if "@TableLogic" not in text or "isDeleted" not in text:
        add("P0", "ENT-002", "BaseEntity 缺少 isDeleted 的 @TableLogic")


def scan_tests() -> None:
    tests = list(TEST_ROOT.rglob("*Test.java"))
    if not tests:
        add("P1", "TEST-001", "后端没有 *Test.java，交付自检缺少自动化测例")


def scan_stock_count() -> None:
    if not STOCK_COUNT.exists():
        add("P1", "STOCK-000", "未找到 StockCountService.java")
        return
    text = STOCK_COUNT.read_text(encoding="utf-8", errors="replace")
    start = text.find("public CssdStockCountBill submit(String id)")
    end = text.find("public CssdStockCountBill adjustProfitLoss", start)
    body = text[start:end] if start >= 0 and end > start else ""
    if "updateById" in body and "setBillStatus" in body and "UpdateWrapper" not in body and ".eq(" not in body:
        add("P1", "STOCK-001", "盘点审核 submit 先读后写，updateById 未带原状态条件")
    adjust = re.search(r"public CssdStockCountBill adjustProfitLoss\(String id\) \{(.+?)\n    \}", text, re.S)
    adjust_body = adjust.group(1) if adjust else text
    if 'setProfitLossStatus("done")' in text and "UpdateWrapper" not in text:
        add("P1", "STOCK-002", "盈亏处理写 done 前未见带原状态的条件更新，需人工确认并发")


def scan_docs() -> None:
    if PLACEHOLDER.exists() and "功能待开发" in PLACEHOLDER.read_text(encoding="utf-8", errors="replace"):
        add("P2", "UI-001", "存在占位页 Placeholder.vue（功能待开发）")
    if README.exists() and "localhost:8080/api/health" in README.read_text(encoding="utf-8", errors="replace"):
        add("P2", "DOC-001", "README 健康检查仍写 localhost:8080，本机后端端口是 8081")
    if LOCAL_DEV.exists() and "V1`～`V4`" in LOCAL_DEV.read_text(encoding="utf-8", errors="replace"):
        add("P2", "DOC-002", "local-dev.md 仍写启动只执行 V1～V4，当前迁移已超过 V4")


def main() -> int:
    scan_sql_sync()
    scan_sql_pk()
    scan_raw_delete()
    scan_entities()
    scan_tests()
    scan_stock_count()
    scan_docs()
    if not findings:
        print("SCAN OK")
        return 0
    order = {"P0": 0, "P1": 1, "P2": 2}
    for level, code, message in sorted(findings, key=lambda row: (order.get(row[0], 9), row[1])):
        print(f"{level}\t{code}\t{message}")
    print(f"TOTAL\t{len(findings)}")
    return 1


if __name__ == "__main__":
    sys.exit(main())
