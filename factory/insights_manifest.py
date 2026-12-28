"""Append only diagnostics declarations to the two pinned Android 13 preview manifests."""
import struct

def read(blob,fmt,pos):return struct.unpack_from("<"+fmt,blob,pos)
def pack(fmt,*args):return struct.pack("<"+fmt,*args)
def chunk(kind,header,payload):return pack("HHI",kind,header,8+len(payload))+payload
def patch(data,package,version,code):
    assert read(data,"HHI",0)==(3,8,len(data))
    kind,hdr,size,count,styles,flags,offset,_=read(data,"HH6I",8)
    assert (kind,hdr,styles,flags)==(1,28,0,0)
    names=[]
    for i in read(data,"I"*count,8+hdr):
        start=8+offset+i
        n=read(data,"H",start)[0]
        names.append(data[start+2:start+2+n*2].decode("utf-16le"))
    pos=8+size
    kind,hdr,size=read(data,"HHI",pos)
    assert (kind,hdr)==(0x180,8)
    ids=list(read(data,"I"*((size-8)//4),pos+8));pos+=size
    assert package in names and "android.permission.INTERNET" in names
    ids.extend([0]*(count-len(ids)))
    def string(s,r=0):
        if s in names:
            i=names.index(s)
            if not r or ids[i]==r:return i
        names.append(s);ids.append(r)
        return len(names)-1
    ns=string("http://schemas.android.com/apk/res/android")
    null=0xffffffff
    def attr(key,ident,kind,val):
        return pack("IIIHBBI",ns,string(key,ident),val if kind==3 else null,8,0,kind,val)
    def named(val):return attr("name",0x01010003,3,string(val))
    def node(key,*attrs):
        n=string(key)
        base=pack("IIII",1,null,null,n)
        return chunk(0x102,16,base+pack("6H",20,20,len(attrs),0,0,0)+b"".join(attrs))+chunk(0x103,16,base)
    permissions=b''.join(node("uses-permission",named("android.permission.ACCESS_"+x+"_LOCATION")) for x in ("COARSE","FINE"))
    exported=attr("exported",0x01010010,0x12,0)
    init=node("provider",named("io.github.hamzaetth.insights.Init"),exported,attr("authorities",0x01010018,3,string(package+".insights.init")))
    activity=node("activity",attr("theme",0x01010000,1,16974376),named("io.github.hamzaetth.insights.InsightsActivity"),exported)
    blocks=[]
    changed=set()
    while pos<len(data):
        tag,hdr,size=read(data,"HHI",pos)
        b=bytearray(data[pos:pos+size]);pos+=size
        if tag==0x102:
            key=names[read(b,'I',20)[0]]
            if key=="application":
                blocks.append(permissions)
                blocks.append(b);blocks.append(init+activity);changed.add(key)
                continue
            if key=="manifest":
                for i in range(read(b,"H",28)[0]):
                    start=36+20*i
                    a=names[read(b,"I",start+4)[0]]
                    if a=="versionCode":
                        struct.pack_into("<I",b,start+16,code);changed.add(a)
                    if a=="versionName":
                        v=string(version)
                        struct.pack_into("<I",b,start+8,v)
                        struct.pack_into("<I",b,start+16,v);changed.add(a)
        blocks.append(b)
    assert changed=={"application","versionCode","versionName"}
    pool=bytearray();offsets=[]
    for n in names:
        offsets.append(len(pool));raw=n.encode("utf-16le")
        pool+=pack("H",len(raw)//2)+raw+b"\0\0"
    pool+=bytes(-len(pool)%4)
    header=pack("5I",len(names),0,0,28+4*len(names),0)
    poolchunk=chunk(1,28,header+pack("I"*len(names),*offsets)+pool)
    return chunk(3,8,poolchunk+chunk(0x180,8,pack("I"*len(ids),*ids))+b"".join(blocks))
