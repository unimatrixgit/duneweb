import java.nio.file.*;import java.security.*;import java.util.*;import java.util.zip.*;import org.objectweb.asm.*;import org.objectweb.asm.tree.*;
/** Preserve the exact live Core, adding cold to its existing exposure loop. */
public final class PatchOrdosCold {
 public static void main(String[] args)throws Exception{
  Path source=Path.of(args[0]),compiled=Path.of(args[1]),target=Path.of(args[2]);
  String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(source)));
  if(!hash.equals("58ca17f361c21c3f5b8e40d7a5938036a439ac9b092d88e66ccf8de76e90fece")||Files.exists(target))throw new IllegalStateException("Unexpected input or existing output");
  var entries=new LinkedHashMap<String,byte[]>();try(var zip=new ZipInputStream(Files.newInputStream(source))){for(ZipEntry e;(e=zip.getNextEntry())!=null;)entries.put(e.getName(),zip.readAllBytes());}var before=new LinkedHashMap<>(entries);
  String root="com/example/dunerealms/",main=root+"DuneCore.class";var node=new ClassNode();new ClassReader(entries.get(main)).accept(node,0);var methods=new HashMap<String,byte[]>();int edits=0;
  if(node.fields.stream().noneMatch(f->f.name.equals("ordosCloakedArmor"))||node.methods.stream().noneMatch(m->m.name.equals("wearingStillsuit")))throw new IllegalStateException("Stillsuit contract changed");
  for(var m:node.methods){methods.put(m.name+m.desc,PatchPlanetProfiles.methodBytes(m));if(Set.of("checkArrakisSun","onDisable").contains(m.name)&&m.desc.equals("()V")){var code=new InsnList();code.add(new VarInsnNode(Opcodes.ALOAD,0));code.add(new MethodInsnNode(Opcodes.INVOKESTATIC,root+"OrdosCold",m.name.equals("onDisable")?"close":"tick","(Lorg/bukkit/plugin/java/JavaPlugin;)V",false));m.instructions.insert(code);m.maxStack=Math.max(1,m.maxStack);edits++;}}
  if(edits!=2)throw new IllegalStateException("Exposure hook count changed");var out=new ClassWriter(0);node.accept(out);entries.put(main,out.toByteArray());
  var verify=new ClassNode();new ClassReader(entries.get(main)).accept(verify,0);for(var m:verify.methods)if(!Set.of("checkArrakisSun","onDisable").contains(m.name)&&!Arrays.equals(methods.get(m.name+m.desc),PatchPlanetProfiles.methodBytes(m)))throw new IllegalStateException("Unrelated method changed");
  try(var files=Files.list(compiled.resolve(root))){for(var file:files.filter(f->f.getFileName().toString().matches("OrdosCold(?:\\$[A-Za-z0-9]+)?\\.class")).toList())entries.put(root+file.getFileName(),Files.readAllBytes(file));}
  String yml=new String(entries.get("plugin.yml"),java.nio.charset.StandardCharsets.UTF_8);if(!yml.contains("version: 1.0.27-layout1-jobs1"))throw new IllegalStateException("Core descriptor changed");entries.put("plugin.yml",yml.replace("version: 1.0.27-layout1-jobs1","version: 1.0.27-layout1-jobs1-cold1").getBytes(java.nio.charset.StandardCharsets.UTF_8));
  for(var e:before.entrySet())if(!Set.of(main,"plugin.yml").contains(e.getKey())&&!Arrays.equals(e.getValue(),entries.get(e.getKey())))throw new IllegalStateException("Unrelated JAR entry changed");
  try(var zip=new ZipOutputStream(Files.newOutputStream(target,StandardOpenOption.CREATE_NEW))){for(var e:entries.entrySet()){var z=new ZipEntry(e.getKey());z.setTime(0);zip.putNextEntry(z);zip.write(e.getValue());zip.closeEntry();}}
  System.out.println("Preserved unrelated Core methods and entries; cold uses the existing exposure timer.");
 }
}
