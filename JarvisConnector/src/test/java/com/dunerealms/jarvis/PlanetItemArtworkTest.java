package com.dunerealms.jarvis;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class PlanetItemArtworkTest {
 @Test void usesThePackProfileForEachConfiguredAlias(){
  assertEquals("guild",PlanetItemArtwork.profile("guild_lobby"));
  assertEquals("arrakis",PlanetItemArtwork.profile("arrakduin"));
  assertEquals("giedi_prime_nether",PlanetItemArtwork.profile("giedermark_nether"));
  assertEquals("sigma_draconis_iv_the_end",PlanetItemArtwork.profile("sigmadraken_iv_end"));
  assertEquals("sigma_draconis_iv",PlanetItemArtwork.profile("sigmadraken iv"));
 }
 @Test void preservesPreviouslyWrittenIdsAndDoesNotInferUnknownOrigins(){
  assertEquals("guild",PlanetItemArtwork.profile("lobby"));
  assertEquals("giedi_prime",PlanetItemArtwork.profile("giedi-prime"));
  assertEquals("sigma_draconis_iv",PlanetItemArtwork.profile("sigma-draconis-iv"));
  assertEquals("sigma_draconis_iv",PlanetItemArtwork.profile("sigmadraken-iv"));
  assertEquals("J.A.R.V.I.S. HQ",ItemOrigin.label("jarvis-hq"));
  assertEquals("Sigmadraken IV · The End",ItemOrigin.label("sigmadraken_iv_end"));
  assertNull(ItemOrigin.label("unknown-world"));
  assertNull(PlanetItemArtwork.profile(null));
 }
}
