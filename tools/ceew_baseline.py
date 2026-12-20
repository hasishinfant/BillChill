"""Recompute BillChill's starting guess for non-AC daily use from CEEW's public smart-meter data.

Data: CEEW, "What Smart Meters Can Tell Us", Harvard Dataverse, doi:10.7910/DVN/GOCHJH.
Download the two "Aggregated" files (daily kWh per meter) and pass their paths:

    python3 tools/ceew_baseline.py "Bareilly Aggregated.tab" "Mathura Aggregated.tab"

Prints the median daily use per month, then the median over homes of each home's
November-February median, the months these homes run no cooling.
"""
import csv
import statistics as st
import sys
from collections import defaultdict

rows = []
for path in sys.argv[1:]:
    for r in csv.DictReader(open(path)):
        try:
            k = float(r["t_kWh"])
        except ValueError:
            continue
        if 0 <= k <= 100:
            rows.append((r["meter"], int(r["Date"][5:7]), k))

by_month = defaultdict(list)
for _, month, k in rows:
    by_month[month].append(k)
for month in range(1, 13):
    print(f"month {month:2}: median {st.median(by_month[month]):5.2f} units/day over {len(by_month[month])} meter-days")

per_meter = defaultdict(list)
for meter, month, k in rows:
    if month in (11, 12, 1, 2):
        per_meter[meter].append(k)
medians = [st.median(v) for v in per_meter.values() if len(v) >= 20]
print(f"Nov-Feb, {len(medians)} homes: median {st.median(medians):.2f} units/day, quartiles {[round(q, 2) for q in st.quantiles(medians, n=4)]}")
