package net.goui.cosmicdungeon.console.desktop;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.*;
import javax.swing.Timer;
import net.goui.cosmicdungeon.console.Feed;

/**
 * Entry point of the single desktop child. Minecraft explicitly sets java.awt.headless=true.
 * JDK only, fixed binary input format over the parent's private pipes. No listener or commands.
 */
public final class ConsoleDesktop {
    // The input thread snapshots destinations when each line arrives. Only Swing touches windows.
    private volatile Map<ConsoleWindow,Feed.Mask> routes=Map.of();
    private record Item(long sequence,long time,Feed.Mask mask,String text,boolean reply,Map<ConsoleWindow,Feed.Mask> routes){}
    private static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());
    private final DataOutputStream messages=new DataOutputStream(new BufferedOutputStream(System.out));
    private final List<ConsoleWindow> windows=new ArrayList<>();
    private final ArrayBlockingQueue<Item> events=new ArrayBlockingQueue<>(4096);
    private final AtomicBoolean stopped=new AtomicBoolean();
    private final Path path;
    private final Timer save=new Timer(300,e->save()),update=new Timer(50,e->drain());
    private Layout.Profile profile;
    private JDialog preferences;
    private final DefaultComboBoxModel<Layout> archived=new DefaultComboBoxModel<>();
    private Feed.Mask active;
    private final Timer heartbeat=new Timer(3000,e->{
        try{messages.writeByte(3);messages.flush();}catch(IOException lost){stop();}
    });
    private ConsoleDesktop(Path path){this.path=path;save.setRepeats(false);}
    private void save(){
        try{profile.save(path,windows.stream().map(w->w.layout).toList());}
        catch(IOException | RuntimeException failed){answer(-1,false);}
    }
    private void answer(long id,boolean accepted){
        try{messages.writeByte(2);messages.writeLong(id);messages.writeBoolean(accepted);messages.flush();}
        catch(IOException closed){stop();}
    }
    private void changed(){
        if(stopped.get())return;
        var selected=Feed.Mask.EMPTY;
        var next=new LinkedHashMap<ConsoleWindow,Feed.Mask>();
        for(var w:windows){selected=selected.union(w.mask);next.put(w,w.mask);}
        routes=Map.copyOf(next);
        if(!selected.equals(active)){
            active=selected;
            try{messages.writeByte(1);messages.writeLong(active.low());messages.writeLong(active.high());messages.flush();}
            catch(IOException lost){stop();}
        }
        save.restart();
    }
    private void stylesChanged(){
        windows.forEach(ConsoleWindow::stylesChanged);
        save.restart();
    }
    private void stopIfEmpty(){
        if(windows.isEmpty()&&preferences==null)stop();
    }
    private void add(Layout layout,boolean restore){
        if(windows.size()>=Layout.MAX_WINDOWS){answer(-2,false);return;}
        ConsoleWindow.segmentBudget=150000/Math.max(6,windows.size()+1);
        windows.forEach(ConsoleWindow::trim);
        windows.add(new ConsoleWindow(layout,this::changed,w->{
            windows.remove(w);
            ConsoleWindow.segmentBudget=150000/Math.max(6,windows.size());
            profile.closed.addFirst(w.layout);
            archived.insertElementAt(w.layout,0);
            archived.setSelectedItem(w.layout);
            w.dispose();changed();stopIfEmpty();
        },restore,profile,this::stylesChanged));
    }
    private void create(){
        if(windows.size()+profile.closed.size()>=Layout.MAX_SAVED){
            answer(-3,false);settings();return;
        }
        add(new Layout(windows.size()+1),false);changed();
    }
    private void settings(){
        if(preferences!=null){preferences.toFront();return;}
        var dialog=new JDialog((java.awt.Frame)null,"Cosmic Console Settings",false);
        preferences=dialog;
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.addWindowListener(new java.awt.event.WindowAdapter(){
            @Override public void windowClosed(java.awt.event.WindowEvent e){
                preferences=null;
                stopIfEmpty();
            }
        });
        dialog.add(new ConsoleSettings(profile,null,this::stylesChanged).appearance(),java.awt.BorderLayout.CENTER);
        var picker=new JComboBox<>(archived);
        var renderer=new DefaultListCellRenderer();
        renderer.putClientProperty("html.disable",Boolean.TRUE);
        picker.setRenderer((list,value,index,selected,focus) -> renderer.getListCellRendererComponent(list,
                value==null?"No closed consoles":value.name+"  ·  "+value.id.toString().substring(0,8),
                index,selected,focus));
        var controls=new JPanel();
        var restore=new JButton("Restore");
        restore.addActionListener(e->{
            Layout layout=(Layout)picker.getSelectedItem();
            if(layout==null)return;
            if(windows.size()>=Layout.MAX_WINDOWS){answer(-2,false);return;}
            profile.closed.remove(layout);archived.removeElement(layout);
            add(layout,false);changed();
        });
        var forget=new JButton("Forget");
        forget.addActionListener(e->{
            Layout layout=(Layout)picker.getSelectedItem();
            if(layout==null||JOptionPane.showConfirmDialog(dialog,"Forget this closed console, its filters and its local rules?",
                    "Forget console",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
            profile.forget(layout);archived.removeElement(layout);save.restart();
        });
        var done=new JButton("Done");
        done.addActionListener(e->dialog.dispose());
        controls.add(restore);controls.add(forget);controls.add(done);
        var bottom=new JPanel(new java.awt.BorderLayout(0,6));
        bottom.setBorder(BorderFactory.createEmptyBorder(8,10,8,10));
        bottom.add(StyleFields.field("Closed consoles",picker),java.awt.BorderLayout.NORTH);
        bottom.add(controls,java.awt.BorderLayout.SOUTH);
        dialog.add(bottom,java.awt.BorderLayout.SOUTH);
        dialog.setMinimumSize(new java.awt.Dimension(460,350));
        dialog.setSize(560,420);dialog.setLocationRelativeTo(null);dialog.setVisible(true);
    }
    private void setMode(boolean low){
        ConsoleWindow.history=low?500:2500;
        windows.forEach(ConsoleWindow::trim);
        update.setDelay(low?250:50);update.setInitialDelay(update.getDelay());
    }
    private void drain(){
        if(events.isEmpty())return;
        var lines=new LinkedHashMap<ConsoleWindow,StringBuilder>();
        var sent=new ArrayList<Long>();
        // Bound queued text per update, including worst-case one-character matching rules.
        int characters=0;
        for(int i=0;i<2048&&characters<16384;i++){
            Item item=events.poll();if(item==null)break;
            characters+=item.text.length()+16;
            boolean accepted=false;
            String stamp=CLOCK.format(Instant.ofEpochMilli(item.time));
            for(var w:windows)if(item.mask.matches(item.routes.getOrDefault(w,Feed.Mask.EMPTY))){
                accepted=true;
                lines.computeIfAbsent(w,k->new StringBuilder()).append('[').append(stamp).append("] ").append(item.text).append('\n');
            }
            if(item.reply){
                if(accepted)sent.add(item.sequence);else answer(item.sequence,false);
            }
        }
        try{
            lines.forEach((w,text)->w.append(text.toString()));
            for(long id:sent)answer(id,true);
        }catch(RuntimeException failure){stop(2);}
    }
    private void stop(){stop(0);}
    private void stop(int code){
        if(!stopped.compareAndSet(false,true))return;
        SwingUtilities.invokeLater(()->{
            heartbeat.stop();update.stop();save.stop();save();
            for(var window:windows)window.dispose();
            System.exit(code);
        });
    }
    private void run(boolean low,boolean create,boolean showSettings) throws Exception {
        profile=Layout.Profile.load(path);
        SwingUtilities.invokeAndWait(()->{
            setMode(low);
            for(Layout layout:profile.closed)archived.addElement(layout);
            for(Layout layout:profile.open)add(layout,true);
            if(showSettings)settings();
            if(create)create();
            if(windows.isEmpty()&&preferences==null){stop();return;}
            changed();update.start();heartbeat.start();
        });
        DataInputStream input=new DataInputStream(new BufferedInputStream(System.in));
        try{
            while(!stopped.get()){
                switch(input.read()){
                    case 1 -> events.put(new Item(input.readLong(),input.readLong(),new Feed.Mask(input.readLong(),input.readLong()),input.readUTF(),input.readBoolean(),routes));
                    case 2 -> SwingUtilities.invokeLater(this::create);
                    case 3 -> SwingUtilities.invokeAndWait(()->{events.clear();windows.forEach(ConsoleWindow::clear);});
                    case 4 -> {boolean lowMode=input.readBoolean();SwingUtilities.invokeLater(()->setMode(lowMode));}
                    case 5 -> SwingUtilities.invokeLater(this::settings);
                    default -> {return;}
                }
            }
        }finally{stop();}
    }
    public static void main(String[] args) throws Exception {
        var desktop=new ConsoleDesktop(Path.of(args[0]));
        ProcessHandle.current().parent().ifPresent(p->p.onExit().thenRun(desktop::stop));
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        try{desktop.run(Boolean.parseBoolean(args[1]),Boolean.parseBoolean(args[2]),args.length>3&&Boolean.parseBoolean(args[3]));}
        catch(Exception failure){failure.printStackTrace(System.err);System.exit(2);}
    }
}
