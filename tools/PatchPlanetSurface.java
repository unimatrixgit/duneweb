import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Extend exact installed terrain with surface rules while preserving world generation. */
public final class PatchPlanetSurface {
 public static void main(String[] args)throws Exception{
  Path input=Path.of(args[0]),classes=Path.of(args[1]),output=Path.of(args[2]);String expected=args[3],prefix="com/example/duneterrain/";
  if(Files.exists(output)||!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(input))).equals(expected))throw new IllegalStateException("Unexpected live plugin or existing output");
  var entries=new LinkedHashMap<String,byte[]>();try(var in=new ZipInputStream(Files.newInputStream(input))){for(ZipEntry e;(e=in.getNextEntry())!=null;)if(entries.put(e.getName(),in.readAllBytes())!=null)throw new IllegalStateException("Duplicate entry");}
  var before=new LinkedHashMap<>(entries);String main=prefix+"DuneTerrain.class";var type=new ClassNode();new ClassReader(entries.get(main)).accept(type,0);var methods=new HashMap<String,byte[]>();for(var method:type.methods)methods.put(method.name+method.desc,PatchArrakisEcology.methodBytes(method));
  int edits=0;
  for(var method:type.methods)if(method.name.equals("onEnable")&&method.desc.equals("()V")){
   var existing=new HashSet<String>();for(var instruction:method.instructions)if(instruction instanceof MethodInsnNode call&&call.name.equals("start"))existing.add(call.owner);
   if(existing.contains(prefix+"PlanetSoil"))throw new IllegalStateException("Surface rules already installed");
   var hook=new InsnList();
   for(String feature:List.of("TrailsBridge","PlanetSoil"))if(!existing.contains(prefix+feature)){hook.add(new VarInsnNode(Opcodes.ALOAD,0));hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC,prefix+feature,"start","(Lorg/bukkit/plugin/Plugin;)V",false));}
   method.instructions.insert(hook);method.maxStack=Math.max(method.maxStack,1);edits++;
  }
  if(edits!=1)throw new IllegalStateException("Missing activation hook");var writer=new ClassWriter(0);type.accept(writer);entries.put(main,writer.toByteArray());
  var verify=new ClassNode();new ClassReader(entries.get(main)).accept(verify,0);for(var method:verify.methods)if(!method.name.equals("onEnable")&&!Arrays.equals(methods.get(method.name+method.desc),PatchArrakisEcology.methodBytes(method)))throw new IllegalStateException("Unrelated method changed");
  var allowed=new HashSet<String>(Set.of(main,"plugin.yml"));
  for(String feature:List.of("TrailsBridge","PlanetSoil")){String name=prefix+feature+".class";byte[] data=Files.readAllBytes(classes.resolve(name));if(entries.containsKey(name)&&!Arrays.equals(entries.get(name),data))throw new IllegalStateException("Existing feature differs: "+feature);entries.put(name,data);allowed.add(name);}
  String descriptor=new String(entries.get("plugin.yml"),java.nio.charset.StandardCharsets.UTF_8);if(descriptor.contains("surface1"))throw new IllegalStateException("Already patched");entries.put("plugin.yml",descriptor.replaceAll("(?m)^(version: [^\\r\\n]+)","$1-surface1").getBytes(java.nio.charset.StandardCharsets.UTF_8));
  for(var entry:before.entrySet())if(!allowed.contains(entry.getKey())&&!Arrays.equals(entry.getValue(),entries.get(entry.getKey())))throw new IllegalStateException("Unrelated archive entry changed");
  try(var out=new ZipOutputStream(Files.newOutputStream(output,StandardOpenOption.CREATE_NEW))){for(var entry:entries.entrySet()){var next=new ZipEntry(entry.getKey());next.setTime(0);out.putNextEntry(next);out.write(entry.getValue());out.closeEntry();}}
  System.out.println("Preserved world generator and unrelated methods; SHA256 "+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(output))));
 }
}
