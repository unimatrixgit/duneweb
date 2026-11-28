package com.dunerealms.gui;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import static com.dunerealms.gui.MenuDocument.escape;

/** Designs from the supplied menu previews. Only existing document slots can be selected. */
final class DuneMenuDesign {
    private static final Pattern PROGRESS = Pattern.compile("(?:Progress: )?([0-9]{1,15}) / ([0-9]{1,15})");
    private static final Set<String> JOURNAL_CONTROLS = Set.of("Back", "Branches", "Previous", "Next", "Refresh");
    private static final List<Integer> CONCOURSE_ORDER = List.of(43,40,34,31,19,22,25,28,32,37,4,8);

    private DuneMenuDesign() {}

    static String concourse(List<MenuDocument.Card> cards, Path root) {
        StringBuilder out = header("The Imperial Concourse", "concourse");
        var rescue = cards.stream().filter(card -> card.slot() == 8).findFirst();
        out.append("<main aria-label=\"Imperial services\">");
        rescue.ifPresent(card -> {
            out.append("<div class=\"rescue\">");
            card(out, card, root, false);
            out.append("</div>");
        });
        out.append("<section class=\"crest\">");
        cards.stream().filter(card -> card.slot() == 43).findFirst().ifPresent(card -> card(out,card,root,false));
        out.append("</section>");
        for (int from = 1; from < CONCOURSE_ORDER.size() - 1; from += 4) {
            out.append("<section class=\"doors\">");
            for (int slot : CONCOURSE_ORDER.subList(from, Math.min(from + 4, CONCOURSE_ORDER.size() - 1)))
                cards.stream().filter(card -> card.slot() == slot).findFirst().ifPresent(card -> card(out,card,root,false));
            if(from==9)
                cards.stream().filter(card -> !CONCOURSE_ORDER.contains(card.slot()) && !card.title().equals("Close"))
                    .forEach(card -> card(out,card,root,false));
            out.append("</section>");
        }
        return finish(out, cards, Set.of("Close"));
    }

    static String journal(String title, List<MenuDocument.Card> cards, Path root) {
        StringBuilder out = header(title, "journal");
        out.append("<main class=\"records\" aria-label=\"Mission records\">");
        for (var card : cards)
            if (!JOURNAL_CONTROLS.contains(card.title())) card(out,card,root,true);
        return finish(out, cards, JOURNAL_CONTROLS);
    }

    static String travel(String title, String description, List<MenuDocument.Card> cards, Path root) {
        StringBuilder out = header(title, "travel");
        out.append("<main class=\"star-map\" aria-label=\"Guild routes\">");
        if (!description.isBlank()) out.append("<p class=\"terms\">").append(escape(description)).append("</p>");
        out.append("<section class=\"north-routes\">");
        var destinationNames=new HashSet<String>();
        var destinations=cards.stream().filter(card -> card.slot()<45&&destinationNames.add(card.title())).toList();
        for (var card : destinations.stream().limit(3).toList()) card(out,card,root,false);
        out.append("</section><p class=\"station\">Spacing Guild</p><section class=\"south-routes\">");
        for (var card : destinations.stream().skip(3).toList()) card(out,card,root,false);
        out.append("</section><section class=\"guild-controls\">");
        for (var card : cards) if(card.slot()>=45) card(out,card,root,false);
        return finish(out.append("</section>"),cards,Set.of());
    }

    static String spice(List<MenuDocument.Card> cards, Path root) {
        StringBuilder out = header("Arrakis · The Spice Trade", "spice");
        out.append("<main class=\"spice-route\" aria-label=\"Spice buyers\">");
        var back = Set.of("Back");
        for (var card : cards) {
            if (back.contains(card.title())) continue;
            out.append("<div class=\"spice-").append(card.slot()).append("\">");
            card(out,card,root,false);
            out.append("</div>");
        }
        return finish(out,cards,back);
    }

    static String market(String title, List<MenuDocument.Card> cards, Path root) {
        StringBuilder out = header(title, "market");
        var footer=Set.of("Back","Previous","Next","Imperial Codex","Collect purchases");
        out.append("<main class=\"market-hall\"><aside aria-label=\"Market categories\">");
        for(var card:cards)if(card.slot()<9||card.title().equals("Add held item"))card(out,card,root,false);
        out.append("</aside><section class=\"market-stock\" aria-label=\"Listings\">");
        var stock=cards.stream().filter(card->card.slot()>=9&&!footer.contains(card.title())&&!card.title().equals("Add held item")).toList();
        for(int i=0;i<stock.size();i+=5){
            out.append("<div class=\"shelf\">");
            for(var card:stock.subList(i,Math.min(i+5,stock.size())))card(out,card,root,false);
            out.append("</div>");
        }
        return finish(out.append("</section>"),cards,footer);
    }

    static String house(String title,List<MenuDocument.Card> cards,Path root){
        StringBuilder out=header(title,"house");
        var controls=Set.of("Back","Close");
        out.append("<main class=\"house-map\">");
        var seals=new HashSet<String>();
        for(var card:cards){
            if(controls.contains(card.title())||!seals.add(card.title()))continue;
            card(out,card,root,false);
        }
        return finish(out,cards,controls);
    }

