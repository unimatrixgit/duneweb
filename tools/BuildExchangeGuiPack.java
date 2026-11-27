import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;
import java.io.*;
/** Add-only Exchange artwork. Never replaces an existing item, texture or font. */
class BuildExchangeGuiPack {
 static final int S=4;static final Color GOLD=Color.decode("#bd9850"),TEXT=Color.decode("#f2d694"),INK=Color.decode("#0a241f");
 static void rect(Graphics2D g,int x,int y,int w,int h,Color fill){g.setColor(fill);g.fillRect(x*S,y*S,w*S,h*S);}
 static void border(Graphics2D g,int x,int y,int w,int h){g.setColor(GOLD);g.setStroke(new BasicStroke(3));g.drawRect(x*S,y*S,w*S,h*S);}
 static void text(Graphics2D g,String t,int x,int y,int size,Color color){g.setFont(new Font(Font.MONOSPACED,Font.BOLD,size*S));g.setColor(color);g.drawString(t,x*S-g.getFontMetrics().stringWidth(t)/2,y*S+g.getFontMetrics().getAscent());}
 static BufferedImage screen(int index){
  var image=new BufferedImage(704,896,BufferedImage.TYPE_INT_ARGB);var g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
  g.setPaint(new GradientPaint(0,0,Color.decode("#163e32"),704,896,Color.decode("#061d19")));g.fillRect(0,0,704,896);border(g,0,0,175,221);border(g,2,2,171,123);
  rect(g,4,4,168,9,Color.decode("#183c31"));text(g,"CHOAM EXCHANGE",88,4,7,TEXT);
  String[] pages={"BUY · LIVE GOODS","SELL · YOUR LISTINGS","NEW LISTING","CONFIRM PURCHASE","WITHDRAW LISTING"};text(g,pages[index],88,13,4,GOLD);
  if(index<2){
   rect(g,7,18,162,14,Color.decode("#0b201b"));text(g,"BUY",55,22,5,index==0?TEXT:GOLD);text(g,"SELL",116,22,5,index==1?TEXT:GOLD);
   for(int row=0;row<2;row++)for(int col=0;col<6;col++){int x=25+18*col,y=35+18*row;rect(g,x,y,18,18,INK);border(g,x,y,18,18);}
   text(g,index==0?"FIND YOUR NEXT TRADE":"HOLD AN ITEM TO ADD IT",88,81,5,TEXT);text(g,"PERSONAL BANK · SECURE DELIVERY",88,91,4,GOLD);
   text(g,"ADD ITEM",88,99,4,TEXT);
  }else{
   rect(g,76,33,24,23,INK);border(g,76,33,24,23);text(g,index==4?"RETURN UNSOLD STOCK":"ITEM DETAILS ON HOVER",88,59,4,GOLD);
   if(index!=4){text(g,"QUANTITY",88,66,4,GOLD);for(int col=0;col<3;col++){rect(g,61+18*col,71,18,18,INK);border(g,61+18*col,71,18,18);}text(g,index==2?"UNIT PRICE":"TOTAL ON CONFIRM",126,92,4,TEXT);}
   else text(g,"MAKE ROOM IN YOUR INVENTORY",88,81,4,TEXT);
   text(g,index==4?"WITHDRAW":"CONFIRM",88,99,4,TEXT);
  }
  rect(g,4,105,168,20,new Color(7,27,22));g.setColor(GOLD);g.drawLine(16,416,688,416);
  for(int x:new int[]{7,61,79,97,151}){rect(g,x,107,18,18,INK);border(g,x,107,18,18);}
  for(int y:new int[]{140,158,176,198})for(int x=8;x<170;x+=18){rect(g,x-1,y-1,18,18,Color.decode("#54644b"));rect(g,x,y,16,16,Color.decode("#091e19"));}
  g.dispose();return image;
 }
 static byte[] png(BufferedImage image)throws IOException{var out=new ByteArrayOutputStream();ImageIO.write(image,"png",out);return out.toByteArray();}
 public static void main(String[] args)throws Exception{
  Path base=Path.of(args[0]),output=Path.of(args[1]);Files.createDirectories(output.getParent());
  if(!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(base))).equals("f3d49666f2c695d90a1849c155b8165714d2693b"))throw new IllegalArgumentException("Expected the currently deployed v7 pack");
  Map<String,byte[]> entries=new LinkedHashMap<>();try(var zip=new ZipInputStream(Files.newInputStream(base))){ZipEntry e;while((e=zip.getNextEntry())!=null)if(entries.put(e.getName(),zip.readAllBytes())!=null)throw new IOException("Duplicate base ZIP entry");}
  String fontPath="assets/dunerealms/font/exchange.json";if(entries.containsKey(fontPath))throw new IOException("Exchange namespace already exists");
  var providers=new StringBuilder("{\"providers\":[{\"type\":\"space\",\"advances\":{\"\\ue7ff\":-8,\"\\ue7fe\":-1,\"\\ue7fd\":-176}}");
  for(int screen=0;screen<5;screen++){var image=screen(screen);ImageIO.write(image,"png",output.getParent().resolve("exchange-screen-"+screen+".png").toFile());for(int row=0;row<4;row++)for(int col=0;col<4;col++){String file="gui/exchange/screen-"+screen+"-"+row+"-"+col+".png";entries.put("assets/dunerealms/textures/"+file,png(image.getSubimage(col*176,row*224,176,224)));providers.append(",{\"type\":\"bitmap\",\"file\":\"dunerealms:").append(file).append("\",\"ascent\":").append(13-row*56).append(",\"height\":56,\"chars\":[\"\\u").append(String.format("%04x",0xe700+screen*16+row*4+col)).append("\"]}");}}
  entries.put(fontPath,providers.append("]}").toString().getBytes(StandardCharsets.UTF_8));
  try(var zip=new ZipOutputStream(Files.newOutputStream(output))){for(var e:entries.entrySet()){var entry=new ZipEntry(e.getKey());entry.setTime(0);zip.putNextEntry(entry);zip.write(e.getValue());zip.closeEntry();}}
  System.out.println("sha1="+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(output))));System.out.println("sha256="+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(output))));
 }
}
