package net.goui.cosmicdungeon.console.desktop;

import net.goui.cosmicdungeon.console.Feed;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.text.DefaultCaret;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/** All state is confined to this desktop's AWT event queue. */
final class ConsoleWindow {
    private static final Color INK = new Color(0xe1e7e5), GOLD=new Color(0xffd28c),
            BACKGROUND=new Color(0x10171c), PANEL=new Color(0x223239);
    static int history=2500;
    private final JFrame frame=new JFrame();
    private final JTextArea log=new JTextArea();
    private final JLabel title=new JLabel();
    private final Runnable changed;
    private final Set<Integer> expanded=new HashSet<>();
    private final JTextField search=new JTextField();
    private final JPanel groups=new JPanel();
    private JDialog dialog;
    private boolean paused;
    final Layout layout;
    Feed.Mask mask;

    ConsoleWindow(Layout l,Runnable changed,Consumer<ConsoleWindow> close,boolean restore) {
        layout=l;this.changed=changed;mask=Feed.Mask.of(l.filters);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.setAutoRequestFocus(!restore);
        frame.addWindowListener(new WindowAdapter(){
            @Override public void windowClosing(WindowEvent e){close.accept(ConsoleWindow.this);}
        });
        frame.setMinimumSize(new Dimension(380,180));
        var top=new JPanel(new BorderLayout());top.setBackground(PANEL);
        title.setForeground(GOLD);title.setBorder(BorderFactory.createEmptyBorder(0,10,0,5));
        title.setMinimumSize(new Dimension(0,18));
        var buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT,4,5));buttons.setOpaque(false);
        JButton pause=new JButton("Pause");
        pause.addActionListener(e->{paused=!paused;pause.setText(paused?"Resume":"Pause");if(!paused)follow();});
        buttons.add(pause);
        buttons.add(button("Copy",()->{
            String s=log.getSelectedText();
            try{Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(s==null?log.getText():s),null);}
            catch(IllegalStateException busy){Toolkit.getDefaultToolkit().beep();}
        }));
        buttons.add(button("Clear",this::clear));
        var gear=button("\u2699",this::settings);
        if(!gear.getFont().canDisplay('\u2699'))gear.setText("Filters");
        gear.setToolTipText("Rename window and choose feeds");buttons.add(gear);
        top.add(title,BorderLayout.CENTER);top.add(buttons,BorderLayout.EAST);frame.add(top,BorderLayout.NORTH);
        log.setEditable(false);log.setBackground(BACKGROUND);log.setForeground(INK);
        log.setFont(new Font(Font.MONOSPACED,Font.PLAIN,13));
        log.setLineWrap(true);log.setWrapStyleWord(true);log.setMargin(new Insets(7,8,7,8));
        ((DefaultCaret)log.getCaret()).setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
        frame.add(new JScrollPane(log),BorderLayout.CENTER);
        rename(l.name);
        frame.setBounds(bounds());
        frame.addComponentListener(new ComponentAdapter(){
            @Override public void componentMoved(ComponentEvent e){record();}
            @Override public void componentResized(ComponentEvent e){record();}
        });
        frame.setVisible(true);
        // A restored window should accept subsequent explicit focus requests.
        frame.setAutoRequestFocus(true);
    }
    private Rectangle bounds(){
        var displays=GraphicsEnvironment.getLocalGraphicsEnvironment();
        var devices=displays.getScreenDevices();
        var device=Arrays.stream(devices).filter(d->d.getIDstring().equals(layout.monitor)).findFirst()
                .orElseGet(displays::getDefaultScreenDevice);
        var config=device.getDefaultConfiguration();var r=config.getBounds();
        var inset=Toolkit.getDefaultToolkit().getScreenInsets(config);
        r.x+=inset.left;r.y+=inset.top;r.width-=inset.left+inset.right;r.height-=inset.top+inset.bottom;
        int width=Math.min(r.width,Math.max(380,layout.width)),height=Math.min(r.height,Math.max(180,layout.height));
        int x=Math.max(r.x,Math.min(layout.x,r.x+r.width-width)),y=Math.max(r.y,Math.min(layout.y,r.y+r.height-height));
        return new Rectangle(x,y,width,height);
    }
    private void record(){
        if(!frame.isShowing()||frame.getExtendedState()!=Frame.NORMAL)return;
        layout.x=frame.getX();layout.y=frame.getY();layout.width=frame.getWidth();layout.height=frame.getHeight();
        layout.monitor=frame.getGraphicsConfiguration().getDevice().getIDstring();changed.run();
    }
    private void rename(String name){
        String value=name.strip();
        if(value.isEmpty())return;
        layout.name=value.substring(0,Math.min(value.length(),64));
        title.putClientProperty("html.disable",Boolean.TRUE);
        title.setText(layout.name);frame.setTitle(layout.name+" — Cosmic Console");
    }
    void dispose(){frame.dispose();}
    void clear(){log.setText("");}
    private void follow(){log.setCaretPosition(log.getDocument().getLength());}
    void append(String text){
        log.append(text);
        trim();
        if(!paused)follow();
    }
    void trim(){
        int excess=log.getLineCount()-history-1;
        if(excess>0){
            try{log.replaceRange("",0,log.getLineStartOffset(excess));}
            catch(javax.swing.text.BadLocationException ignored){}
        }
    }
    private static JButton button(String name,Runnable run){
        var button=new JButton(name);button.setMargin(new Insets(3,7,3,7));button.addActionListener(e->run.run());return button;
    }
    private void refreshMask(){ mask=Feed.Mask.of(layout.filters);changed.run(); }
    private void set(List<Feed> feeds,boolean on){
        if(on)layout.filters.addAll(feeds);else layout.filters.removeAll(feeds);
        refreshMask();rebuild();
    }
    private void settings(){
        if(dialog!=null){dialog.setVisible(true);dialog.toFront();return;}
        dialog=new JDialog(frame,"Console settings",false);
        dialog.setDefaultCloseOperation(WindowConstants.HIDE_ON_CLOSE);
        var top=new JPanel(new BorderLayout(4,6));top.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        var name=new JTextField(layout.name);
        top.add(name,BorderLayout.CENTER);
        var apply=button("Rename",()->{rename(name.getText());name.setText(layout.name);changed.run();});
        name.addActionListener(e->apply.doClick());top.add(apply,BorderLayout.EAST);
        var row=new JPanel(new BorderLayout(4,0));row.add(new JLabel("Find feed"),BorderLayout.WEST);
        row.add(search,BorderLayout.CENTER);top.add(row,BorderLayout.SOUTH);
        search.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){rebuild();}
            public void removeUpdate(DocumentEvent e){rebuild();}
            public void changedUpdate(DocumentEvent e){rebuild();}
        });
        dialog.add(top,BorderLayout.NORTH);
        groups.setLayout(new BoxLayout(groups,BoxLayout.Y_AXIS));var scroller=new JScrollPane(groups);
        scroller.getVerticalScrollBar().setUnitIncrement(20);dialog.add(scroller,BorderLayout.CENTER);
        var bottom=new JPanel();
        bottom.add(button("All",()->set(List.of(Feed.values()),true)));
        bottom.add(button("None",()->set(List.of(Feed.values()),false)));
        bottom.add(button("Done",()->{apply.doClick();dialog.setVisible(false);}));dialog.add(bottom,BorderLayout.SOUTH);
        expanded.add(0);rebuild();
        dialog.setSize(410,Math.min(600,frame.getGraphicsConfiguration().getBounds().height-70));
        dialog.setLocationRelativeTo(frame);dialog.setVisible(true);
    }
    private void rebuild(){
        groups.removeAll();
        String query=search.getText().strip().toLowerCase(Locale.ROOT);
        for(int i=0;i<Feed.GROUPS.length;i++){
            int g=i;
            String group=Feed.GROUPS[i];
            var list=Arrays.stream(Feed.values()).filter(f->f.group==g&&
                    (group+" "+f.title).toLowerCase(Locale.ROOT).contains(query)).toList();
            if(list.isEmpty())continue;
            boolean open=!query.isEmpty()||expanded.contains(g);
            var row=new JPanel(new BorderLayout());
            var toggle=button((open?"− ":"+ ")+group+" ("+list.stream().filter(layout.filters::contains).count()+"/"+list.size()+")",
                    ()->{if(!expanded.remove(g))expanded.add(g);rebuild();});
            toggle.setHorizontalAlignment(SwingConstants.LEFT);
            row.add(toggle,BorderLayout.CENTER);var actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,2,0));
            actions.add(button("All",()->set(list,true)));actions.add(button("None",()->set(list,false)));
            row.add(actions,BorderLayout.EAST);row.setMaximumSize(new Dimension(Integer.MAX_VALUE,32));
            row.setAlignmentX(0);groups.add(row);
            if(open)for(Feed f:list){
                var check=new JCheckBox("   "+f.title,layout.filters.contains(f));
                check.setAlignmentX(0);
                check.addActionListener(e->{
                    if(check.isSelected())layout.filters.add(f);else layout.filters.remove(f);
                    refreshMask();toggle.setText("− "+group+" ("+list.stream().filter(layout.filters::contains).count()+"/"+list.size()+")");
                });groups.add(check);
            }
        }
        groups.revalidate();groups.repaint();
    }
}
