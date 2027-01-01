import re,ast,json,zipfile
def parse(s):
    s=re.sub(r'\bnan\b|-nan\b','0.0',s); s=re.sub(r'-?\binf\b','0.0',s); s=s.replace('(','[').replace(')',']').replace("'",'"')
    s=re.sub(r',\s*([\]}])',r'\1',s)
    try: return json.loads(s)
    except Exception: return ast.literal_eval(s)
def events(f):
    z=zipfile.ZipFile(f)
    for n in z.namelist():
        if n.startswith('Events/') and not n.endswith('/'):
            yield n,parse(z.read(n).decode('latin1'))
