import gzip,struct,sys,collections
def parse(b):
    p=[0]
    def rd(n):
        v=b[p[0]:p[0]+n];p[0]+=n;return v
    def name():
        l=struct.unpack('>H',rd(2))[0];return rd(l).decode('utf8','replace')
    def pay(t):
        if t==1:return struct.unpack('>b',rd(1))[0]
        if t==2:return struct.unpack('>h',rd(2))[0]
        if t==3:return struct.unpack('>i',rd(4))[0]
        if t==4:return struct.unpack('>q',rd(8))[0]
        if t==5:return struct.unpack('>f',rd(4))[0]
        if t==6:return struct.unpack('>d',rd(8))[0]
        if t==7:n=struct.unpack('>i',rd(4))[0];return rd(n)
        if t==8:return name()
        if t==9:
            et=rd(1)[0];n=struct.unpack('>i',rd(4))[0];return [pay(et) for _ in range(n)]
        if t==10:
            d={}
            while True:
                tt=rd(1)[0]
                if tt==0:return d
                k=name();d[k]=pay(tt)
        if t==11:n=struct.unpack('>i',rd(4))[0];return struct.unpack('>%di'%n,rd(4*n))
        if t==12:n=struct.unpack('>i',rd(4))[0];return struct.unpack('>%dq'%n,rd(8*n))
        raise Exception(t)
    t=rd(1)[0];name();return pay(t)
if __name__=='__main__':
    d=parse(gzip.open(sys.argv[1]).read())
    print({k:(v if not isinstance(v,(bytes,list,tuple)) else (type(v).__name__,len(v))) for k,v in d.items()})
    B=d['Blocks'];D=d['Data'];c=collections.Counter((B[i],D[i]&15) for i in range(len(B)))
    for k,v in sorted(c.items()):print(k,v)
    print('entities',[e.get('id') for e in d.get('Entities',[])][:40])
    print('tiles',collections.Counter(e.get('id') for e in d.get('TileEntities',[])))
