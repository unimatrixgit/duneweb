import java.nio.file.*;import java.security.*;import java.util.*;import java.util.zip.*;import org.objectweb.asm.*;import org.objectweb.asm.tree.*;
/** Adds native planting restrictions to the exact live Arrakis plugin; never replaces its terrain/ecology. */
public final class PatchArrakisPlants {
 public static void main(String[] args)throws Exception{
  var source=Path.of(args[0]);var compiled=Path.of(args[1]);var target=Path.of(args[2]);if(Files.exists(target))throw new IllegalStateException("Output exists");
  String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(source)));if(!hash.equals("d412682b6b168e96820690faac353fbc03a6c4ff1f68e39cd8ab45ca21ad5c3d"))throw new IllegalStateException("Arrakis live plugin changed");
  var entries=new LinkedHashMap<String,byte[]>();try(var in=new ZipInputStream(Files.newInputStream(source))){for(ZipEntry e;(e=in.getNextEntry())!=null;)if(entries.put(e.getName(),in.readAllBytes())!=null)throw new IllegalStateException("Duplicate entry");}
  var original=new LinkedHashMap<>(entries);String root="com/example/duneterrain/",main=root+"DuneTerrain.class",plants=root+"NativePlants.class";if(entries.containsKey(plants))throw new IllegalStateException("Plant policy already exists");
  var node=new ClassNode();new ClassReader(entries.get(main)).accept(node,0);var before=new HashMap<String,byte[]>();for(var m:node.methods)before.put(m.name+m.desc,PatchPlanetProfiles.methodBytes(m));int edits=0;
  for(var m:node.methods)if(m.name.equals("onEnable")&&m.desc.equals("()V")){
   var code=new InsnList();code.add(new MethodInsnNode(Opcodes.INVOKESTATIC,"org/bukkit/Bukkit","getPluginManager","()Lorg/bukkit/plugin/PluginManager;",false));code.add(new TypeInsnNode(Opcodes.NEW,root+"NativePlants"));code.add(new InsnNode(Opcodes.DUP));code.add(new MethodInsnNode(Opcodes.INVOKESPECIAL,root+"NativePlants","<init>","()V",false));code.add(new VarInsnNode(Opcodes.ALOAD,0));code.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE,"org/bukkit/plugin/PluginManager","registerEvents","(Lorg/bukkit/event/Listener;Lorg/bukkit/plugin/Plugin;)V",true));m.instructions.insert(code);m.maxStack=Math.max(4,m.maxStack);edits++;
  }
  if(edits!=1)throw new IllegalStateException("Missing exact activation hook");var out=new ClassWriter(0);node.accept(out);entries.put(main,out.toByteArray());entries.put(plants,Files.readAllBytes(compiled.resolve(plants)));
  var verify=new ClassNode();new ClassReader(entries.get(main)).accept(verify,0);for(var m:verify.methods)if(!m.name.equals("onEnable")&&!Arrays.equals(before.get(m.name+m.desc),PatchPlanetProfiles.methodBytes(m)))throw new IllegalStateException("Unrelated method changed");
  String yml=new String(entries.get("plugin.yml"),java.nio.charset.StandardCharsets.UTF_8);if(!yml.contains("version: 1.0.12-arrakeen1-ecology1"))throw new IllegalStateException("Descriptor changed");entries.put("plugin.yml",yml.replace("version: 1.0.12-arrakeen1-ecology1","version: 1.0.12-arrakeen1-ecology1-plants1").getBytes(java.nio.charset.StandardCharsets.UTF_8));
  for(var e:original.entrySet())if(!Set.of(main,"plugin.yml").contains(e.getKey())&&!Arrays.equals(e.getValue(),entries.get(e.getKey())))throw new IllegalStateException("Unrelated entry changed");
  try(var zip=new ZipOutputStream(Files.newOutputStream(target,StandardOpenOption.CREATE_NEW))){for(var e:entries.entrySet()){var z=new ZipEntry(e.getKey());z.setTime(0);zip.putNextEntry(z);zip.write(e.getValue());zip.closeEntry();}}
  System.out.println("Preserved all Arrakis generation/ecology entries and unrelated methods: "+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(target))));
 }
}
