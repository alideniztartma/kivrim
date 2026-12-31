"""Compare paired manual device measurements. Empty or mismatched data must never yield a result."""
import csv
import math
from statistics import median
import sys

def compare(rows):
    grouped = {}
    for row in rows:
        key = row["app"].lower().strip()
        if key not in ("kivrim", "pocketpal"):
            raise ValueError("Unknown app")
        pair = (row["model_sha256"], row["config"], row["prompt_id"], row["round"])
        if not all(v.strip() for v in pair) or len(pair[0]) != 64 or any(c not in '0123456789abcdef' for c in pair[0]):
            raise ValueError("Missing metadata or invalid SHA-256")
        metrics = tuple(float(row[m]) for m in ("first_ms","tokens_s"))
        if not all(math.isfinite(x) and x>0 for x in metrics):
            raise ValueError("Invalid measurement")
        by_app = grouped.setdefault(pair,{})
        if key in by_app:
            raise ValueError("Duplicate sample")
        by_app[key]=metrics
    if not grouped or any(len(v)!=2 for v in grouped.values()):
        raise ValueError("Paired data required")
    results={}
    for (sha,config,prompt,_),v in grouped.items():
        k,p=v["kivrim"],v["pocketpal"]
        results.setdefault((sha,config,prompt),[]).append((k[0]/p[0],k[1]/p[1]))
    for key, samples in results.items():
        if len(samples)<5:
            raise ValueError("At least five pairs per condition required")
    return {k:(len(v),median(x for x,_ in v),median(y for _,y in v)) for k,v in results.items()}

if __name__=="__main__":
    with open(sys.argv[1],encoding="utf-8-sig") as f:
        for k,(n,latency,rate) in compare(csv.DictReader(f)).items():
            print(*k,f"n={n} Kıvrım/PocketPal first_ms={latency:.3f} tokens_s={rate:.3f}")
