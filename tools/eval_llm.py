"""
Scores a language model on BillChill's labelled request sets and compares it with the keyword parser.

The prompt and examples are read from the app's own source (LlmUnderstanding.kt), so this measures
exactly what the phone sends. It talks to any local llama.cpp server with the OpenAI-style API:

    llama-server -m Qwen2.5-0.5B-Instruct-Q4_K_M.gguf --port 8089 --host 127.0.0.1
    cd android && ./gradlew :core:test        # writes the parser's answers to core/build/pred_*.txt
    python3 tools/eval_llm.py 8089 qwen2.5-0.5b

Output is the share of requests where all three fields (sleep, off time, temperature) are right.
"""
import json, re, sys, os, urllib.request, time, collections
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
_KT = open(os.path.join(ROOT, "android/core/src/main/kotlin/com/billchill/core/LlmUnderstanding.kt")).read()
SYSTEM = re.search(r'const val SYSTEM = """(.*?)"""', _KT, re.S).group(1)
SHOTS = re.findall(r'"(.*?)" to """(\{.*?\})"""', _KT)
OFF=[m*30 for m in range(2,15)]  # Calculator.OFF_TIMES
SCHEMA={"type":"object","properties":{
  "sleep":{"type":["boolean","null"]},
  "off":{"anyOf":[{"type":"string","pattern":"^[0-2][0-9]:[0-5][0-9]$"},{"type":"null"}]},
  "temp":{"type":["integer","null"]}},
  "required":["sleep","off","temp"],"additionalProperties":False}
def query(port,text):
    msgs=[{"role":"system","content":SYSTEM}]
    for q,a in SHOTS: msgs+=[{"role":"user","content":q},{"role":"assistant","content":a}]
    msgs.append({"role":"user","content":text})
    body={"messages":msgs,"temperature":0,"max_tokens":60,"response_format":{"type":"json_schema","json_schema":{"name":"r","schema":SCHEMA,"strict":True}}}
    req=urllib.request.Request(f"http://127.0.0.1:{port}/v1/chat/completions",json.dumps(body).encode(),{"Content-Type":"application/json"})
    return json.loads(json.load(urllib.request.urlopen(req,timeout=120))["choices"][0]["message"]["content"])
def snap(m): return min(OFF,key=lambda o:min((o-m)%1440,(m-o)%1440))  # Calculator.snapOff
def to_min(s):
    if not s: return None
    h,m=s.split(":"); return int(h)*60+int(m)
def norm_label(row):
    t,s,off,tp=(row+["","","",""])[:4]
    return {"true":True,"false":False}.get(s),(snap(int(off)) if off else None),(min(27,max(24,int(tp))) if tp else None)
def norm_llm(a):
    o=to_min(a.get("off")); o=snap(o) if o is not None else None
    t=a.get("temp"); t=min(27,max(24,t)) if isinstance(t,int) else None
    return a.get("sleep"),o,t
def norm_parser(c):
    s,o,t=(c+["","",""])[:3]
    return {"true":True,"false":False}.get(s),(int(o) if o else None),(int(t) if t else None)
def run(port,name,tsv,pred,tag):
    rows=[l.rstrip("\n").split("\t") for l in open(tsv)]; preds=[l.rstrip("\n").split("\t") for l in open(pred)]
    res=[]; t0=time.time()
    for r in rows:
        try: res.append(query(port,r[0]))
        except Exception as e: res.append({"sleep":None,"off":None,"temp":None})
    dt=(time.time()-t0)/len(rows); st=collections.Counter()
    for r,a,p in zip(rows,res,preds):
        want=norm_label(r); llm=norm_llm(a); par=norm_parser(p)
        m=lambda x,y:tuple(x[i] if x[i] is not None else y[i] for i in range(3))
        for k,g in (("parser",par),("llm",llm),("hybrid(model first)",m(llm,par)),("hybrid(parser first)",m(par,llm))):
            st[k]+=g==want
    n=len(rows); print(f"[{tag}] {name}: n={n}, {dt:.2f}s per request")
    for k in ("parser","llm","hybrid(model first)","hybrid(parser first)"): print(f"   {k:22s} {st[k]:3d}/{n} ({100*st[k]//n}%)")
if __name__=="__main__":
    port,tag=sys.argv[1],sys.argv[2]; b=os.path.join(ROOT,"android/core")
    run(port,"tuned-198",f"{b}/src/test/resources/requests.tsv",f"{b}/build/pred_accuracy.txt",tag)
    run(port,"fresh-44",f"{b}/src/test/resources/challenge.tsv",f"{b}/build/pred_challenge.txt",tag)
