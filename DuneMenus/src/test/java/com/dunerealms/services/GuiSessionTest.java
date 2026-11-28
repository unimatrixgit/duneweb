package com.dunerealms.services;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class GuiSessionTest {
 @Test void wrongPlayerReopenedScreenAndDuplicateClicksCannotRunAConfirmedAction(){
  UUID player=UUID.randomUUID();GuiSession old=new GuiSession(player);assertFalse(old.claim(UUID.randomUUID()));
  GuiSession fresh=new GuiSession(player);assertFalse(old.claim(player));assertTrue(fresh.claim(player));assertFalse(fresh.claim(player));
  GuiSession expired=new GuiSession(player);expired.expire();assertFalse(expired.claim(player));
 }
 @Test void aHitClaimsOnlyItsOwnActionAndReadOnlySlotsLeaveTheSessionUsable(){
  UUID player=UUID.randomUUID();
  var stale=new GuiSession(player);
  var current=new GuiSession(player);
  var calls=new java.util.concurrent.atomic.AtomicInteger();
  Runnable action=calls::incrementAndGet;
  assertNull(stale.claimAction(player,action));
  assertNull(current.claimAction(player,null));
  assertNull(current.claimAction(UUID.randomUUID(),action));
  assertSame(action,current.claimAction(player,action));
  action.run();
  assertEquals(1,calls.get());
  assertNull(current.claimAction(player,action));
 }
}