    static String refit(String title,List<MenuDocument.Card> cards,Path root){
        StringBuilder out=header("Quartermaster · Refit","refit");
        var controls=Set.of("Back");
        out.append("<main class=\"refit-bench\">");
        for(var card:cards)if(!controls.contains(card.title()))card(out,card,root,false);
        return finish(out,cards,controls);
    }

    static String hearth(String title,List<MenuDocument.Card> cards,Path root,MenuDocument.Branding branding){
        StringBuilder out=header(title,"hearth");
        var controls=Set.of("Back","Close");
        out.append("<main class=\"hearth-network\"><section class=\"hearth-identity\">");
        if(branding.logo().length()<=110000&&branding.logo().matches("[A-Za-z0-9+/]+={0,2}"))
            out.append("<img class=\"emblem\" alt=\"Organisation emblem\" src=\"data:image/png;base64,").append(branding.logo()).append("\">");
        if(branding.portrait()>=0&&branding.portrait()<=7)
            out.append("<img class=\"portrait\" alt=\"\" src=\"art/npc_avatar_").append(branding.portrait()).append(".png\">");
        if(!branding.mentat().isBlank())out.append("<p>").append(escape(branding.mentat())).append("</p>");
        var centre=cards.stream().filter(card->card.slot()==4).findFirst();
        centre.ifPresent(card->card(out,card,root,false));
        out.append("</section><section class=\"hearth-actions\">");
        for(var card:cards)if(card.slot()!=4&&!controls.contains(card.title()))card(out,card,root,false);
        return finish(out.append("</section>"),cards,controls);
    }

    static String decisions(String title,String description,List<MenuDocument.Card> cards,Path root){
        StringBuilder out=header("Decisions of Office","decisions");
        var controls=Set.of("Back","Previous","Next","Close");
        out.append("<main class=\"decision-ledger\"><h2>").append(escape(title.substring(title.indexOf(" · ")+3))).append("</h2>");
        if(!description.isBlank())out.append("<p>").append(escape(description)).append("</p>");
        for(var card:cards)if(!controls.contains(card.title()))card(out,card,root,true);
        return finish(out,cards,controls);
    }

    static String standard(String title,String description,List<MenuDocument.Card> cards,Path root){
        StringBuilder out=header(title,"services");
        var controls=Set.of("Back","Close","Previous","Next","Back to listing");
        out.append("<main class=\"service-records\">");
        if(!description.isBlank())out.append("<p>").append(escape(description).replace("\n","<br>")).append("</p>");
        for(var card:cards)if(!controls.contains(card.title()))card(out,card,root,true);
        out.append("</main><footer><button data-slot=\"-3\">Home</button>");
        for(var card:cards)if(card.action()&&controls.contains(card.title()))
            out.append("<button data-slot=\"").append(card.slot()).append("\">").append(escape(card.title())).append("</button>");
        return out.append("</footer></div></body></html>").toString();
    }

    private static StringBuilder header(String title, String theme) {
        return new StringBuilder("<!doctype html><html><head><meta charset=\"utf-8\"><style>")
            .append(CSS).append("</style></head><body class=\"").append(theme)
            .append("\"><div class=\"frame\"><header><img src=\"art/dunerealms-season-logo-v2.png\" alt=\"DuneRealms\"><h1>")
            .append(escape(title)).append("</h1></header>");
    }

    private static void card(StringBuilder out, MenuDocument.Card card, Path root, boolean journal) {
        String mark = card.action() ? "button" : "article";
        out.append('<').append(mark).append(" class=\"").append(journal ? "record" : "door").append('"');
        if (card.action()) out.append(" data-slot=\"").append(card.slot()).append('"');
        out.append('>');
        String icon=MenuDocument.icon(card,root);
        if (!icon.isEmpty()) out.append("<img class=\"icon\" src=\"").append(escape(icon)).append("\" alt=\"\">");
        out.append("<strong>").append(escape(card.title())).append("</strong>");
        for (String line : card.lore()) {
            out.append("<span>").append(escape(line)).append("</span>");
            var match = PROGRESS.matcher(line);
            if (journal && match.matches() && Long.parseLong(match.group(2)) > 0) {
                long percent = Math.min(100,Math.round(100d * Long.parseLong(match.group(1)) / Long.parseLong(match.group(2))));
                out.append("<div class=\"track\" role=\"progressbar\" aria-valuenow=\"").append(percent)
                    .append("\"><div class=\"progress\" style=\"width:").append(percent).append("%\"></div></div>");
            }
        }
        out.append("</").append(mark).append('>');
    }

    private static String finish(StringBuilder out, List<MenuDocument.Card> cards, Set<String> controls) {
        out.append("</main><footer>");
        for (var card : cards)
            if (card.action() && controls.contains(card.title()))
                out.append("<button data-slot=\"").append(card.slot()).append("\">").append(escape(card.title())).append("</button>");
        return out.append("</footer></div></body></html>").toString();
    }

