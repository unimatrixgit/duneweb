package com.dunerealms.gui;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class MenuDocumentTest {
 @Test void compactTradeControlsActDirectlyAndNavigationUsesTheActualBackCallback(){
  var amount=new MenuDocument.Card(21,"16",List.of(),"chest",1,true,"");var price=new MenuDocument.Card(27,"− 0.01 DM",List.of(),"red_dye",1,true,"");var back=new MenuDocument.Card(45,"Back",List.of(),"arrow",1,true,"");
  String html=MenuDocument.html("Exchange","","Player",List.of(amount,price,back),-1,Path.of("."));
  assertTrue(MenuDocument.compactControl(amount));assertTrue(MenuDocument.compactControl(price));assertFalse(MenuDocument.compactControl(back));assertTrue(html.contains("data-slot=\"21\""));assertFalse(html.contains("data-pick=\"21\""));assertTrue(html.contains("data-slot=\"-3\">Home"));assertTrue(html.contains("data-slot=\"45\">Back"));
 }
 @Test void itemNamesAndLoreCannotBecomeHtmlOrCommands(){
  var card=new MenuDocument.Card(13,"<script>bad</script>",List.of("<button data-console=\"op me\">click</button>"),"../../secret",1,true,"legendary");
  String html=MenuDocument.html("Imperial Codex","<iframe>","<img>",List.of(card),13,Path.of("."));
  assertFalse(html.contains("<script>"));assertFalse(html.contains("<iframe>"));assertFalse(html.contains("<button data-console="));assertFalse(html.contains("src=\"art/../../"));assertTrue(html.contains("&lt;script&gt;"));assertTrue(html.contains("data-slot=\"13\""));
 }
 @Test void displayGlyphsAreRemovedWithoutLosingTextOrRomanMarks(){
  assertEquals("LEGENDARY · MK XIV",MenuDocument.clean("\uE400§6LEGENDARY · MK XIV\u0000"));
  assertEquals("First\nSecond",MenuDocument.clean("First\nSecond"));
 }
 @Test void warRosterUsesDirectOwnSlotActionsAndReadOnlyOpposingStatus(){
  var blue=new MenuDocument.Card(2,"Blue · Own",List.of("Your team","6 / 8","Province: arrakis · 1, 2"),"blue_banner",1,false,"");var red=new MenuDocument.Card(6,"Red · Opponent",List.of("Opposing team · read only","7 / 8"),"red_banner",1,false,"");var player=new MenuDocument.Card(19,"<Herald>",List.of(),"player_head",1,true,"");var empty=new MenuDocument.Card(20,"Empty slot 2",List.of(),"light_gray_stained_glass_pane",1,true,"");var launch=new MenuDocument.Card(51,"Launch War",List.of(),"clock",1,false,"");String html=MenuDocument.html("War Muster Room","8 vs 8","Leader",List.of(blue,red,player,empty,launch),-1,Path.of("."));assertTrue(html.contains("WAR MUSTER ROOM"));assertTrue(html.contains("data-slot=\"19\""));assertTrue(html.contains("data-slot=\"20\""));assertFalse(html.contains("data-slot=\"6\""));assertFalse(html.contains("data-slot=\"51\""));assertTrue(html.contains("&lt;Herald&gt;"));
 }
 @Test void decisionRowsOpenDetailsDirectly(){
  var row=new MenuDocument.Card(10,"Imperial passage",List.of("Current eligible decision"),"book",1,true,"");
  var journal=new MenuDocument.Card(49,"Website journal",List.of(),"map",1,true,"");
  String before=MenuDocument.html("NPC dashboard decision · Emperor","", "Player",List.of(row,journal),-1,Path.of("."));
  assertTrue(before.contains("Decisions of Office"));
  assertTrue(before.contains("data-slot=\"10\""));
  assertFalse(before.contains("data-pick=\"10\""));
  assertTrue(MenuDocument.html("NPC next quest decision · Emperor","", "Player",List.of(journal),-1,Path.of(".")).contains("DECISION RECORDED"));
 }
 @Test void suppliedDesignRoutesKeepAuthoritativeSlotsAndReadOnlyCards(){
  var root=Path.of(".");
  var rescue=new MenuDocument.Card(8,"Emergency rescue · 1,000 DM",List.of("Teleport to safety and heal"),"book",1,true,"");
  var house=new MenuDocument.Card(43,"Your House",List.of("Your adviser"),"book",1,true,"");
  String hub=MenuDocument.html("Imperial Codex","","Player",List.of(rescue,house),-1,root);
  assertTrue(hub.contains("The Imperial Concourse"));
  assertFalse(hub.contains("data-pick="));
  assertFalse(hub.contains("class=\"primary\""));
  assertTrue(hub.contains("data-slot=\"8\""));
  assertTrue(hub.contains("data-slot=\"43\""));
  assertFalse(hub.contains("Rihla ATM"));
  var route=new MenuDocument.Card(10,"Kaladam",List.of("Guild fare: 250.00 DM"),"book",1,true,"");
  var locked=new MenuDocument.Card(13,"Locked route",List.of("Unavailable"),"book",1,false,"");
  String travel=MenuDocument.html("Spacing Guild · Imperial passage","","Player",List.of(route,locked),-1,root);
  assertTrue(travel.contains("star-map"));
  assertTrue(travel.contains("250.00 DM"));
  assertTrue(travel.contains("data-slot=\"10\""));
  assertFalse(travel.contains("data-slot=\"13\""));
  var quest=new MenuDocument.Card(0,"Delivered",List.of("active","2 / 5"),"book",1,true,"");
  String journal=MenuDocument.html("Missions · Personal","","Player",List.of(quest),-1,root);
  assertTrue(journal.contains("aria-valuenow=\"40\""));
  assertTrue(journal.contains("data-slot=\"0\""));
 }
 @Test void ordinaryMenusNeverAddASecondActionButton(){
  var action=new MenuDocument.Card(49,"Publish listing",List.of("Move 12 items into the Exchange"),"book",1,true,"");
  String html=MenuDocument.html("Exchange · Add item","12 items","Player",List.of(action),49,Path.of("."));
  assertTrue(html.contains("data-slot=\"49\""));
  assertFalse(html.contains("data-pick=\"49\""));
  assertFalse(html.contains("class=\"primary\""));
 }
}
