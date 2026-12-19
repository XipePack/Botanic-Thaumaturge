from b import *
target=P('BotanicThaumaturge-0.18.0-mc26.1.2-NeoForge.jar')
javacp=str(target)+';'+cp
P('checked').mkdir(exist_ok=True)
res=subprocess.run([j/'java.exe','-cp','.','CompileTests',javacp])
if res.returncode:sys.exit(1)
failed=[]
for t in sorted(P('src/test').rglob('*.java')):
 res=subprocess.run([j/'java.exe','-ea','-cp','checked;'+javacp,'dev.bt.'+t.stem],capture_output=True)
 print(t.stem,res.returncode,(res.stderr or res.stdout)[:200],flush=True)
 if res.returncode:failed.append(t.stem)
if failed:sys.exit('Failed tests: '+', '.join(failed))
