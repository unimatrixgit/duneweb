import java.nio.file.*;import java.security.*;import java.util.*;import java.util.zip.*;
import org.objectweb.asm.*;import org.objectweb.asm.tree.*;
/** Exact live-version additive patch. No full rebuild of the specialised terrain plugin. */
public final class PatchPlanetProfiles {
 static final String ROOT="com/example/duneterrain/",LAND=ROOT+"TemperateLandscape",MAIN=ROOT+"DuneTerrain",GEN=MAIN+"$PlanetChunkGenerator",BIO=MAIN+"$PlanetBiomeProvider";
 static byte[] methodBytes(MethodNode m){var w=new ClassWriter(0);w.visit(65,1,"Check",null,"java/lang/Object",null);m.accept(w.visitMethod(m.access,m.name,m.desc,m.signature,m.exceptions.toArray(String[]::new)));w.visitEnd();return w.toByteArray();}
 static void field(InsnList list,String owner,String name,String desc){list.add(new VarInsnNode(Opcodes.ALOAD,0));list.add(new FieldInsnNode(Opcodes.GETFIELD,owner,name,desc));}
 static void load(InsnList list,int opcode,int index){list.add(new VarInsnNode(opcode,index));}
 static byte[] patch(byte[] bytes,String name,Path compiled)throws Exception{
  var node=new ClassNode();new ClassReader(bytes).accept(node,0);var before=new HashMap<String,byte[]>();var touched=new HashSet<String>();for(var m:node.methods)before.put(m.name+m.desc,methodBytes(m));
  for(var m:node.methods){
   var h=new InsnList();boolean generate=name.equals(GEN)&&m.name.equals("generateNoise"),biome=name.equals(BIO)&&m.name.equals("getBiome"),biomes=name.equals(BIO)&&m.name.equals("getBiomes");
   if(name.equals(MAIN)&&m.name.equals("onEnable")){load(h,Opcodes.ALOAD,0);h.add(new MethodInsnNode(Opcodes.INVOKESTATIC,ROOT+"PlanetMobs","start","(Lorg/bukkit/plugin/Plugin;)V",false));}
   else if(generate||biome||biomes){
    var resume=new LabelNode();field(h,name,"planet","Ljava/lang/String;");h.add(new MethodInsnNode(Opcodes.INVOKESTATIC,LAND,"enabled","(Ljava/lang/String;)Z",false));h.add(new JumpInsnNode(Opcodes.IFEQ,resume));
    if(generate){
     load(h,Opcodes.ALOAD,1);load(h,Opcodes.ALOAD,2);load(h,Opcodes.ILOAD,3);load(h,Opcodes.ILOAD,4);load(h,Opcodes.ALOAD,5);field(h,name,"planet","Ljava/lang/String;");h.add(new MethodInsnNode(Opcodes.INVOKESTATIC,LAND,"generate","(Lorg/bukkit/generator/WorldInfo;Ljava/util/Random;IILorg/bukkit/generator/ChunkGenerator$ChunkData;Ljava/lang/String;)V",false));
     load(h,Opcodes.ALOAD,0);load(h,Opcodes.ALOAD,5);load(h,Opcodes.ALOAD,2);h.add(new LdcInsnNode("planets."));field(h,name,"planet","Ljava/lang/String;");h.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,"java/lang/String","concat","(Ljava/lang/String;)Ljava/lang/String;",false));h.add(new LdcInsnNode("."));h.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,"java/lang/String","concat","(Ljava/lang/String;)Ljava/lang/String;",false));
     load(h,Opcodes.ALOAD,1);h.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE,"org/bukkit/generator/WorldInfo","getMinHeight","()I",true));load(h,Opcodes.ALOAD,1);h.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE,"org/bukkit/generator/WorldInfo","getMaxHeight","()I",true));h.add(new InsnNode(Opcodes.ICONST_1));h.add(new InsnNode(Opcodes.ISUB));h.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,name,"placeOres","(Lorg/bukkit/generator/ChunkGenerator$ChunkData;Ljava/util/Random;Ljava/lang/String;II)V",false));h.add(new InsnNode(Opcodes.RETURN));
    }else if(biome){load(h,Opcodes.ALOAD,1);load(h,Opcodes.ILOAD,2);load(h,Opcodes.ILOAD,3);load(h,Opcodes.ILOAD,4);field(h,name,"planet","Ljava/lang/String;");h.add(new MethodInsnNode(Opcodes.INVOKESTATIC,LAND,"biome","(Lorg/bukkit/generator/WorldInfo;IIILjava/lang/String;)Lorg/bukkit/block/Biome;",false));h.add(new InsnNode(Opcodes.ARETURN));}
    else{field(h,name,"planet","Ljava/lang/String;");h.add(new MethodInsnNode(Opcodes.INVOKESTATIC,LAND,"biomes","(Ljava/lang/String;)Ljava/util/List;",false));h.add(new InsnNode(Opcodes.ARETURN));}
    h.add(resume);h.add(new FrameNode(Opcodes.F_SAME,0,null,0,null));
   }else continue;
   m.instructions.insert(h);m.maxStack=Math.max(m.maxStack,9);touched.add(m.name+m.desc);
  }
  if(name.equals(GEN)){
   var additions=new ClassNode();new ClassReader(Files.readAllBytes(compiled.resolve(name+".class"))).accept(additions,0);
   for(var m:additions.methods)if(Set.of("shouldGenerateStructures","shouldGenerateDecorations","shouldGenerateMobs","shouldGenerateCaves","generateCaves","getBaseHeight").contains(m.name)){if(before.containsKey(m.name+m.desc))throw new IllegalStateException("Native generation override already exists");node.methods.add(m);touched.add(m.name+m.desc);}
  }
  int expected=name.equals(MAIN)?1:name.equals(GEN)?7:2;if(touched.size()!=expected)throw new IllegalStateException("Unexpected hook count: "+name);
  var out=new ClassWriter(0);node.accept(out);byte[] result=out.toByteArray();var verify=new ClassNode();new ClassReader(result).accept(verify,0);for(var m:verify.methods)if(!touched.contains(m.name+m.desc)&&!Arrays.equals(before.get(m.name+m.desc),methodBytes(m)))throw new IllegalStateException("Unrelated method changed: "+m.name);return result;
 }
 public static void main(String[] args)throws Exception{
  var source=Path.of(args[0]);var compiled=Path.of(args[1]);var output=Path.of(args[2]);if(Files.exists(output))throw new IllegalStateException("Output exists");String sha=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(source)));if(!sha.equals("e297759566aa7bcc4986cadef6a9651198b93ab3a557d68ed5aa1c40f962b5fd"))throw new IllegalStateException("Live terrain changed");
  var entries=new LinkedHashMap<String,byte[]>();try(var in=new ZipInputStream(Files.newInputStream(source))){for(ZipEntry e;(e=in.getNextEntry())!=null;)if(entries.put(e.getName(),in.readAllBytes())!=null)throw new IllegalStateException("Duplicate JAR entry");}var baseline=new LinkedHashMap<>(entries);
  for(String name:List.of(MAIN,GEN,BIO))entries.put(name+".class",patch(entries.get(name+".class"),name,compiled));
  try(var paths=Files.list(compiled.resolve(ROOT))){for(var p:paths.filter(p->p.getFileName().toString().matches("(?:TemperateLandscape|PlanetMobs|NativePlants|OceanAquifers)(?:\\$[A-Za-z0-9]+)?\\.class")).toList()){String name=ROOT+p.getFileName();if(entries.containsKey(name))throw new IllegalStateException("Duplicate addon");entries.put(name,Files.readAllBytes(p));}}
  String descriptor=new String(entries.get("plugin.yml"),java.nio.charset.StandardCharsets.UTF_8);if(!descriptor.contains("version: 1.0.12\r\n")&&!descriptor.contains("version: 1.0.12\n"))throw new IllegalStateException("Unexpected terrain descriptor");entries.put("plugin.yml",descriptor.replace("version: 1.0.12","version: 1.0.12-planets9").getBytes(java.nio.charset.StandardCharsets.UTF_8));
  for(var e:baseline.entrySet())if(!Set.of(MAIN+".class",GEN+".class",BIO+".class","plugin.yml").contains(e.getKey())&&!Arrays.equals(e.getValue(),entries.get(e.getKey())))throw new IllegalStateException("Unrelated entry changed");
  try(var zip=new ZipOutputStream(Files.newOutputStream(output,StandardOpenOption.CREATE_NEW))){for(var e:entries.entrySet()){var entry=new ZipEntry(e.getKey());entry.setTime(0);zip.putNextEntry(entry);zip.write(e.getValue());zip.closeEntry();}}
  System.out.println("Preserved all unrelated entries, methods and native ore placement. SHA256 "+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(output))));
 }
}
