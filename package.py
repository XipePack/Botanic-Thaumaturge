from b import *
import shutil
out=P('compiled')
out.mkdir(exist_ok=True)
with open('compile.log','w') as log:
 ret=subprocess.run([j/'java.exe','-cp','.','CompilePort',cp],stderr=log)
print('javac',ret.returncode)
if ret.returncode:sys.exit(1)
target=P('BotanicThaumaturge-0.17.0-mc26.1.2-NeoForge.jar')
with zipfile.ZipFile(target,'w',8) as z:
 for folder in [out,P('src/main/resources')]:
  for f in folder.rglob('*'):
   if f.is_file():z.write(f,f.relative_to(folder).as_posix())
print(target.stat().st_size)

