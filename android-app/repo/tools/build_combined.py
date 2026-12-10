import re,json
OLDL={'02f8983b6119fc18d7d44f7130464ad5':'84d00db4ac3523cc387ec230c3fc6f5a','054e1d214230e1f0ac7e243c246fe218':'647908ad7a34ffb2f1c523685b10a69f','060c1d059493dd2d1d6a8ab22254f02f':'5232528922b8f12ffe3bdbcf330513e0','114b2b9761e5a320ed3700e84ef18001':'54e81e40288023e53a151da11ec630cd','13ac1e38d91accc6ff768790b079d5ad':'d2a61784af81765280ef1f68a9cabd9a','17720c06753408e9e9f99a98991f3156':'7fa93f30d6141959b9a6237f4c988974','2d128dc27e3e3524bfcc8f1a77a1e42b':'578245349a59cddccafbfdfe3efde820','2eeaf38710a6ce6939cc6e5142f1be35':'8b6b07740d33951881b4f44e80f907a9','4a44b4ae601a1fc2a466403c3ec7c5c4':'ad19623d3ea5d03f9ba0460b25695110','72bc2e9d3f0f46cb12430466cae95a8f':'55b59e9f38ac82fedaf473fe2b2c34dc','7ad99b17e7fe78b0b0c027caa8e10423':'73d2def28b300562fff5132a246aaf83','7dc3d4ef8f8ec5bcafe59406636a25e4':'26a56576f392636762372b1cc454b788','a07aaf22f16d97f74ae292816657a690':'a1cbe73b4730344ad0d425c838588951','a218e99012b1b3b37eb1574ec1df36f6':'4eaa9fa5b9a835791b964992b8e09227','af33e5c0de27ed1ef90fbddb1527534c':'844b0e69f743d57edaa356ba6a9a7358','b8ad8773b89dd420a8f71e1363db2976':'c1c86d26180857f16c393d0d6682a699','bc77e5e9361ed64fc6e0fc1f2de042c0':'1d67a9732ee66e21ecaad01cb83c1db8','c98bade1a6ccf220a5e5414baf38e412':'01a3fcaee2e3ef5502d9503e7ce72ada','cbe15d53ba9745a16c0f13bf23e4a79b':'047c091562d7f81e38c6f49441c09829','da227db01495671774eb9f9fd90c5e6b':'c644aa98dc97ae7a77f81e57d8054005','e14d2726e8e4770863a053515f1c2141':'2059715fc71de9afa3b1e90bbc164577','ff9a9b926c88ae9502a5300dbcc13d75':'79941ea3c96b6f26c4b64d1fe809ac1f'}
OLDB={'e79a3e5dd54f80ed77f32103f9770643':'2bac4654ea329b997808b5438755eece','458c9a3a5595360e3d08a057f023b42e':'566949dbb54cf597cd67706a047f4718','ae41bd3e6f8f11d663073203e947b024':'6f6cd253934493e217dc6e2ba5dddbd3','3e55465993c5cee51e62418740508530':'735672093e2601357a7b7da8ec21a772','5902930959c2142eddc49eb96758866a':'178b6dfcebb168b38741c6e10bd33030','f88b99c9342c774dcfb4b18472645e45':'ac2c944c22b2125073107acaeb03a793','725a7f0085c97b7c51f984d90d995993':'4ff5187911a5d46b5052acb6bc4e520a','76374de2045a5b5162852ea91ca27c2d':'b47c4e9715886eb5ea86d94314e40c81','b4e0e5b675d003b811c18a71c03cfb29':'e833c62c3b3e358fd1aa704a7f688cc0','e855bc752c71f594235937d62640c527':'fd115b0a6982345689da23e8de9f199f','40f789fbd8f3703e302899253df40cea':'713c77dd7ef95b0c5d5edb9c657bd106','757ac57e01f229ef1462b467b217606a':'dcdbbf22e22eec10fea01677e5757a3d','fdcd20ddf6f4d1034f992cd38b14127c':'366740e90f8fe59f471d9e9764b1e637','e530dd8cbc7e14494f7b4e329c4fa148':'0fc755d89625a3abbfd8aab76a45cce9'}
LIME="{ a1:'#D4F55B', a1r:'212,245,91', a2:'#9DB83F', a3:'#FFDD61', a4:'#FF8A65', glow:'#FFFFFF', f1:'255,244,200', f2:'255,248,214', f3:'#5A4A10', f4:'#F2E3A8', f5:'120,90,0', c1:'#E8D9A8', c2:'#B89B5E' }"
BLUE="{ a1:'#8FA4FF', a1r:'143,164,255', a2:'#6E5BE6', a3:'#AEB9FF', a4:'#E08AD8', glow:'#8FA4FF', f1:'222,228,255', f2:'226,231,255', f3:'#22285E', f4:'#DCE2FF', f5:'40,50,140', c1:'#E3E7FA', c2:'#99A3CC' }"
VARS=['a1','a1r','a2','a3','a4','f1','f2','f3','f4','f5','c1','c2']
CSSMAP=[('#D4F55B','var(--a1)'),('#d4f55b','var(--a1)'),('rgba(212,245,91,','rgba(var(--a1r),'),('#9DB83F','var(--a2)'),('#FFDD61','var(--a3)'),('#FF8A65','var(--a4)'),
 ('rgba(255,244,200,','rgba(var(--f1),'),('rgba(255,248,214,','rgba(var(--f2),'),('#5A4A10','var(--f3)'),('#F2E3A8','var(--f4)'),('rgba(120,90,0,','rgba(var(--f5),'),('#E8D9A8','var(--c1)'),('#B89B5E','var(--c2)')]
