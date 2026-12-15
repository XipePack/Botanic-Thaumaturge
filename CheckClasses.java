import java.nio.file.*;
class CheckClasses {
 public static void main(String[] args) throws Exception {
 int count=0;
 for(var p:Files.walk(Path.of("compiled")).filter(p->p.toString().endsWith(".class")).toList()){
 var name=Path.of("compiled").relativize(p).toString().replace((char)92,'.').replace(".class","");
 try {var c=Class.forName(name,false,CheckClasses.class.getClassLoader());c.getDeclaredMethods();c.getDeclaredFields();count++;}
 catch(Throwable t){System.out.println(name+" "+t);}
 }
 System.out.println("Verified: "+count);
 }}
