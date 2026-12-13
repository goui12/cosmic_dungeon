package net.goui.cosmicdungeon.console;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.*;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Client requests contain only the union of the feed selectors, never a subject or party. */
@EventBusSubscriber(modid="cosmicdungeon")
public final class ConsoleWire {
    private ConsoleWire(){}
    static final int BATCH=48;
    public static volatile Consumer<Lines> receiver=ignored->{};
    public record Select(Feed.Mask mask) implements CustomPacketPayload {
        static final Type<Select> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("cosmicdungeon","console_select"));
        static final StreamCodec<RegistryFriendlyByteBuf,Select> CODEC=new StreamCodec<>(){
            public Select decode(RegistryFriendlyByteBuf b){return new Select(new Feed.Mask(b.readLong(),b.readLong()));}
            public void encode(RegistryFriendlyByteBuf b,Select p){b.writeLong(p.mask.low());b.writeLong(p.mask.high());}
        };
        public Type<Select> type(){return TYPE;}
    }
    public record Line(Feed.Mask mask,long sequence,long millis,String text,Optional<Component> original,boolean overlay){}
    public record Lines(boolean allowed,List<Line> lines) implements CustomPacketPayload {
        static final Type<Lines> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("cosmicdungeon","console_lines"));
        static final StreamCodec<RegistryFriendlyByteBuf,Lines> CODEC=new StreamCodec<>(){
            public Lines decode(RegistryFriendlyByteBuf b){
                boolean allowed=b.readBoolean();int size=b.readVarInt();
                if(size<0||size>BATCH)throw new IllegalArgumentException("Console batch size");
                var lines=new ArrayList<Line>(size);
                for(int i=0;i<size;i++)lines.add(new Line(new Feed.Mask(b.readLong(),b.readLong()),
                        b.readLong(),b.readLong(),b.readUtf(512),ComponentSerialization.OPTIONAL_STREAM_CODEC.decode(b),b.readBoolean()));
                return new Lines(allowed,List.copyOf(lines));
            }
            public void encode(RegistryFriendlyByteBuf b,Lines msg){
                b.writeBoolean(msg.allowed);b.writeVarInt(msg.lines.size());
                for(Line line:msg.lines){
                    b.writeLong(line.mask.low());b.writeLong(line.mask.high());
                    b.writeLong(line.sequence);b.writeLong(line.millis);b.writeUtf(line.text,512);
                    ComponentSerialization.OPTIONAL_STREAM_CODEC.encode(b,line.original);b.writeBoolean(line.overlay);
                }
            }
        };
        public Type<Lines> type(){return TYPE;}
    }
    @SubscribeEvent public static void register(RegisterPayloadHandlersEvent event){
        var registrar=event.registrar("cosmic-console-1");
        registrar.playToServer(Select.TYPE,Select.CODEC,(p,c)->c.enqueueWork(()->{
            if(c.player() instanceof ServerPlayer sp)ConsoleEvents.subscribe(sp,p.mask);
        }));
        registrar.playToClient(Lines.TYPE,Lines.CODEC,(p,c)->c.enqueueWork(()->receiver.accept(p)));
    }
}
