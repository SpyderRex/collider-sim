import struct,zlib
def partial(f):
    b=open(f,'rb').read(); i=0
    while i+30<len(b) and b[i:i+4]==b'PK\x03\x04':
        fl,cm=struct.unpack('<HH',b[i+6:i+10]); cs,us,nl,el=struct.unpack('<IIHH',b[i+18:i+30]); n=b[i+30:i+30+nl].decode(); s=i+30+nl+el
        if fl&8 and cs==0:
            d=zlib.decompressobj(-15)
            try: u=d.decompress(b[s:])+d.flush()
            except zlib.error: return
            if not d.eof: return
            e=len(b)-len(d.unused_data); i=e+(16 if b[e:e+4]==b'PK\x07\x08' else 12)
        else:
            if s+cs>len(b): return
            u=zlib.decompress(b[s:s+cs],-15) if cm==8 else b[s:s+cs]; i=s+cs
        if n.startswith('Events/') and not n.endswith('/'): yield n,u
