from __future__ import annotations

import csv
import json
from collections import defaultdict
from pathlib import Path


ROOT = Path(r"D:\proj\zstp_com\zstp 3")
DATA_JSON = ROOT / "data" / "knowledge_graph.json"
RESOURCE_DIR = ROOT / "zyzstp" / "src" / "main" / "resources"
OUTPUT_JSON = ROOT / "zyzstp" / "zyzstp_ui" / "public" / "knowledge-graph-demo.json"


def repair_utf8(text: str) -> str:
    if not text:
        return ""
    try:
        fixed = text.encode("latin1", errors="ignore").decode("utf-8", errors="ignore")
        return fixed or text
    except Exception:
        return text


def repair_gbk(text: str) -> str:
    if not text:
        return ""
    try:
        fixed = text.encode("latin1", errors="ignore").decode("gbk", errors="ignore")
        return fixed or text
    except Exception:
        return text


def normalize_category(raw: str) -> str:
    label = repair_utf8(raw).strip()
    if label == "症??":
        return "症候"
    if not label:
        return "知识实体"
    return label


def load_total_network() -> dict:
    payload = json.loads(DATA_JSON.read_text(encoding="utf-8", errors="replace"))
    for key, value in payload.items():
        if repair_gbk(key) == "总网络":
            return value
    raise RuntimeError("未找到“总网络”图谱")


def load_pattern_lookup() -> dict[str, dict[str, str]]:
    path = RESOURCE_DIR / "pattern_names.csv"
    with path.open("r", encoding="utf-8", newline="") as handle:
        rows = list(csv.DictReader(handle))
    return {row["refid"]: row for row in rows if row.get("refid")}


def load_symptom_pattern_maps() -> tuple[dict[str, list[str]], dict[str, list[str]]]:
    csv_path = next(RESOURCE_DIR.glob("证候-证名.csv"))
    symptom_to_patterns: dict[str, set[str]] = defaultdict(set)
    pattern_to_symptoms: dict[str, set[str]] = defaultdict(set)

    with csv_path.open("r", encoding="utf-8", newline="") as handle:
        reader = csv.reader(handle)
        next(reader, None)
        for row in reader:
            if not row:
                continue
            symptom = row[0].strip()
            names = [cell.strip() for cell in row[1:] if cell.strip()]
            for pattern in names:
                symptom_to_patterns[symptom].add(pattern)
                pattern_to_symptoms[pattern].add(symptom)

    return (
        {key: sorted(values) for key, values in symptom_to_patterns.items()},
        {key: sorted(values) for key, values in pattern_to_symptoms.items()},
    )


def main() -> None:
    network = load_total_network()
    pattern_lookup = load_pattern_lookup()
    symptom_to_patterns, pattern_to_symptoms = load_symptom_pattern_maps()

    nodes = []
    node_ids = set()
    for item in network["nodes"]:
        data = item["data"]
        refid = str(data.get("refid", ""))
        csv_row = pattern_lookup.get(refid)

        raw_name = csv_row["name"] if csv_row else data.get("shared_name") or data.get("name") or ""
        raw_category = csv_row["_neo4j_labels"] if csv_row else ((data.get("_neo4j_labels") or [""])[0])

        name = repair_utf8(raw_name).strip() or f"实体{data.get('id')}"
        category = normalize_category(raw_category)
        degree = int(float(data.get("Degree", 0) or 0))

        position = item.get("position", {})
        nodes.append(
            {
                "id": str(data["id"]),
                "name": name,
                "category": category,
                "degree": degree,
                "refid": refid,
                "x": float(position.get("x", 0)),
                "y": float(position.get("y", 0)),
            }
        )
        node_ids.add(str(data["id"]))

    edges = []
    for item in network["edges"]:
        data = item["data"]
        source = str(data.get("source", ""))
        target = str(data.get("target", ""))
        if source not in node_ids or target not in node_ids:
            continue
        relation = repair_utf8(str(data.get("interaction") or data.get("shared_interaction") or "关联")).strip() or "关联"
        edges.append(
            {
                "id": str(data.get("id", f"{source}-{target}")),
                "source": source,
                "target": target,
                "relation": relation,
                "weight": float(data.get("EdgeBetweenness", 0) or 0),
            }
        )

    xs = [node["x"] for node in nodes]
    ys = [node["y"] for node in nodes]

    payload = {
        "meta": {
            "networkName": "总网络",
            "nodeCount": len(nodes),
            "edgeCount": len(edges),
            "bounds": {
                "minX": min(xs),
                "maxX": max(xs),
                "minY": min(ys),
                "maxY": max(ys),
            },
        },
        "nodes": nodes,
        "edges": edges,
        "symptomToPatterns": symptom_to_patterns,
        "patternToSymptoms": pattern_to_symptoms,
    }

    OUTPUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT_JSON.write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
    print(f"generated: {OUTPUT_JSON}")


if __name__ == "__main__":
    main()
