from b import *
target=next(P('.').glob('Botanic*.jar'))
javacp=str(target)+';'+cp
P('checked').mkdir(exist_ok=True)
res=subprocess.run([j/'java.exe','-cp','.','CompileTests',javacp])
if res.returncode:sys.exit(1)
for t in sorted(P('src/test').rglob('*.java')):
 res=subprocess.run([j/'java.exe','-ea','-cp','checked;'+javacp,'dev.bt.'+t.stem],capture_output=True)
 print(t.stem,res.returncode,(res.stderr or res.stdout)[:200],flush=True)
