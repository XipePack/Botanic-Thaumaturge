import os,subprocess,json,zipfile,sys,re
from pathlib import Path as P
p=P(os.environ['APPDATA'])/'PrismLauncher'
j=p/'java/java-runtime-epsilon/bin'
lib=p/'libraries'
cp=list(P('libs').glob('*.jar'))+[lib/f'net/neoforged/{a}/26.1.2.130/{a}-26.1.2.130{b}.jar' for a,b in [('minecraft-client-patched',''),('neoforge','-universal')]]
for m in ['net.neoforged/26.1.2.130','net.minecraft/26.1.2']:
 for x in json.load(open(p/('meta/'+m+'.json')))['libraries']:
  g,a,v,*c=x['name'].split(':')
  f=lib/g.replace('.','/')/a/v/('-'.join([a,v]+c)+'.jar')
  if f.is_file():cp.append(f)
cp=';'.join(map(str,cp))
src=P('src/main/java/dev/bt')
def javap(*args):
 return subprocess.run([j/'javap.exe','-classpath',cp,*args],stdout=subprocess.PIPE).stdout.decode(errors='replace')
if __name__=='__main__':
 if len(sys.argv)>1: print(javap(*sys.argv[1:]))
 else:
  P('args').write_text('-encoding UTF-8 -proc:none -Xmaxerrs 2500 -d classes -classpath "'+cp.replace(chr(92),'/')+'"\n'+'\n'.join(f.as_posix() for f in src.rglob('*.java')))
  with open('err','w') as log:subprocess.run([j/'javac.exe','-J-Duser.language=en','@args'],stderr=log)
  t=P('err').read_text(errors='replace')
  print(t[-170:])