    private static final String CSS = """
        *{box-sizing:border-box}body{margin:0;background:#071b18;color:#f2deb0;font-family:Georgia,serif}
        .frame{border:5px double #c89d53;min-height:596px;padding:8px;background:#0c2624}
        header{height:88px;border-bottom:4px double #dfb963;background:linear-gradient(#204942,#102d29);display:flex;align-items:center;padding:0 20px;gap:34px}
        header img{width:215px;max-height:74px;object-fit:contain}h1{color:#f2c870;font-size:34px;margin:0}
        main{padding:12px 20px}button{font:inherit;color:inherit}button:hover{border-color:#fff0b2;background:#265a4c}
        .concourse main{position:relative;background:linear-gradient(#4f322b,#a36138,#55331f);text-align:center}
        .crest,.doors{display:flex;justify-content:center;gap:16px;margin:10px 0}
        .door,.record{background:linear-gradient(#234f47,#0d2927);border:2px solid #cda759;box-shadow:inset 0 0 0 2px #0b2724}
        .door{width:175px;min-height:91px;padding:8px;display:block}
        .door strong,.record strong{color:#f4d991;font-size:19px;display:block}.door span,.record span{display:block;font:14px Arial;color:#e0e5cb;margin-top:4px}
        .icon{width:36px;height:36px;object-fit:contain;image-rendering:pixelated}.rescue{position:absolute;right:20px;top:12px}.rescue .door{width:270px;min-height:50px;border-color:#eba85c}
        .rescue .icon{display:none}
        .records{background:linear-gradient(#183b36,#0a2825);min-height:385px}
        .record{display:block;width:100%;min-height:66px;text-align:left;margin:8px 0;padding:10px 14px}.record .icon{float:left;margin:0 12px 0 0}
        .track{height:9px;margin-top:8px;background:#091d1a;border:1px solid #ac884a}.progress{height:100%;background:#dabb5e}
        .star-map{background:linear-gradient(#111432,#1d2544,#10172b);text-align:center;min-height:420px}
        .north-routes,.south-routes,.guild-controls{display:flex;justify-content:center;gap:16px;flex-wrap:wrap}
        .station{margin:12px auto;padding:8px 22px;width:208px;border:2px dotted #d3a961;color:#f7d278;font-size:22px}
        .travel .door{border-color:#b89a62;background:linear-gradient(#202f4d,#101b2c)}.travel article{opacity:.65}
        .guild-controls{margin-top:16px}.guild-controls .door{min-height:50px}.guild-controls .icon{display:none}
        .spice-route{background:linear-gradient(#883d25,#a7592d,#412317);display:grid;grid-template-columns:1fr 1fr 1fr;grid-template-rows:1fr 1fr;gap:30px;min-height:390px;align-items:center;text-align:center}
        .spice-route .door{width:100%}.spice-4{grid-column:1;grid-row:1 / 3}.spice-11{grid-column:2;grid-row:1}.spice-15{grid-column:2;grid-row:2}.spice-26{grid-column:3;grid-row:1 / 3}
        .market-hall{display:flex;gap:18px;background:linear-gradient(#784d25,#392713);min-height:400px}.market-hall aside{width:155px;flex-shrink:0}
        .market-hall aside .door{width:100%;margin-bottom:8px}.market-stock{flex:1}.shelf{display:flex;gap:8px;padding:7px 5px;border-bottom:4px solid #a8783b}
        .shelf .door{width:18.8%;min-height:92px;text-align:center}.shelf .door strong{font-size:16px}.shelf .door span{font-size:12px}
        .house-map{display:flex;justify-content:center;gap:20px;flex-wrap:wrap;align-content:center;min-height:403px;background:linear-gradient(#4a3352,#292941,#131e2b)}
        .house-map .door{width:220px;min-height:155px}
        .refit-bench{display:flex;justify-content:center;gap:30px;align-items:center;min-height:390px;background:linear-gradient(#1a4154,#101e2d)}.refit-bench .door{width:300px;min-height:150px}
        .hearth-network{display:flex;align-items:center;gap:26px;min-height:390px;background:linear-gradient(#154839,#0b2d26)}
        .hearth-identity{width:29%;text-align:center}.hearth-identity .door{width:100%}
        .emblem,.portrait{width:78px;height:78px;object-fit:contain}.portrait{margin-left:8px}
        .hearth-actions{display:flex;flex:1;flex-wrap:wrap;gap:10px}.hearth-actions .door{width:30%}
        .decision-ledger{background:linear-gradient(#37274e,#19152d);min-height:390px}.decision-ledger .record{border-color:#bb98ce}
        .service-records{min-height:390px;background:linear-gradient(#20433c,#0a2825)}
        footer{height:58px;display:flex;align-items:center;gap:10px;padding:0 20px;border-top:2px solid #a78347}
        footer button{padding:7px 14px;background:#142f2d;border:1px solid #cc9f50}
        """;
}
