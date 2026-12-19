import javax.tools.*;
import java.util.*;
import java.nio.file.*;
class CompilePort {
 public static void main(String[] args) throws Exception {
   JavaCompiler compiler=ToolProvider.getSystemJavaCompiler();
   StandardJavaFileManager files=compiler.getStandardFileManager(null,Locale.ENGLISH,java.nio.charset.StandardCharsets.UTF_8);
   var sources=Files.walk(Path.of("src/main/java")).filter(p->p.toString().endsWith(".java")).toList();
   var units=files.getJavaFileObjectsFromPaths(sources);
   boolean ok=compiler.getTask(null,files,null,List.of("-Xmaxerrs","1000","-proc:none","-d","compiled","-classpath",args[0]),null,units).call();
   System.out.println("Compiled "+sources.size()+" Java sources: "+ok);
   if(!ok)System.exit(1);
 }
}

