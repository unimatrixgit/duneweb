package com.dunerealms.services;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
/** Isolated namespace: older plugins bundle incompatible com.example.dunegui classes. */
final class GuiSession {
 private static final ConcurrentHashMap<UUID,GuiSession> CURRENT=new ConcurrentHashMap<>();
 private final UUID owner;
 private final long expires=System.nanoTime()+Duration.ofMinutes(2).toNanos();
 private final AtomicBoolean used=new AtomicBoolean();
 GuiSession(UUID owner){this.owner=owner;CURRENT.put(owner,this);}
 boolean claim(UUID actor){return owner.equals(actor)&&System.nanoTime()<expires&&CURRENT.get(owner)==this&&used.compareAndSet(false,true)&&CURRENT.remove(owner,this);}
 Runnable claimAction(UUID actor,Runnable action){return action!=null&&claim(actor)?action:null;}
 private volatile UUID formWorld;
 void markFormVisible(UUID world){formWorld=world;}
 static boolean hasVisibleForm(UUID owner,UUID world){
  GuiSession session=CURRENT.get(owner);
  return session!=null&&world.equals(session.formWorld)&&System.nanoTime()<session.expires;
 }
 static void expire(UUID owner){CURRENT.remove(owner);}
 void expire(){CURRENT.remove(owner,this);}
 static void clear(){CURRENT.clear();}
}
