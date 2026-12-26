"""Genera el fixture SQL anonimizado (H2) a partir de un mysqldump real.

Uso: python -I scripts/anonymize_dump.py <dump.sql> <salida.sql>
El dump real nunca se copia al repo; solo la salida (sin nombres reales).
"""
import re
import sys

YEAR = 2026
BUDGET_MONTH = 11
# Tablas del fixture, en orden de inserción (respeta FKs).
TABLES = ["advisers", "sales", "monthly_goal", "monthly_summary", "adviser_sales_report",
          "weekly_sales_comparison", "weekly_top_product", "budget_template",
          "daily_budget_distribution", "adviser_daily_exclusion"]
# Zona y tienda que crea V3 (§5.3); el dump es pre-V3, así que aquí se replica esa migración.
STORE_ID = 1
TENANT_ROWS = [
    "INSERT INTO zone (id, name, status) VALUES (1, 'Central', 'ACTIVE');",
    "INSERT INTO store (id, code, name, zone_id, status, commission_threshold_pct, created_at) "
    "VALUES (1, '036', 'La Estación', 1, 'ACTIVE', NULL, '2026-12-06 00:00:00');",
]
ESCAPES = {"n": "\n", "r": "\r", "t": "\t", "0": "\0", "Z": "\x1a"}


def parse_values(text, pos):
    """Parsea `(...),(...);` desde pos y devuelve la lista de filas."""
    rows, row, n = [], None, len(text)
    while pos < n:
        c = text[pos]
        if c == ";":
            return rows
        if c == "(":
            row = []
            pos += 1
        elif c == ")":
            rows.append(row)
            pos += 1
        elif c in ", ":
            pos += 1
        elif c == "'":
            pos += 1
            buf = []
            while text[pos] != "'":
                if text[pos] == "\\":
                    pos += 1
                    buf.append(ESCAPES.get(text[pos], text[pos]))
                else:
                    buf.append(text[pos])
                pos += 1
            pos += 1
            row.append("".join(buf))
        elif text.startswith("_binary '", pos):
            end = text.index("'", pos + 9)
            raw = text[pos + 9:end]
            row.append(raw in ("\x01", "\x01"))
            pos = end + 1
        else:
            m = re.compile(r"[^,)]+").match(text, pos)
            tok = m.group(0)
            pos = m.end()
            row.append(None if tok == "NULL" else float(tok) if re.search(r"[.eE]", tok) else int(tok))
    raise ValueError("INSERT sin ';' final")


def read_dump(path):
    text = open(path, encoding="utf8").read()
    cols = {m.group(1): re.findall(r"^\s+`(\w+)`", m.group(2), re.M)
            for m in re.finditer(r"CREATE TABLE `(\w+)` \((.*?)\n\) ENGINE", text, re.S)}
    data = {}
    for m in re.finditer(r"INSERT INTO `(\w+)` VALUES ", text):
        data.setdefault(m.group(1), []).extend(parse_values(text, m.end()))
    return cols, data


def lit(v):
    if v is None:
        return "NULL"
    if isinstance(v, bool):
        return "TRUE" if v else "FALSE"
    if isinstance(v, str):
        return "'" + v.replace("'", "''") + "'"
    return repr(v)


def main(src, dst):
    cols, data = read_dump(src)
    rows = {t: [dict(zip(cols[t], r)) for r in data.get(t, [])] for t in TABLES}

    def in_year(r, key="year"):
        return r[key] == YEAR

    rows["advisers"].sort(key=lambda r: r["id"])
    for i, a in enumerate(rows["advisers"], 1):
        a["name"], a["lastname"] = f"ASESOR{i:02d}", "TEST"
        a["status"] = "ACTIVE" if a.pop("active") else "INACTIVE"
    for t in ("advisers", "budget_template", "weekly_top_product"):
        for r in rows[t]:
            r["store_id"] = STORE_ID
    rows["sales"] = [r for r in rows["sales"] if r["sale_date"].startswith(f"{YEAR}-")]
    for t in ("monthly_goal", "monthly_summary", "adviser_sales_report",
              "weekly_sales_comparison", "weekly_top_product"):
        rows[t] = [r for r in rows[t] if in_year(r)]
    rows["budget_template"] = [r for r in rows["budget_template"]
                               if r["year"] == YEAR and r["month"] == BUDGET_MONTH]
    tpl = {r["id"] for r in rows["budget_template"]}
    rows["daily_budget_distribution"] = [r for r in rows["daily_budget_distribution"]
                                         if r["budget_template_id"] in tpl]
    prefix = f"{YEAR}-{BUDGET_MONTH:02d}-"
    rows["adviser_daily_exclusion"] = [r for r in rows["adviser_daily_exclusion"]
                                       if r["date"].startswith(prefix)]

    out = ["-- Fixture anonimizado generado por scripts/anonymize_dump.py (no editar a mano)"] + TENANT_ROWS
    for t in TABLES:
        for r in rows[t]:
            out.append(f"INSERT INTO {t} ({', '.join(r)}) VALUES ({', '.join(lit(v) for v in r.values())});")
        # H2 no avanza el identity con ids explícitos.
        nxt = max((r["id"] for r in rows[t]), default=0) + 1
        out.append(f"ALTER TABLE {t} ALTER COLUMN id RESTART WITH {nxt};")
    open(dst, "w", encoding="utf8", newline="\n").write("\n".join(out) + "\n")
    print({t: len(rows[t]) for t in TABLES})


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
