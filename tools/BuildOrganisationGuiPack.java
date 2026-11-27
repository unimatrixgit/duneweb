import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;
import java.io.*;
/** Reproducible native inventory layout, preserving every existing pack entry. */
class BuildOrganisationGuiPack {
 static final int S=4;static final Color GOLD=Color.decode("#c7a75b"),LIGHT=Color.decode("#f6dc99");
 static Graphics2D draw(BufferedImage image){var g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);return g;}
 static void rect(Graphics2D g,int x,int y,int w,int h,Color fill){g.setColor(fill);g.fillRect(x*S,y*S,w*S,h*S);}
 static void label(Graphics2D g,String text,int cx,int y,int size,Color color){g.setFont(new Font(Font.MONOSPACED,Font.BOLD,size*S));g.setColor(color);g.drawString(text,cx*S-g.getFontMetrics().stringWidth(text)/2,y*S+g.getFontMetrics().getAscent());}
 static byte[] png(BufferedImage image)throws IOException{var out=new ByteArrayOutputStream();ImageIO.write(image,"png",out);return out.toByteArray();}
 static BufferedImage screen(Path root,int index)throws Exception{
  String[] titles={"IMPERIAL CODEX","CLAN COMMAND","COMPANY DIRECTORATE","POLITICAL OFFICE"};
  String[] art={"exchange-clan-recruitment-v1.png","exchange-clan-recruitment-v1.png","vaerkring-company-v1.png","political-small-council-v1.png"};
  var image=new BufferedImage(704,896,BufferedImage.TYPE_INT_ARGB);var g=draw(image);
  rect(g,0,0,176,222,Color.decode(index==2?"#092a30":"#0a2119"));
  BufferedImage scene=ImageIO.read(root.resolve("website/web/assets/"+art[index]).toFile());
  g.drawImage(scene,4*S,4*S,168*S,122*S,null);rect(g,4,4,168,122,new Color(2,22,index==2?30:16,215));
  g.setColor(GOLD);g.drawRect(0,0,703,887);g.drawRect(3*S,3*S,169*S,123*S);
  label(g,"J.A.R.V.I.S.",88,6,5,GOLD);label(g,titles[index],88,15,index==2?7:8,LIGHT);
  label(g,index==0?"ONE REGISTER · YOUR REALM":"CURRENT DEED · VERIFIED AUTHORITY",88,28,4,GOLD);
  String[][] labels=index==0?new String[][]{{"CLAN","COMPANY","POL"},{"MENTAT","TRANSPORT","HOUSE"}}:new String[][]{{"SET HOME","TRAVEL HOME","MEMBERS"},{"MOTD","MENTAT","WAR TRANSPORT"}};
  for(int r=0;r<2;r++)for(int c=0;c<3;c++){
   int x=8+c*54,y=50+r*36;rect(g,x,y,51,27,Color.decode(index==2?"#17444b":"#244535"));g.setColor(GOLD);g.drawRect(x*S,y*S,51*S,27*S);
   label(g,labels[r][c],x+25,y+10,labels[r][c].length()>10?4:5,LIGHT);
  }
  label(g,"BACK",18,113,5,GOLD);label(g,"CLOSE",157,113,5,GOLD);
  for(int y:new int[]{140,158,176,198})for(int x=8;x<170;x+=18){rect(g,x-1,y-1,18,18,Color.decode("#52604a"));rect(g,x,y,16,16,Color.decode("#0a1c17"));}
  g.dispose();return image;
 }
 public static void main(String[] args)throws Exception{
  Path root=Path.of(args[0]),base=Path.of(args[1]),output=Path.of(args[2]);
  String sha=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(base)));
  if(!sha.equals("b4ef61fe5c1e2da153a14e0999147d186cb42df5"))throw new IllegalArgumentException("Inspect the current pack before patching it");
  Map<String,byte[]> entries=new LinkedHashMap<>();try(var zip=new ZipInputStream(Files.newInputStream(base))){ZipEntry e;while((e=zip.getNextEntry())!=null){if(entries.put(e.getName(),zip.readAllBytes())!=null)throw new IOException("Duplicate ZIP entry");}}
  String fontPath="assets/dunerealms/font/house_selector.json",font=new String(entries.get(fontPath),java.nio.charset.StandardCharsets.UTF_8);int end=font.lastIndexOf(']');StringBuilder providers=new StringBuilder();
  for(int screen=0;screen<4;screen++){
   var image=screen(root,screen);Path preview=output.getParent().resolve("organisation-screen-"+screen+".png");Files.createDirectories(preview.getParent());ImageIO.write(image,"png",preview.toFile());
   for(int row=0;row<4;row++)for(int col=0;col<4;col++){
    String file="gui/organisations/screen-"+screen+"-"+row+"-"+col+".png";entries.put("assets/dunerealms/textures/"+file,png(image.getSubimage(col*176,row*224,176,224)));
    providers.append(",{\"type\":\"bitmap\",\"file\":\"dunerealms:").append(file).append("\",\"ascent\":").append(13-row*56).append(",\"height\":56,\"chars\":[\"\\u").append(String.format("%04x",0xe400+(16+screen)*16+row*4+col)).append("\"]}");
   }
  }
  entries.put(fontPath,(font.substring(0,end)+providers+font.substring(end)).getBytes(java.nio.charset.StandardCharsets.UTF_8));
  entries.put("assets/dunerealms/items/imperial_codex.json","{\"model\":{\"type\":\"minecraft:model\",\"model\":\"dunerealms:item/imperial_codex\"}}".getBytes());
  entries.put("assets/dunerealms/models/item/imperial_codex.json","{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"dunerealms:item/imperial_codex\"}}".getBytes());
  entries.put("assets/dunerealms/textures/item/imperial_codex.png",Files.readAllBytes(root.resolve("website/web/assets/imperial-seal-128.png")));
  entries.put("assets/dunerealms/items/spice_refined.json","{\"model\":{\"type\":\"minecraft:model\",\"model\":\"dunerealms:item/spice_refined\"}}".getBytes());
  entries.put("assets/dunerealms/models/item/spice_refined.json","{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"dunerealms:item/spice_refined\"}}".getBytes());
  entries.put("assets/dunerealms/textures/item/spice_refined.png",Files.readAllBytes(root.resolve("DuneResourcePack/assets/dunerealms/textures/item/spice_refined.png")));
  try(var zip=new ZipOutputStream(Files.newOutputStream(output))){for(var e:entries.entrySet()){var entry=new ZipEntry(e.getKey());entry.setTime(0);zip.putNextEntry(entry);zip.write(e.getValue());zip.closeEntry();}}
  byte[] bytes=Files.readAllBytes(output);System.out.println("SHA1="+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(bytes)));System.out.println("SHA256="+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));System.out.println("entries="+entries.size());
 }
}
