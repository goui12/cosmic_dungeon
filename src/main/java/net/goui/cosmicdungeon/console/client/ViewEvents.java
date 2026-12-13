package net.goui.cosmicdungeon.console.client;

import java.util.*;
import net.goui.cosmicdungeon.network.*;
import static net.goui.cosmicdungeon.console.Feed.*;
import static net.goui.cosmicdungeon.console.client.ConsoleClient.local;

/** Only player-facing, server-authored views that have already been delivered to this client. */
public final class ViewEvents {
    private ViewEvents(){}
    private static PartyPayloads.View party;
    private static final Map<UUID,String> visibleBossNames=new LinkedHashMap<>();
    static void visibleBoss(net.minecraft.client.gui.components.LerpingBossEvent boss){
        if(!ConsoleClient.listening())return;
        var id=boss.getId();var title=boss.getName().getString();
        if(!title.equals(visibleBossNames.put(id,title)))local("Boss bar · "+title,BOSS);
        if(visibleBossNames.size()>64)visibleBossNames.remove(visibleBossNames.keySet().iterator().next());
    }
    private static ClassSkillPayloads.View skills;
    private static TutorialHintsPayload hints;
    private static TradePayloads.S2C_TradeState trade;
    private static CurrencyBalancePayload balance;
    private static BogatyrPayloads.View pack;
    private static ClassResourcePayloads.View resources;
    static void clear(){party=null;skills=null;hints=null;trade=null;balance=null;pack=null;resources=null;visibleBossNames.clear();}
    public static void accept(Object view){
        if(!ConsoleClient.listening())return;
        if(view instanceof PartyPayloads.View next)party(next);
        else if(view instanceof PartyPayloads.RevivePrompt next)local("Revive requested for "+next.name()+".",DOWN);
        else if(view instanceof ClassSkillPayloads.View next)skills(next);
        else if(view instanceof BogatyrPayloads.View next){
            if(pack!=null&&pack.run()==next.run()&&next.modesEnabled()&&next.revision()>pack.revision()
                    &&pack.mode()!=next.mode())local("Pack stance · "+next.mode()+".",STANCE);
            pack=next;
        }else if(view instanceof ClassResourcePayloads.View next){
            var old=resources;
            if(old!=null&&old.runId()==next.runId()&&next.active()&&next.resourceId().equals(old.resourceId())){
                if(next.revision()<=old.revision())return;
                int n=next.amount()-old.amount();
                boolean kibble="kibble".equalsIgnoreCase(next.resourceId());
                if(n!=0)local(next.resourceId()+" · "+(n>0?"+":"")+n+" ("+next.amount()+"/"+next.cap()+").",
                        n>0?GAIN:SPEND,kibble?(n>0?KIBBLE_GAIN:KIBBLE_SPENT):(n>0?GAIN:SPEND),
                        next.amount()==next.cap()?CAP:(n>0?GAIN:SPEND));
            }
            resources=next;
        }else if(view instanceof TutorialHintsPayload next){
            if(next.run()>0&&(hints==null||next.run()!=hints.run()||next.blooms()!=hints.blooms())){
                if(next.blooms()>=0)local("Tutorial · "+next.blooms()+" blooms.",TUTORIAL,OBJECTIVE);
                else if(hints!=null&&hints.run()==next.run()&&hints.blooms()>=0)
                    local("Spectral Bloom discovered.",DISCOVERY,OBJECTIVE,TUTORIAL);
            }
            if(next.pad().isPresent()&&(hints==null||!next.pad().equals(hints.pad())))
                local("A tutorial pad was marked.",CHECKPOINT,TUTORIAL,NOTE);
            hints=next;
        }else if(view instanceof QuestAcceptedPayload)local("Quest accepted.",OBJECTIVE);
        else if(view instanceof VendorPayloads.S2C_VendorPurchaseResult next)
            local("Vendor · "+next.message(),next.ok()?PURCHASE:REFUSED);
        else if(view instanceof VendorPayloads.S2C_VendorSaleQuote next)
            local("Sale quote · "+next.totalTrace()+" Trace.",SALE);
        else if(view instanceof TradePayloads.S2C_TradeState next){
            if(!next.equals(trade))local("Trade with "+next.otherName()+" · "+next.selfOfferedTrace()
                    +" for "+next.otherOfferedTrace()+" Trace. "+next.statusMessage(),TRADE);
            trade=next;
        }else if(view instanceof CurrencyBalancePayload next){
            var old=balance;
            if(old!=null&&next.owner().equals(old.owner())){
                if(next.revision()<=old.revision())return;
                if(next.balance()<old.balance())local("Trace spent · "+(old.balance()-next.balance())+".",SPENT);
            }
            balance=next;
        }
    }
    private static void skills(ClassSkillPayloads.View next){
        var old=skills;
        if(old!=null&&old.run()==next.run()&&old.revision()>=next.revision())return;
        skills=next;
        if(old==null||next.run()<=0||next.run()!=old.run()||!old.classId().equals(next.classId()))return;
        for(var a:next.slots())for(var b:old.slots())if(a.slot()==b.slot()&&!a.abilityId().isEmpty()){
            if(!a.abilityId().equals(b.abilityId()))local(a.title()+" unlocked.",UNLOCK);
            else{
                if(a.charge()!=b.charge())local(a.title()+" · "+a.charge()+"/"+a.maxCharge()+" charges.",CHARGES);
                if(a.remainingTicks()==0&&b.remainingTicks()>0)local(a.title()+" is ready.",COOLDOWN);
                if(a.remainingTicks()>0&&b.remainingTicks()==0)local(a.title()+" activated.",ACTIVATE);
            }
        }
        for(var a:next.tracks())for(var b:old.tracks())if(a.id().equals(b.id())){
            if(a.level()>b.level())local(a.title()+" reached level "+a.level()+".",SKILL_LEVEL,PROGRESS);
            else if(a.progress()>b.progress())local(a.title()+" · "+a.progress()+"/"+a.next()+".",PROGRESS);
        }
    }
    private static String key(PartyPayloads.Member m){return m.memberId().isEmpty()?m.name():m.memberId();}
    private static void party(PartyPayloads.View next){
        var old=party;
        if(old!=null&&next.containerId()==old.containerId()&&next.state().revision()<old.state().revision())return;
        party=next;
        if(!next.invitation().inviter().isBlank()&&(old==null||!next.invitation().equals(old.invitation())))
            local("Party invitation from "+next.invitation().inviter()+".",INVITE);
        if(old==null)return;
        if(next.state().countdownSeconds()>0&&next.state().countdownSeconds()!=old.state().countdownSeconds())
            local("Dungeon countdown · "+next.state().countdownSeconds()+" seconds.",TIME);
        var previous=new HashMap<String,PartyPayloads.Member>();
        old.members().forEach(m->previous.put(key(m),m));
        for(var m:next.members()){
            var then=previous.remove(key(m));
            if(then==null)local(m.name()+" joined the party.",m.mercenary()?HIRE:JOIN);
            else{
                if(then.ready()!=m.ready())local(m.name()+(m.ready()?" is ready.":" is no longer ready."),READY);
                if(!then.vitals().state().equals(m.vitals().state())){
                    if(m.vitals().state().equals("DEAD"))local(m.name()+" is down.",DOWN);
                    if(then.vitals().state().equals("DEAD")&&m.vitals().state().equals("ACTIVE"))
                        local(m.name()+" revived.",REVIVE);
                }
            }
        }
        previous.values().forEach(m->local(m.name()+" left the party.",m.mercenary()?DISMISS:LEAVE));
        for(var a:next.mercenaries())for(var b:old.mercenaries())
            if(a.owner().equals(b.owner())&&a.name().equals(b.name())&&!a.status().equals(b.status())){
                if(!a.recovery().id().isEmpty())local(a.name()+" can be recovered.",RECOVERY);
            }
    }
}
