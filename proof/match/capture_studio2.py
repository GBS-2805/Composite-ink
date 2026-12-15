import subprocess, time, re, sys, os
ADB='/tmp/android-sdk/platform-tools/adb'
OUT=os.environ.get('PROOF_OUT','/workspace/chats/e9ee122671db3b1c011c85e1/ink-native/proof/match/after')
os.makedirs(OUT, exist_ok=True)
tabs=[('Import','import'),('Inspector','inspector'),('Colors','colors'),('Shapes','shapes'),('Styles','styles'),('Kits','kits'),('Blocks','blocks'),('Images','images'),('Export','export'),('Icons','icons'),('Plug-ins','plugins'),('Motion','motion'),('Layers','layers'),('Share','share'),('States','states'),('Settings','settings')]
known={t for t,_ in tabs}
def sh(*a): return subprocess.run([ADB,*a],capture_output=True).stdout
def dump():
    for _ in range(3):
        sh('shell','uiautomator','dump','/sdcard/ui.xml')
        xml=sh('shell','cat','/sdcard/ui.xml').decode('utf-8','ignore')
        out=[]
        for m in re.finditer(r'text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',xml):
            t,x1,y1,x2,y2=m.groups()
            if t.strip(): out.append((t.strip(),int(x1),int(y1),int(x2),int(y2)))
        if out: return out
        time.sleep(.3)
    return []
def find(nodes,label):
    for t,x1,y1,x2,y2 in nodes:
        if t==label and 700<=y1<=820: return (x1+x2)//2,(y1+y2)//2
    return None
def visible(nodes):
    return sorted({t for t,x1,y1,x2,y2 in nodes if t in known and 700<=y1<=820})
def studio():
    sh('shell','input','keyevent','4'); time.sleep(.7)
    sh('shell','input','tap','990','850'); time.sleep(1.3)
    sh('shell','input','tap','105','300'); time.sleep(1.3)
suffix=sys.argv[1] if len(sys.argv)>1 else 'dark'
labels=sys.argv[2:] or [t for t,_ in tabs]
for label in labels:
    nodes=dump(); pos=find(nodes,label); tries=0
    while not pos and tries<12:
        sh('shell','input','swipe','950','760','100','760','350'); time.sleep(.4)
        nodes=dump(); pos=find(nodes,label); tries+=1
    if not pos:
        print('MISS',label,'visible',visible(nodes),flush=True)
        studio(); continue
    sh('shell','input','tap',str(pos[0]),str(pos[1])); time.sleep(1.4)
    name=dict(tabs).get(label,label.lower().replace('-',''))
    p=os.path.join(OUT,name+'-'+suffix+'.png')
    open(p,'wb').write(sh('exec-out','screencap','-p'))
    print('OK',label,pos,'->',os.path.basename(p),flush=True)
    if label!='Import':
        studio()
