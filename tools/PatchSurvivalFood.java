import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Bounded food bridge/egg patches; preserve all other live classes and generation. */
public final class PatchSurvivalFood {
 public static void main(String[] args)throws Exception{
  String mode=args[0];Path source=Path.of(args[1]),classes=Path.of(args[2]),resources=Path.of(args[3]),target=Path.of(args[4]);String expected=args[5];
  if(Files.exists(target)||!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(source))).equals(expected))throw new IllegalStateException("Unexpected live plugin or existing output");
  var entries=new LinkedHashMap<String,byte[]>();try(var zip=new ZipInputStream(Files.newInputStream(source))){for(ZipEntry e;(e=zip.getNextEntry())!=null;)if(entries.put(e.getName(),zip.readAllBytes())!=null)throw new IllegalStateException("Duplicate archive entry");}var original=new LinkedHashMap<>(entries);var allowed=new HashSet<String>();
  if(mode.equals("jarvis")){
   String prefix="com/dunerealms/jarvis/",main=prefix+"JarvisTranslator.class";var type=new ClassNode();new ClassReader(entries.get(main)).accept(type,0);var methods=new HashMap<String,byte[]>();for(var method:type.methods)methods.put(method.name+method.desc,PatchArrakisEcology.methodBytes(method));int hooks=0;
   if(entries.containsKey(prefix+"SurvivalFoodRecipes.class"))throw new IllegalStateException("Food bridge already present");
   for(MethodNode method:type.methods)if(method.name.equals("onEnable")&&method.desc.equals("()V"))for(var instruction:method.instructions.toArray())if(instruction instanceof FieldInsnNode field&&field.getOpcode()==Opcodes.PUTFIELD&&field.owner.equals(prefix+"JarvisTranslator")&&field.name.equals("spiceBlocks")){
    var hook=new InsnList();hook.add(new TypeInsnNode(Opcodes.NEW,prefix+"SurvivalFoodRecipes"));hook.add(new InsnNode(Opcodes.DUP));hook.add(new VarInsnNode(Opcodes.ALOAD,0));hook.add(new VarInsnNode(Opcodes.ALOAD,0));hook.add(new FieldInsnNode(Opcodes.GETFIELD,prefix+"JarvisTranslator","itemMetadata","L"+prefix+"ItemMetadataOverlay;"));hook.add(new MethodInsnNode(Opcodes.INVOKESPECIAL,prefix+"SurvivalFoodRecipes","<init>","(Lorg/bukkit/plugin/Plugin;L"+prefix+"ItemMetadataOverlay;)V",false));hook.add(new InsnNode(Opcodes.POP));method.instructions.insert(instruction,hook);method.maxStack=Math.max(method.maxStack,4);hooks++;
   }
   if(hooks!=1)throw new IllegalStateException("Translator activation shape changed");var writer=new ClassWriter(0);type.accept(writer);entries.put(main,writer.toByteArray());var verify=new ClassNode();new ClassReader(entries.get(main)).accept(verify,0);for(var method:verify.methods)if(!method.name.equals("onEnable")&&!Arrays.equals(methods.get(method.name+method.desc),PatchArrakisEcology.methodBytes(method)))throw new IllegalStateException("Unrelated translator method changed");allowed.add(main);
   String addon=prefix+"SurvivalFoodRecipes.class";entries.put(addon,Files.readAllBytes(classes.resolve(addon)));allowed.add(addon);
   for(String name:List.of("item-templates.json","survival-food-recipes.json")){entries.put(name,Files.readAllBytes(resources.resolve(name)));allowed.add(name);}
   String descriptor=new String(entries.get("plugin.yml"),java.nio.charset.StandardCharsets.UTF_8);if(!descriptor.contains("version: 0.5.29"))throw new IllegalStateException("Unexpected translator version");entries.put("plugin.yml",descriptor.replace("version: 0.5.29","version: 0.5.30").getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }else if(mode.equals("terrain")){
   String name="com/example/duneterrain/JerboaMobs.class";if(!entries.containsKey(name))throw new IllegalStateException("Current fauna is missing");entries.put(name,Files.readAllBytes(classes.resolve(name)));allowed.add(name);
   String descriptor=new String(entries.get("plugin.yml"),java.nio.charset.StandardCharsets.UTF_8);if(!descriptor.contains("version: 1.0.12-arrakeen1-fauna3-trails1"))throw new IllegalStateException("Unexpected fauna version");entries.put("plugin.yml",descriptor.replace("version: 1.0.12-arrakeen1-fauna3-trails1","version: 1.0.12-arrakeen1-fauna4-trails1").getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }else throw new IllegalArgumentException("Unknown patch mode");
  allowed.add("plugin.yml");for(var entry:original.entrySet())if(!allowed.contains(entry.getKey())&&!Arrays.equals(entry.getValue(),entries.get(entry.getKey())))throw new IllegalStateException("Unrelated entry changed: "+entry.getKey());
  try(var zip=new ZipOutputStream(Files.newOutputStream(target,StandardOpenOption.CREATE_NEW))){for(var entry:entries.entrySet()){var item=new ZipEntry(entry.getKey());item.setTime(0);zip.putNextEntry(item);zip.write(entry.getValue());zip.closeEntry();}}
  System.out.println("Preserved unrelated live plugin entries. SHA256 "+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(target))));
 }
}
