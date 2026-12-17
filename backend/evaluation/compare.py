"""Run against this PDF edition and the 125-token parser. Indexes are zero-based."""
import csv
import json
from pathlib import Path
import sys
from urllib.request import Request, urlopen

api = "http://127.0.0.1:8080/api/"
with urlopen(api + "documents") as response:
    books = [d for d in json.load(response) if d["status"] == "grown"
             and "caves of steel" in (d["filename"] or "").lower()]
if len(books) != 1:
    sys.exit("Expected one indexed copy of The Caves of Steel.")
doc = books[0]["id"]
with urlopen(api + f"documents/{doc}/hierarchy") as response:
    nodes = json.load(response)
sections = {n["id"]: n["title"] for n in nodes if n["nodeType"] == "branch"}
if len(sections) != 19 or sum(n["nodeType"] == "leaf" for n in nodes) != 1610:
    sys.exit("Different edition or chunking. Check reference indexes before evaluating.")
ranks = {"vector": [], "original": [], "hybrid": [], "entities": []}
dataset = "validation.tsv" if "--validation" in sys.argv else "holdout.tsv" if "--holdout" in sys.argv else "caves.tsv"
print(dataset, "chapter, chunk, candidates, vector, original, hybrid, entities")
with Path(__file__).with_name(dataset).open() as f:
    for row in csv.DictReader(f, delimiter="\t"):
        section = f'Chapter {row["chapter"]}.'
        target, = [n["id"] for n in nodes if n["nodeType"] == "leaf"
                   and sections[n["parentId"]].startswith(section)
                   and n["chunkIndex"] == int(row["chunkIndex"])]
        body = json.dumps(dict(query=row["question"], documentId=doc, topK=50)).encode()
        with urlopen(Request(api + "search/compare", body, {"Content-Type": "application/json"})) as r:
            result = json.load(r)
        result["entities"] = result["hybrid"]
        with urlopen(Request(api + "search/compare?useEntities=false", body, {"Content-Type": "application/json"})) as r:
            baseline = json.load(r)
        result["hybrid"] = baseline["hybrid"]
        # Recompute the original graph ranks using only the original vector pool.
        # This fixture is a single book with no manually added links.
        original = result["vector"]
        def score(item):
            p = item["passage"]
            siblings = [h["passage"] for h in original if h is not item
                        and h["passage"]["sectionId"] == p["sectionId"]]
            adjacent = sum(abs(s["chunkIndex"] - p["chunkIndex"]) == 1 for s in siblings)
            return min(3, len(siblings)) + min(2, adjacent)
        scores = [score(item) for item in original]
        def old_rrf(item):
            rank = item["vectorRank"]
            graph = 1 + sum(v > scores[rank - 1] for v in scores)
            return 1/(60+rank) + 1/(60+graph)
        result["original"] = sorted(original, key=old_rrf, reverse=True)
        for mode in ranks:
            ids = [item["passage"]["nodeId"] for item in result[mode]]
            ranks[mode].append(ids.index(target) + 1 if target in ids else None)
        print(section, row["chunkIndex"], result["candidateCount"], *(r[-1] for r in ranks.values()))
for mode, values in ranks.items():
    found = [v for v in values if v]
    print(mode, "queries", len(values), "hits@5", sum(v <= 5 for v in found),
          "hits@10", sum(v <= 10 for v in found), "MRR@50", round(sum(1/v for v in found)/len(values), 3))
