package com.dunerealms.jarvis;
import java.util.*;

/** Presentation only: a lore card never grants the authority printed on it. */
public final class ItemLoreCard {
 public enum Kind {
  MENU("IMPERIAL CODEX",List.of("Service","Access")),
  EQUIPMENT("EQUIPMENT",List.of("House","Grade","Slot","Durability","Effect")),
  KIT("EQUIPMENT SEAL",List.of("House","Grade","Contents","State")),
  COMPONENT("CRAFTING COMPONENT",List.of("Grade","Recipe","Quantity")),
  CONSUMABLE("CONSUMABLE",List.of("Class","Consume","Effects","Duration")),
  TICKET("GUILD PASSAGE",List.of("Route","Departure","Valid until","State")),
  CASH("DUNEMARK CURRENCY",List.of("Value","Issuer","State")),
  RIHLA("RIHLA TRANSFER",List.of("Recipient","Amount","State")),
  DEED("REGISTERED DEED",List.of("Organisation","Office","Holder","Term","State")),
  QUEST("MISSION INSTRUMENT",List.of("Objective","Progress","Reward","State"));
  final String label;final List<String> fields;
  Kind(String label,List<String> fields){this.label=label;this.fields=fields;}
 }
 public record Card(String name,List<String> lore){}
 public static Card render(Kind kind,String title,String story,Map<String,String> facts,String action,String reference){
  Objects.requireNonNull(kind);Objects.requireNonNull(facts);
  if(facts.keySet().stream().anyMatch(k->!kind.fields.contains(k)))throw new IllegalArgumentException("Unknown lore field");
  var lines=new ArrayList<String>();lines.add("&8────────────────────────────");lines.add("&3"+kind.label);lines.add("");
  if(story!=null&&!story.isBlank()){wrap(story).forEach(s->lines.add("&7&o"+s));lines.add("");}
  for(String field:kind.fields){String value=facts.get(field);if(value==null||value.isBlank())continue;var chunks=wrap(value);lines.add("&6"+field+" &8› &f"+chunks.getFirst());for(String tail:chunks.subList(1,chunks.size()))lines.add("&f  "+tail);}
  if(action!=null&&!action.isBlank()){lines.add("");wrap(action).forEach(s->lines.add("&e"+s));}
  if(reference!=null&&!reference.isBlank()){lines.add("");lines.add("&8J.A.R.V.I.S. · "+clean(reference).substring(0,Math.min(12,clean(reference).length())));}
  lines.add("&8────────────────────────────");
  return new Card("&6&l"+clean(title),List.copyOf(lines));
 }
 private static String clean(String value){if(value==null)return "";return value.replaceAll("[§&][0-9a-fk-orA-FK-OR]","").replaceAll("[\\p{Cntrl}]"," ").strip();}
 private static List<String> wrap(String value){String text=clean(value);if(text.length()>320)throw new IllegalArgumentException("Lore field too long");var lines=new ArrayList<String>();while(text.length()>32){int cut=text.lastIndexOf(' ',32);if(cut<8)cut=32;lines.add(text.substring(0,cut));text=text.substring(cut).stripLeading();}if(!text.isEmpty())lines.add(text);if(lines.isEmpty())lines.add("");return lines;}
 private ItemLoreCard(){}
}
