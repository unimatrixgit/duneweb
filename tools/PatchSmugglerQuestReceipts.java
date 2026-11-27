import java.nio.file.*;import java.security.*;import java.util.*;import java.util.zip.*;import java.nio.charset.StandardCharsets;import org.objectweb.asm.*;import org.objectweb.asm.tree.*;

/** Exact reviewed DuneNPC binary, preserving all existing native contract code. */
public final class PatchSmugglerQuestReceipts {
 private static final String ROOT="com/example/dunenpc/Smugglers",CONTRACT=ROOT+"$Contract",BRIDGE="com/example/dunenpc/SmugglerQuestBridge";
 private static AbstractInsnNode previous(AbstractInsnNode i){do{i=i.getPrevious();}while(i!=null&&i.getOpcode()<0);return i;}
 private static MethodInsnNode method(int opcode,String owner,String name,String desc,boolean itf){return new MethodInsnNode(opcode,owner,name,desc,itf);}
 public static void main(String[] args)throws Exception{
  Path input=Path.of(args[0]),classes=Path.of(args[1]),output=Path.of(args[2]);String expected=args[3];if(Files.exists(output)||!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(input))).equals(expected))throw new IllegalStateException("Baseline or output changed");
  var entries=new LinkedHashMap<String,byte[]>();try(var stream=new ZipInputStream(Files.newInputStream(input))){for(ZipEntry e;(e=stream.getNextEntry())!=null;)entries.put(e.getName(),stream.readAllBytes());}
  var node=new ClassNode();new ClassReader(entries.get(ROOT+".class")).accept(node,0);
  var deliver=node.methods.stream().filter(m->m.name.equals("deliver")&&m.desc.equals("(Lorg/bukkit/entity/Player;Lorg/bukkit/entity/Entity;L"+CONTRACT+";)V")).findFirst().orElseThrow();
  var cargo=node.methods.stream().filter(m->m.name.equals("cargo")&&m.desc.equals("(Lorg/bukkit/inventory/ItemStack;Ljava/lang/String;)Z")).findFirst().orElseThrow();
  AbstractInsnNode finalReturn=null,refundAmount=null,refundBranch=null;boolean saved=false,paid=false,surrender=false,reported=false;
  for(var i:deliver.instructions.toArray()){
   if(i.getOpcode()==Opcodes.RETURN)finalReturn=i;
   if(i instanceof MethodInsnNode m){if(m.name.equals("save")&&m.owner.equals(ROOT))saved=true;if(m.name.equals("transactionSuccess"))paid=true;if(m.name.equals("setStorageContents"))surrender=true;if(m.name.equals("reportSmuggling"))reported=true;
    if(m.owner.equals(CONTRACT)&&m.name.equals("amount")&&previous(i) instanceof VarInsnNode a&&a.var==3&&previous(a) instanceof FieldInsnNode f&&f.owner.equals("org/bukkit/Material")&&f.name.equals("BUCKET"))refundAmount=i;
    if(m.name.equals("equals")&&previous(i) instanceof LdcInsnNode l&&"water".equals(l.cst)&&i.getNext() instanceof JumpInsnNode j&&j.getOpcode()==Opcodes.IFEQ)refundBranch=j;
   }
  }
  if(finalReturn==null||refundAmount==null||refundBranch==null||!saved||!paid||!surrender||!reported)throw new IllegalStateException("Reviewed delivery layout changed");
  // New native-water carrier: it surrenders one finite source, but cannot mint a bucket.
  var accept=new InsnList();var original=new LabelNode();accept.add(new VarInsnNode(Opcodes.ALOAD,1));accept.add(new VarInsnNode(Opcodes.ALOAD,2));accept.add(method(Opcodes.INVOKESTATIC,BRIDGE,"spongeCargo","(Lorg/bukkit/inventory/ItemStack;Ljava/lang/String;)Z",false));accept.add(new JumpInsnNode(Opcodes.IFEQ,original));accept.add(new InsnNode(Opcodes.ICONST_1));accept.add(new InsnNode(Opcodes.IRETURN));accept.add(original);cargo.instructions.insertBefore(cargo.instructions.getFirst(),accept);
  // Existing water refund is only owed for old finite buckets actually surrendered.
  var branch=(JumpInsnNode)refundBranch;var skipEmpty=new InsnList();skipEmpty.add(new VarInsnNode(Opcodes.ALOAD,4));skipEmpty.add(new VarInsnNode(Opcodes.ALOAD,5));skipEmpty.add(method(Opcodes.INVOKESTATIC,BRIDGE,"legacyRefund","([Lorg/bukkit/inventory/ItemStack;[Lorg/bukkit/inventory/ItemStack;)I",false));skipEmpty.add(new JumpInsnNode(Opcodes.IFEQ,branch.label));deliver.instructions.insert(refundBranch,skipEmpty);
  AbstractInsnNode previousAmount=previous(refundAmount);deliver.instructions.remove(previousAmount);var count=new InsnList();count.add(new VarInsnNode(Opcodes.ALOAD,4));count.add(new VarInsnNode(Opcodes.ALOAD,5));count.add(method(Opcodes.INVOKESTATIC,BRIDGE,"legacyRefund","([Lorg/bukkit/inventory/ItemStack;[Lorg/bukkit/inventory/ItemStack;)I",false));deliver.instructions.insertBefore(refundAmount,count);deliver.instructions.remove(refundAmount);
  var hook=new InsnList();hook.add(new VarInsnNode(Opcodes.ALOAD,1));hook.add(new VarInsnNode(Opcodes.ALOAD,2));for(String[] accessor:new String[][]{{"commodity","()Ljava/lang/String;"},{"amount","()I"},{"source","()Ljava/util/UUID;"},{"x","()D"},{"z","()D"},{"expiresAt","()J"}}){hook.add(new VarInsnNode(Opcodes.ALOAD,3));hook.add(method(Opcodes.INVOKEVIRTUAL,CONTRACT,accessor[0],accessor[1],false));}
  hook.add(method(Opcodes.INVOKESTATIC,BRIDGE,"delivered","(Lorg/bukkit/entity/Player;Lorg/bukkit/entity/Entity;Ljava/lang/String;ILjava/util/UUID;DDJ)V",false));deliver.instructions.insertBefore(finalReturn,hook);
  // Existing contract camps remain meaningful distinct destinations, but their
  // traders no longer wander. Fixed named contacts can carry the same native marker.
  var mark=node.methods.stream().filter(m->m.name.equals("mark")&&m.desc.equals("(Lorg/bukkit/entity/WanderingTrader;)V")).findFirst().orElseThrow();int ai=0;for(var i:mark.instructions.toArray())if(i instanceof MethodInsnNode m&&m.name.equals("setAI")&&previous(i).getOpcode()==Opcodes.ICONST_1){mark.instructions.set(previous(i),new InsnNode(Opcodes.ICONST_0));ai++;}if(ai!=1)throw new IllegalStateException("Native trader AI layout changed");
  var roam=node.methods.stream().filter(m->m.name.equals("roam")&&m.desc.equals("(Lorg/bukkit/entity/WanderingTrader;)V")).findFirst().orElseThrow();roam.instructions.clear();roam.tryCatchBlocks.clear();if(roam.localVariables!=null)roam.localVariables.clear();roam.instructions.add(new VarInsnNode(Opcodes.ALOAD,1));roam.instructions.add(new InsnNode(Opcodes.ICONST_0));roam.instructions.add(method(Opcodes.INVOKEINTERFACE,"org/bukkit/entity/WanderingTrader","setAI","(Z)V",true));roam.instructions.add(new InsnNode(Opcodes.RETURN));
  var tagged=node.methods.stream().filter(m->m.name.equals("tagged")&&m.desc.equals("(Lorg/bukkit/entity/Entity;)Z")).findFirst().orElseThrow();int types=0;for(var i:tagged.instructions.toArray())if(i instanceof TypeInsnNode t&&t.getOpcode()==Opcodes.INSTANCEOF&&t.desc.equals("org/bukkit/entity/WanderingTrader")){t.desc="org/bukkit/entity/LivingEntity";types++;}if(types!=1)throw new IllegalStateException("Native service marker layout changed");
  questClick(node,"interact");
  var writer=new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);node.accept(writer);entries.put(ROOT+".class",writer.toByteArray());entries.put(BRIDGE+".class",Files.readAllBytes(classes.resolve(BRIDGE+".class")));
  String npc="com/example/dunenpc/DuneNPC.class";var navigator=new ClassNode();new ClassReader(entries.get(npc)).accept(navigator,0);questClick(navigator,"navigator");var npcWriter=new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);navigator.accept(npcWriter);entries.put(npc,npcWriter.toByteArray());
  String yaml=new String(entries.get("plugin.yml"),StandardCharsets.UTF_8);entries.put("plugin.yml",yaml.replaceFirst("(?m)^(version: [^\\r\\n]+)","$1-pol-receipts1").getBytes(StandardCharsets.UTF_8));
  try(var stream=new ZipOutputStream(Files.newOutputStream(output,StandardOpenOption.CREATE_NEW))){for(var e:entries.entrySet()){var zip=new ZipEntry(e.getKey());zip.setTime(0);stream.putNextEntry(zip);stream.write(e.getValue());stream.closeEntry();}}
  System.out.println("Reviewed DuneNPC delivery receipt and finite-water cargo patch: "+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(output))));
 }
 private static void questClick(ClassNode node,String name){var m=node.methods.stream().filter(v->v.name.equals(name)&&v.desc.equals("(Lorg/bukkit/event/player/PlayerInteractEntityEvent;)V")).findFirst().orElseThrow();var code=new InsnList();var original=new LabelNode();code.add(new VarInsnNode(Opcodes.ALOAD,1));code.add(method(Opcodes.INVOKESTATIC,BRIDGE,"questInteraction","(Lorg/bukkit/event/player/PlayerInteractEntityEvent;)Z",false));code.add(new JumpInsnNode(Opcodes.IFEQ,original));code.add(new InsnNode(Opcodes.RETURN));code.add(original);m.instructions.insertBefore(m.instructions.getFirst(),code);}
}
