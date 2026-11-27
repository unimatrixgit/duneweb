import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;

/** Review mockup using native Minecraft glyph geometry. Not a gameplay screenshot. */
class RenderEquipmentLorePreview {
 static final int SCALE=3;
 final BufferedImage font,canvas=new BufferedImage(420*SCALE,294*SCALE,BufferedImage.TYPE_INT_RGB);
 final Graphics2D g=canvas.createGraphics();
 RenderEquipmentLorePreview(Path ascii)throws Exception{font=ImageIO.read(ascii.toFile());g.scale(SCALE,SCALE);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_OFF);}
 void rect(int x,int y,int w,int h,String colour){g.setColor(Color.decode(colour));g.fillRect(x,y,w,h);}
 int advance(char c){if(c==' ')return 4;int width=0;for(int x=0;x<8;x++)for(int y=0;y<8;y++)if((font.getRGB((c%16)*8+x,(c/16)*8+y)>>>24)>0)width=Math.max(width,x+1);return width+1;}
 int text(String value,int x,int y,String colour,boolean bold,boolean italic){
  int start=x;for(char c:value.toCharArray()){
   if(c<32||c>126)c='?';
   if(c!=' ')for(int yy=0;yy<8;yy++)for(int xx=0;xx<8;xx++)if((font.getRGB((c%16)*8+xx,(c/16)*8+yy)>>>24)>0){int slant=italic?(7-yy)/3:0;rect(x+xx+slant+1,y+yy+1,bold?2:1,1,"#020907");rect(x+xx+slant,y+yy,bold?2:1,1,colour);}
   x+=advance(c)+(bold&&c!=' '?1:0);
  }return x-start;
 }
 void panel(int x,int y,int w,int h,String fill,String accent){
  rect(x,y,w,h,accent);rect(x+1,y+1,w-2,h-2,"#142c24");rect(x+2,y+2,w-4,h-4,fill);
  for(int cx:new int[]{x,x+w-3})for(int cy:new int[]{y,y+h-3}){rect(cx,cy,3,3,accent);rect(cx+1,cy+1,1,1,"#f2dba0");}
 }
 void value(String name,String value,int x,int y,String nameColour,String valueColour){int width=text(name,x,y,nameColour,true,false);text(value,x+width+5,y,valueColour,false,true);}
 void card(int x,String quality,String accent,String light,boolean mythic){
  int y=33,w=190;
  panel(x,y,w,244,"#081e18",accent);
  panel(x+5,y+5,w-10,19,"#182b21",accent);text("Imperial Boots",x+11,y+11,accent,true,false);
  panel(x+5,y+29,w-10,17,mythic?"#29172d":"#30291b",accent);
  int q=text(quality,x+11,y+34,accent,true,false);text(" | ",x+11+q,y+34,"#647d70",false,false);text("MK XIV",x+11+q+13,y+34,light,false,true);
  text("S1 | Imperial Atelier",x+10,y+51,"#77978a",false,false);
  text("Forged for the long desert.",x+10,y+65,"#a9bdb2",false,true);
  panel(x+5,y+80,w-10,96,mythic?"#181b25":"#13291f",accent);rect(x+7,y+82,w-14,14,mythic?"#302035":"#302a18");
  text("ENCHANTMENTS",x+11,y+85,accent,true,false);
  String[][] enchantments={{"Protection",mythic?"VII":"VI"},{"Unbreaking",mythic?"V":"IV"},{"Mending","I"},{"Thorns",mythic?"V":"IV"},{"Feather Falling",mythic?"VII":"VI"},{"Depth Strider",mythic?"V":"IV"},{"Soul Speed",mythic?"V":"IV"}};
  for(int i=0;i<enchantments.length;i++)value(enchantments[i][0],enchantments[i][1],x+11,y+102+i*10,accent,light);
  panel(x+5,y+182,w-10,51,"#102b29","#477d73");rect(x+7,y+184,w-14,13,"#173d36");text("STATS",x+11,y+187,"#78c6b0",true,false);
  value("Armour","+3",x+11,y+202,"#78c6b0","#b5e5d9");
  value("Toughness","+3",x+11,y+212,"#78c6b0","#b5e5d9");
  value("Knockback resist","+10%",x+11,y+222,"#78c6b0","#b5e5d9");
 }
 public static void main(String[]args)throws Exception{
  var preview=new RenderEquipmentLorePreview(Path.of(args[0]));preview.rect(0,0,420,294,"#061710");
  preview.text("DUNEREALMS | LORE DESIGN",12,9,"#dfc486",true,false);
  preview.text("REVIEW PREVIEW - NOT A GAMEPLAY SCREENSHOT",12,21,"#7e9c8e",false,false);
  preview.card(10,"LEGENDARY","#ffaa00","#ffd580",false);preview.card(220,"MYTHIC","#ff55ff","#ffa6ff",true);
  preview.g.dispose();Path out=Path.of(args[1]);Files.createDirectories(out.toAbsolutePath().getParent());ImageIO.write(preview.canvas,"png",out.toFile());System.out.println(out.toAbsolutePath());
 }
}