LINKS=[('HomeFinal.dc.html','Home.dc.html'),('FlowFinal.dc.html','Flow.dc.html'),('GraphFinal.dc.html','Graph.dc.html'),('SettingsFinal.dc.html','Settings.dc.html')]
def parts(s):
    h0=s.index('<helmet>');h1=s.index('</helmet>');x1=s.index('</x-dc>')
    return s[:h0],s[h0:h1],s[h1:x1],s[x1:]
def themes_block(s):
    return re.search(r"this\.themes = \[.*?\n    \];",s,re.S).group(0)
def build(pg):
    L=open(f'src/{pg}L.html',encoding='utf-8').read(); B=open(f'src/{pg}B.html',encoding='utf-8').read()
    head,css,mk,tail=parts(L); _,cssB,mkB,tailB=parts(B)
    # --- CSS: blue overrides for lines that differ beyond simple colour swaps (Flow)
    extra=[]
    lc=css.split('\n'); bc=cssB.split('\n')
    if len(lc)==len(bc):
        for a,b in zip(lc,bc):
            a2=a
            for x,y in [('#D4F55B','#8FA4FF'),('rgba(212,245,91,','rgba(143,164,255,')]: a2=a2.replace(x,y)
            if a2!=b and re.match(r'\s*[.#a-zA-Z\[][^{]*\{',b):
                sel,rest=b.split('{',1); sels=','.join('.acc-blue '+x.strip() for x in sel.split(','))
                extra.append(sels+'{'+rest)
    for x,y in CSSMAP: css=css.replace(x,y)
    if extra: css=css.replace('</style>','\n'.join(extra)+'\n</style>',1)
    # --- markup
    for x,y in CSSMAP: mk=mk.replace(x,y)
    for x,y in LINKS: mk=mk.replace(x,y)
    # root div: add accent vars + class
    m=re.search(r'<div\b',mk); i=m.start()
    tag_end=mk.index('>',i); tag=mk[i:tag_end]
    style_vars=';'.join(f'--{v}:{{{{acc_{v}}}}}' for v in VARS)
    if 'style="' in tag: tag=tag.replace('style="','style="'+style_vars+';',1)
    else: tag+=f' style="{style_vars}"'
    if 'class="' in tag: tag=tag.replace('class="','class="{{accClass}} ',1)
    else: tag+=' class="{{accClass}}"'
    mk=mk[:i]+tag+mk[tag_end:]
    imgs={}
    if pg=='Home':
        la=re.findall(r'/_blob/([0-9a-f]+)',mk); lb=re.findall(r'/_blob/([0-9a-f]+)',mkB)
        assert len(la)==len(lb),(len(la),len(lb))
        cnt=[0]
        def rep(mm):
            k=cnt[0]; cnt[0]+=1; a=mm.group(1); b=lb[k]
            if b in OLDB:
                key=f'im{k}'; imgs[key]=(OLDL[a],OLDB[b]); return '{{'+key+'}}'
            return '/_blob/'+OLDL[a]
        mk=re.sub(r'/_blob/([0-9a-f]+)',rep,mk)
    # --- script
    js=tail
    tl=themes_block(L); tb=themes_block(B)
    il=[l for l in tl.split('\n') if "{ id:" in l]; ib=[l for l in tb.split('\n') if "{ id:" in l]
    il=[re.sub(r"\{ id:","{ acc: 'lime', id:",l.rstrip().rstrip(',')) for l in il]; ib=[re.sub(r"\{ id:","{ acc: 'blue', id:",l.rstrip().rstrip(',')) for l in ib]
    newt="this.themes = [\n"+',\n'.join(il+ib)+"\n    ];"
    js=js.replace(tl,newt,1)
    js=js.replace("'hx-theme'","'hx-theme-mix'")
    # JS colour literals -> runtime accent
    js=js.replace("'linear-gradient(135deg,#D4F55B,#9DB83F)'","('linear-gradient(135deg,'+window.__A.a1+','+window.__A.a2+')')")
    js=re.sub(r"'rgba\(212,245,91,([.\d]+)\)'",lambda m:"('rgba('+window.__A.a1r+',"+m.group(1)+")')",js)
    js=js.replace("'rgba(212,245,91,'","('rgba('+window.__A.a1r+',')")
    for x,k in [("'#D4F55B'",'a1'),("'#9DB83F'",'a2'),("'#FFDD61'",'a3'),("'#FF8A65'",'a4')]: js=js.replace(x,'window.__A.'+k)
    js=js.replace('stop-color="#FFFFFF"','stop-color="\'+window.__A.glow+\'"')
    # accent table + hook in renderVals
    js=js.replace('class Component extends DCLogic {','window.__ACC = { lime: '+LIME+', blue: '+BLUE+' };\nwindow.__A = window.__ACC.lime;\nclass Component extends DCLogic {',1)
    rv=js.index('renderVals() {')+len('renderVals() {')
    hook="\n    const __T = (this.themes || []).find((t) => t.id === (this.state && this.state.theme)) || (this.themes || [])[0] || {};\n    window.__A = window.__ACC[__T.acc === 'blue' ? 'blue' : 'lime'];\n    const __acc = { accClass: __T.acc === 'blue' ? 'acc-blue' : 'acc-lime', "+', '.join(f"acc_{v}: window.__A.{v}" for v in VARS)
    if imgs: hook+=', '+', '.join(f"{k}: '/_blob/' + (__T.acc === 'blue' ? '{b}' : '{a}')" for k,(a,b) in imgs.items())
    hook+=" };"
    js=js[:rv]+hook+js[rv:]
    # merge __acc into the object renderVals returns: wrap first 'return ' in renderVals body
    seg=js[rv:]; ri=seg.index('\n    return ')+5
    # find matching end of that return statement: assume it ends with '};\n  }' pattern of renderVals
    js=js[:rv]+seg[:ri]+'return Object.assign({}, __acc, '+seg[ri+7:]
    # close Object.assign: the return expression ends at the first "};\n  }" after it
    j=js.index('return Object.assign({}, __acc, ',rv); end=js.index(';\n  }',j)
    js=js[:end]+')'+js[end:]
    out=head+css+mk+js
    for x,y in LINKS: out=out.replace(x,y)
    out=re.sub(r'<title>[^<]*</title>',f'<title>AI Spend Tracker — {pg}</title>',out,1)
    open(f'project/{pg}.dc.html','w',encoding='utf-8').write(out)
    return extra,imgs
for pg in ['Home','Flow','Graph','Settings']:
    e,i=build(pg); print(pg,'css overrides',len(e),'img holes',len(i))
