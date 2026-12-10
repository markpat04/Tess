import re,shutil,hashlib,glob,os
SHA={'84d00db4ac3523cc387ec230c3fc6f5a':'056251448f3e','647908ad7a34ffb2f1c523685b10a69f':'3dd4f1e9446a','5232528922b8f12ffe3bdbcf330513e0':'066a45adfaaf','54e81e40288023e53a151da11ec630cd':'68adea147b08','d2a61784af81765280ef1f68a9cabd9a':'bec6a21ffc39','7fa93f30d6141959b9a6237f4c988974':'7c85975b5b80','578245349a59cddccafbfdfe3efde820':'abd62b0d2c31','8b6b07740d33951881b4f44e80f907a9':'2cb81026a0c1','ad19623d3ea5d03f9ba0460b25695110':'6063655ef611','55b59e9f38ac82fedaf473fe2b2c34dc':'61bd17c20600',
'73d2def28b300562fff5132a246aaf83':'90461211a649','26a56576f392636762372b1cc454b788':'751cdb1bfa05','a1cbe73b4730344ad0d425c838588951':'6674e9d0563d','4eaa9fa5b9a835791b964992b8e09227':'775c9ff7b952','844b0e69f743d57edaa356ba6a9a7358':'47e1b92b9af8','c1c86d26180857f16c393d0d6682a699':'72e856bb9bd0','1d67a9732ee66e21ecaad01cb83c1db8':'e2b37da0fa68','01a3fcaee2e3ef5502d9503e7ce72ada':'fa9f50cc3958','047c091562d7f81e38c6f49441c09829':'2177dedaec6b','c644aa98dc97ae7a77f81e57d8054005':'56ee42f478d2','2059715fc71de9afa3b1e90bbc164577':'dae328893ef5','79941ea3c96b6f26c4b64d1fe809ac1f':'c11a80376dfc',
'2bac4654ea329b997808b5438755eece':'b0cc6f4a5b7d','566949dbb54cf597cd67706a047f4718':'08f0bd40fedd','6f6cd253934493e217dc6e2ba5dddbd3':'76cf78435c50','735672093e2601357a7b7da8ec21a772':'404f8f07590','178b6dfcebb168b38741c6e10bd33030':'480b699be1c4','ac2c944c22b2125073107acaeb03a793':'940c727cbcec','4ff5187911a5d46b5052acb6bc4e520a':'163dfa06ce37','b47c4e9715886eb5ea86d94314e40c81':'ce90826d24b4','e833c62c3b3e358fd1aa704a7f688cc0':'73fac2b1b7a7','fd115b0a6982345689da23e8de9f199f':'ea53a91d43b1','713c77dd7ef95b0c5d5edb9c657bd106':'9c2542881c3e','dcdbbf22e22eec10fea01677e5757a3d':'823634cac0bd','366740e90f8fe59f471d9e9764b1e637':'967049979239','0fc755d89625a3abbfd8aab76a45cce9':'ecdb27ce4ea3'}
loc={}
for f in glob.glob('/home/claude/**/*.webp',recursive=True):
    if '/site/' in f: continue
    loc.setdefault(hashlib.sha256(open(f,'rb').read()).hexdigest(),f)
NAME={}
for bid,h in SHA.items():
    m=[v for k,v in loc.items() if k.startswith(h)]
    assert m,(bid,h)
    shutil.copy(m[0],f'/home/claude/site/img/{bid[:10]}.webp'); NAME[bid]=f'img/{bid[:10]}.webp'
PAGES={'Home':'index.html','Flow':'flow.html','Graph':'graph.html','Settings':'settings.html'}
for pg,out in PAGES.items():
    s=open(f'/home/claude/combo/project/{pg}.dc.html',encoding='utf-8').read()
    s=re.sub(r"/_blob/([0-9a-f]{32})",lambda m:NAME[m.group(1)],s)
    s=re.sub(r"'/_blob/' \+ \(__T\.acc === 'blue' \? '([0-9a-f]{32})' : '([0-9a-f]{32})'\)",lambda m:f"(__T.acc === 'blue' ? '{NAME[m.group(1)]}' : '{NAME[m.group(2)]}')",s)
    assert '_blob' not in s,pg
    for p2,o2 in PAGES.items(): s=s.replace(f'{p2}.dc.html',o2)
    title=re.search(r'<title>(.*?)</title>',s).group(1)
    helm=s[s.index('<helmet>')+8:s.index('</helmet>')]
    body=s[s.index('</helmet>')+9:s.index('</x-dc>')]
    js=s[s.index('data-dc-script'):]; js=js[js.index('>')+1:js.index('</script>')]
    html=f'''<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<title>{title}</title>
<style>html,body{{margin:0;background:#0d0d0f}}#stage{{min-height:100vh;display:flex;align-items:center;justify-content:center}}#root{{width:390px;height:844px;position:relative;overflow:hidden;border-radius:44px;box-shadow:0 30px 80px rgba(0,0,0,.5)}}@media (max-width:500px){{#stage{{display:block}}#root{{border-radius:0;box-shadow:none;transform-origin:0 0}}}}</style>
{helm}
<script src="preact.umd.js"></script><script src="runtime.js"></script>
</head><body><div id="stage"><div id="root"></div></div>
<template id="T">{body}</template>
<script>
{js}
DCRun(Component);
</script></body></html>'''
    open(f'/home/claude/site/{out}','w',encoding='utf-8').write(html)
print('ok',len(NAME))
