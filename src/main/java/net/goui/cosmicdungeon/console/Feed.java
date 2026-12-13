package net.goui.cosmicdungeon.console;

import java.util.EnumSet;

/** Stable names are stored locally. The two bitmaps are versioned on the wire. */
public enum Feed {
    HIT(0,"My damage to monsters"), HURT(0,"Damage I take from monsters"),
    OUTGOING(0,"Other outgoing damage"), INCOMING(0,"Other incoming damage"),
    BLOCK(0,"Blocked hits"), ABSORB(0,"Absorbed hits"), RESIST(0,"Resisted hits"),
    CRITICAL(0,"Critical hits"), MISS(0,"Misses"), DOT(0,"Damage over time"),
    ENVIRONMENT(0,"Environmental damage"), KILL(0,"Kills"), ASSIST(0,"Assists"), DEATH(0,"My deaths"),
    HEAL_DEALT(1,"Healing dealt"), HEAL_RECEIVED(1,"Healing received"), EXCESS(1,"Overhealing"),
    REGEN(1,"Regeneration"), BUFF(1,"Buff gained"), BUFF_RENEW(1,"Buff renewed"),
    BUFF_EXPIRE(1,"Buff expired"), BUFF_LOST(1,"Buff removed"), DEBUFF(1,"Debuff gained"),
    DEBUFF_RENEW(1,"Debuff renewed"), DEBUFF_EXPIRE(1,"Debuff expired"),
    CLEANSE(1,"Debuff cleansed"), IMMUNE(1,"Immunity"),
    PET_HIT(2,"Pet damage dealt"), PET_HURT(2,"Pet damage taken"), PET_HEAL(2,"Pet healing"),
    PET_KILL(2,"Pet kills"), PET_DEATH(2,"Pet deaths"), SUMMON(2,"Pet summons"), BREED(2,"Breeding"),
    REGROUP(2,"Regroup"), STANCE(2,"Stance changes"), RESCUE(2,"Rescue"),
    KIBBLE_GAIN(2,"Kibble gained"), KIBBLE_SPENT(2,"Kibble spent"),
    HIRE(3,"Hired"), DISMISS(3,"Dismissed"), HIRE_HIT(3,"Mercenary damage dealt"),
    HIRE_HURT(3,"Mercenary damage taken"), HIRE_HEAL(3,"Mercenary heals"), CAST(3,"Mercenary casts"),
    HIRE_REPAIR(3,"Mercenary repairs"), REST(3,"Rest"), RETURN(3,"Return"), HIRE_DEATH(3,"Mercenary deaths"),
    PARTICIPATION(3,"Participation warnings"),
    JOIN(4,"Joined"), LEAVE(4,"Left"), READY(4,"Ready"), INVITE(4,"Invitations"),
    DOWN(4,"Downed"), REVIVE(4,"Revived"), PARTY_HIT(4,"Party combat"), PARTY_HEAL(4,"Party healing"),
    PARTY_DEATH(4,"Party deaths"), SHARED(4,"Shared loot"), SPLIT(4,"Trace split"),
    CONTRIBUTION(4,"Resource contributions"), RESOURCE_USED(4,"Resources received"),
    ACTIVATE(5,"Skill activation"), SUCCESS(5,"Skill success"), FAILURE(5,"Skill failure"),
    CHARGES(5,"Charges"), COOLDOWN(5,"Cooldown ready"), UNLOCK(5,"Skill unlock"),
    PROGRESS(5,"Skill progress"), SKILL_LEVEL(5,"Skill level"), GAIN(5,"Resource gained"),
    SPEND(5,"Resource spent"), CAP(5,"Resource cap"),
    BREWED(6,"Brewed"), BREW_FAILED(6,"Failed brew"), INGREDIENTS(6,"Ingredients used"),
    FUEL(6,"Fuel used"), DURABILITY(6,"Durability change"), BREAK(6,"Equipment broken"),
    REPAIR_REQUEST(6,"Repair request"), REPAIR_QUOTE(6,"Repair quote"), REPAIR_CANCEL(6,"Repair cancelled"),
    REPAIR(6,"Completed Dragoon repairs"), PASSIVE_REPAIR(6,"Passive repairs"),
    PICKUP(7,"Pickup"), DROP(7,"Drop"), REWARD(7,"Rewards"), TRADE(7,"Trade"),
    PURCHASE(7,"Purchase"), SALE(7,"Sale"), EARNED(7,"Currency earned"), SPENT(7,"Currency spent"),
    TRANSFER(7,"Currency transfer"), FULL(7,"Full inventory"), RECOVERY(7,"Recovery available"),
    START(8,"Run started"), ENTRY(8,"Dungeon entry"), OBJECTIVE(8,"Objectives"),
    BOSS(8,"Boss phase"), CHECKPOINT(8,"Checkpoint"), DISCOVERY(8,"Discovery"), NOTE(8,"Map note revealed"),
    FLAG(8,"Flag"), RESPAWN(8,"Respawn"), RIFT(8,"Rift"), COMPLETE(8,"Completion"),
    FORFEIT(8,"Forfeit"), RESET(8,"Reset"),
    XP(9,"XP"), LEVEL(9,"Level"), FACTION(9,"Faction"), ACHIEVEMENT(9,"Achievement"),
    TUTORIAL(9,"Tutorial"), WARNING(9,"Player warnings"), REFUSED(9,"Action refused"), TIME(9,"Remaining time");

    public static final String[] GROUPS={"My combat","Health and effects","My pets","Mercenaries","Party",
            "Class and skills","Crafting and equipment","Loot and economy","Dungeon and exploration","Progress and notices"};
    public final int group;
    public final String title;
    Feed(int group,String title){ this.group=group; this.title=title; }

    public record Mask(long low,long high) {
        public static final Mask EMPTY = new Mask(0,0);
        public boolean matches(Mask other) { return ((low & other.low) | (high & other.high)) != 0; }
        public Mask union(Mask other) { return new Mask(low|other.low,high|other.high); }
        public static Mask of(Feed... entries){
            long a=0,b=0;
            for(var f:entries){
                if(f.ordinal()<64)a|=1L<<f.ordinal();
                else b|=1L<<(f.ordinal()-64);
            }
            return new Mask(a,b);
        }
        public static Mask of(EnumSet<Feed> s){ return of(s.toArray(Feed[]::new)); }
    }
}
