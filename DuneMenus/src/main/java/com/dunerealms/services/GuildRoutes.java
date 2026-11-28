package com.dunerealms.services;
import java.util.List;
final class GuildRoutes {
 record Route(String house,String world,String name,String sigil){}
 static final List<Route> ALL=List.of(
  new Route("atreides","caladan","Kaladam","pelareth"),
  new Route("harkonnen","giedi_prime","Giedermark","varkesh"),
  new Route("corrino","kaitain","Kaiterhof","orivane"),
  new Route("ordos","sigma_draconis_iv","Sigmadraken IV","nivareth"),
  new Route("fremen","arrakis","Arrakduin","serevan")
 );
 static Route home(String house){return ALL.stream().filter(r->r.house().equals(house)).findFirst().orElse(null);}
 static boolean allowed(String house,String world){Route route=home(house);return route!=null&&route.world().equals(world);}
 static boolean candidate(String house,String world){return home(house)!=null&&(allowed(house,world)||"arrakis".equals(world));}
}
