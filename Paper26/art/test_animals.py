import sys; sys.path.insert(0,'/home/claude/petcraft/Paper26')
from pathlib import Path
from art.core import *
from art import species as S
out=Path(sys.argv[1])
for k in S.SPECIES:
    for c in range(S.colors(k)):
        ms=[]
        for pose in S.POSES:
            r=S.build(k,c,pose); m=Model(f'pal_{k}_{c}_{pose}'); m.add(r.boxes); ms.append(m)
        export(ms,f'pal_{k}_{c}',out)
    write_item(out,f'pal_{k}',select(0,[(str(c),select(1,[(p,m_ref(f'pal_{k}_{c}_{p}')) for p in S.POSES])) for c in range(S.colors(k))]))
print('ok')
