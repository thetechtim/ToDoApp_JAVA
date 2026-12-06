package de.todoapp;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.List;
import java.util.prefs.Preferences;

/** Java desktop view inspired by the Klar web app. */
public final class TodoApp extends JFrame {
    private static final Color GREEN = new Color(23, 124, 105);
    private static final Color[] GROUP_COLORS = { new Color(220,115,84), new Color(214,166,73), new Color(129,169,155) };
    private static final Preferences PREFS = Preferences.userNodeForPackage(TodoApp.class);
    private final TodoService service;
    private final JPanel root = new JPanel(new BorderLayout()), sidebar = new JPanel();
    private final JPanel list = new JPanel(), insights = new JPanel();
    private final JLabel crumb = label("Alle Aufgaben","ink",12,Font.BOLD), title = label("Alles im Blick.","ink",30,Font.BOLD);
    private final JLabel subtitle = label("Sortiere deinen Kopf. Der Rest kommt Schritt für Schritt.","muted",12,Font.PLAIN);
    private final JLabel listTitle = label("Offene Aufgaben","ink",15,Font.BOLD), total = label("0","muted",10,Font.PLAIN);
    private final JLabel focus = label("Du hast Raum für das Wesentliche.","focusInk",16,Font.BOLD);
    private final JLabel focusCopy = label("Wähle eine wichtige Aufgabe und bring sie in Ruhe zu Ende.","muted",10,Font.PLAIN);
    private final JLabel progressText = label("0 von 0","green",10,Font.BOLD), foot = label("Alles hat seinen Platz. Ganz ohne Druck.","muted",9,Font.PLAIN);
    private final JLabel fileInfo = label("","muted",9,Font.PLAIN);
    private final JTextField search = new JTextField();
    private final JProgressBar progress = new JProgressBar(0,100);
    private final List<JButton> navButtons = new ArrayList<>();
    private final List<JLabel> navCounts = new ArrayList<>();
    private final Map<Priority,JLabel> groupCounts = new EnumMap<>(Priority.class);
    private String view="all", query=""; private boolean reverse, dark;

    private TodoApp(TodoService service) {
        super("Klar — Aufgaben, auf einen Blick"); this.service=service;
        dark=PREFS.getBoolean("darkMode",false); setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900,650)); setSize(1220,800); setLocationRelativeTo(null);
        setContentPane(root); build(); theme(); refresh();
    }

    private void build() {
        sidebar.setLayout(new BoxLayout(sidebar,BoxLayout.Y_AXIS)); sidebar.setBorder(new EmptyBorder(25,19,18,19)); sidebar.setPreferredSize(new Dimension(232,0));
        JPanel brand=new JPanel(new FlowLayout(FlowLayout.LEFT,9,0)); brand.setOpaque(false);
        JLabel mark=label("✓","green",16,Font.BOLD); mark.putClientProperty("role","mint"); mark.setOpaque(true); mark.setBackground(new Color(231,242,238)); mark.setHorizontalAlignment(SwingConstants.CENTER); mark.setPreferredSize(new Dimension(29,29));
        brand.add(mark); brand.add(label("klar","ink",23,Font.BOLD)); sidebar.add(brand); sidebar.add(Box.createVerticalStrut(25));
        JButton add=button("＋   Aufgabe hinzufügen","accent"); add.setHorizontalAlignment(SwingConstants.LEFT); add.setMaximumSize(new Dimension(400,40)); add.addActionListener(e->edit(null)); sidebar.add(add);
        sidebar.add(Box.createVerticalStrut(25)); sidebar.add(label("ÜBERSICHT","muted",9,Font.BOLD)); sidebar.add(Box.createVerticalStrut(8));
        nav("▦","Alle Aufgaben","all"); nav("✓","Erledigt","completed");
        sidebar.add(Box.createVerticalStrut(23)); sidebar.add(label("DEINE GRUPPEN","muted",9,Font.BOLD)); sidebar.add(Box.createVerticalStrut(8));
        nav("●","Jetzt wichtig","HIGH"); nav("●","Als Nächstes","MEDIUM"); nav("●","Irgendwann","LOW");
        sidebar.add(Box.createVerticalGlue());
        JPanel note=card(); note.setLayout(new BorderLayout(8,0)); note.setBorder(new EmptyBorder(12,10,12,10)); note.add(label("✳","green",16,Font.PLAIN),BorderLayout.WEST);
        note.add(label("<html><b>Eine Sache nach der anderen.</b><br>Du musst nicht alles heute schaffen.</html>","muted",9,Font.PLAIN),BorderLayout.CENTER); sidebar.add(note);
        root.add(sidebar,BorderLayout.WEST);
        JPanel main=new JPanel(new BorderLayout()); main.add(topbar(),BorderLayout.NORTH); main.add(workspace(),BorderLayout.CENTER); root.add(main,BorderLayout.CENTER);
    }

    private void nav(String icon,String name,String target) {
        JPanel row=new JPanel(new BorderLayout(7,0)); row.setOpaque(false); row.setMaximumSize(new Dimension(400,36));
        JButton b=button(icon+"   "+name,"nav"); b.setHorizontalAlignment(SwingConstants.LEFT); b.putClientProperty("target",target); b.addActionListener(e->{view=target;refresh();});
        JLabel count=label("0","muted",9,Font.PLAIN); count.setHorizontalAlignment(SwingConstants.RIGHT); row.add(b,BorderLayout.CENTER); row.add(count,BorderLayout.EAST); sidebar.add(row); navButtons.add(b); navCounts.add(count);
    }

    private JPanel topbar() {
        JPanel p=new JPanel(new BorderLayout(14,0)); p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,color("line")),new EmptyBorder(14,32,14,30)));
        p.add(crumb,BorderLayout.WEST); JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0)); actions.setOpaque(false);
        search.setPreferredSize(new Dimension(170,32)); search.setFont(new Font("SansSerif",Font.PLAIN,11)); search.setToolTipText("Aufgaben durchsuchen"); search.putClientProperty("role","field"); search.setBorder(BorderFactory.createCompoundBorder(new LineBorder(color("line")),new EmptyBorder(5,8,5,8)));
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){find();}public void removeUpdate(javax.swing.event.DocumentEvent e){find();}public void changedUpdate(javax.swing.event.DocumentEvent e){find();}private void find(){query=search.getText();refresh();}});
        JButton open=button("Öffnen","quiet"); open.addActionListener(e->open()); JButton save=button("Speichern unter…","quiet"); save.addActionListener(e->saveAs());
        JButton theme=button("◐","quiet"); theme.setToolTipText("Darstellung wechseln"); theme.addActionListener(e->{dark=!dark;PREFS.putBoolean("darkMode",dark);theme();});
        actions.add(search);actions.add(open);actions.add(save);actions.add(theme);p.add(actions,BorderLayout.EAST);return p;
    }

    private JPanel workspace() {
        JPanel outer=new JPanel(new GridBagLayout()); outer.setBorder(new EmptyBorder(34,36,22,32));
        JPanel left=new JPanel(new BorderLayout(0,16));left.setOpaque(false);
        JPanel intro=new JPanel();intro.setLayout(new BoxLayout(intro,BoxLayout.Y_AXIS));intro.setOpaque(false);
        intro.add(label("●  DEIN PERSÖNLICHER ÜBERBLICK","muted",9,Font.BOLD));intro.add(Box.createVerticalStrut(12));intro.add(title);intro.add(Box.createVerticalStrut(5));intro.add(subtitle);
        JPanel toolbar=new JPanel(new BorderLayout());toolbar.setOpaque(false);toolbar.setBorder(BorderFactory.createMatteBorder(0,0,1,0,color("line")));
        JPanel heading=new JPanel(new FlowLayout(FlowLayout.LEFT,9,8));heading.setOpaque(false);heading.add(listTitle);heading.add(total);toolbar.add(heading,BorderLayout.WEST);
        JButton sort=button("☷  Wichtigkeit  ⌄","quiet");sort.addActionListener(e->{reverse=!reverse;refresh();});toolbar.add(sort,BorderLayout.EAST);
        list.setLayout(new BoxLayout(list,BoxLayout.Y_AXIS));list.setOpaque(false);JScrollPane scroll=new JScrollPane(list);scroll.setBorder(null);scroll.setOpaque(false);scroll.getViewport().setOpaque(false);scroll.getVerticalScrollBar().setUnitIncrement(16);
        JButton quick=button("＋   Aufgabe hinzufügen","quick");quick.setHorizontalAlignment(SwingConstants.LEFT);quick.addActionListener(e->edit(null));
        JPanel tasks=new JPanel(new BorderLayout());tasks.setOpaque(false);tasks.add(scroll,BorderLayout.CENTER);tasks.add(quick,BorderLayout.SOUTH);
        JPanel mid=new JPanel(new BorderLayout(0,7));mid.setOpaque(false);mid.add(toolbar,BorderLayout.NORTH);mid.add(tasks,BorderLayout.CENTER);left.add(intro,BorderLayout.NORTH);left.add(mid,BorderLayout.CENTER);
        insights.setLayout(new BoxLayout(insights,BoxLayout.Y_AXIS));insights.setOpaque(false);insights.setBorder(new EmptyBorder(12,0,0,0));insights.add(focusCard());insights.add(Box.createVerticalStrut(12));insights.add(groupCard());insights.add(Box.createVerticalStrut(12));insights.add(quoteCard());fileInfo.setBorder(new EmptyBorder(11,2,0,0));insights.add(fileInfo);
        GridBagConstraints c=new GridBagConstraints();c.gridx=0;c.gridy=0;c.weightx=1;c.weighty=1;c.fill=GridBagConstraints.BOTH;c.insets=new Insets(0,0,0,38);outer.add(left,c);
        c.gridx=1;c.weightx=0;c.insets=new Insets(0,0,0,0);outer.add(insights,c);return outer;
    }

    private JPanel focusCard() {
        JPanel p=card();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBorder(new EmptyBorder(15,15,14,15));
        p.add(label("✳   DEIN FOKUS","green",9,Font.BOLD));p.add(Box.createVerticalStrut(14));focus.setAlignmentX(LEFT_ALIGNMENT);p.add(focus);p.add(Box.createVerticalStrut(7));focusCopy.setAlignmentX(LEFT_ALIGNMENT);p.add(focusCopy);p.add(Box.createVerticalStrut(15));
        JPanel meta=new JPanel(new BorderLayout());meta.setOpaque(false);meta.add(label("Dein Fortschritt","muted",9,Font.PLAIN),BorderLayout.WEST);meta.add(progressText,BorderLayout.EAST);p.add(meta);
        progress.setPreferredSize(new Dimension(200,9));progress.setMinimumSize(new Dimension(80,9));progress.setBorderPainted(false);progress.setOpaque(true);progress.setForeground(GREEN);progress.setBackground(new Color(223,233,225));progress.setAlignmentX(LEFT_ALIGNMENT);p.add(Box.createVerticalStrut(6));p.add(progress);p.setMaximumSize(new Dimension(300,190));return p;
    }
    private JPanel groupCard() {
        JPanel p=card();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBorder(new EmptyBorder(14,14,10,14));
        p.add(label("GUT SORTIERT","muted",8,Font.BOLD));p.add(Box.createVerticalStrut(5));p.add(label("Deine Prioritäten","ink",13,Font.BOLD));p.add(Box.createVerticalStrut(9));
        for(Priority priority:Priority.values()){JPanel row=new JPanel(new BorderLayout());row.setOpaque(false);JButton b=button("●   "+priority.label(),"priority");b.setHorizontalAlignment(SwingConstants.LEFT);b.putClientProperty("priority",priority);b.addActionListener(e->{view=priority.name();refresh();});JLabel count=label("0","muted",9,Font.BOLD);JPanel action=new JPanel(new FlowLayout(FlowLayout.RIGHT,0,3));action.setOpaque(false);action.add(count);action.add(label("  ›","muted",15,Font.PLAIN));row.add(b,BorderLayout.CENTER);row.add(action,BorderLayout.EAST);p.add(row);groupCounts.put(priority,count);}
        p.add(foot);p.setMaximumSize(new Dimension(300,190));return p;
    }
    private JPanel quoteCard(){JPanel p=new JPanel(new BorderLayout());p.putClientProperty("role","quote");p.setBackground(new Color(40,59,51));p.setBorder(new EmptyBorder(13,14,13,14));p.add(label("<html>“ Du musst nicht alles auf einmal tun.<br>Nur das Nächste.<br><br><small>EIN SCHRITT REICHT.　✳</small></html>","quoteText",10,Font.BOLD));p.setMaximumSize(new Dimension(300,100));return p;}

    private void refresh() {
        List<Todo> all=new ArrayList<>(service.todos());List<Todo> open=all.stream().filter(t->!t.done()).toList();List<Todo> done=all.stream().filter(Todo::done).toList();
        for(int i=0;i<navButtons.size();i++){JButton b=navButtons.get(i);String target=(String)b.getClientProperty("target");long n=target.equals("all")?open.size():target.equals("completed")?done.size():open.stream().filter(t->t.priority().name().equals(target)).count();navCounts.get(i).setText(""+n);b.setBackground(view.equals(target)?color("mint"):color("sidebar"));b.setForeground(view.equals(target)?color("green"):color("muted"));}
        for(Priority p:Priority.values())groupCounts.get(p).setText(""+open.stream().filter(t->t.priority()==p).count());
        long checked=done.size();int taskCount=all.size();progressText.setText(checked+" von "+taskCount);progress.setValue(taskCount==0?0:(int)(checked*100/taskCount));
        boolean allDone=!all.isEmpty()&&done.size()==all.size();focus.setText(allDone?"Gut gemacht. Du bist dran geblieben.":"Du hast Raum für das Wesentliche.");focusCopy.setText(allDone?"Jede Aufgabe erledigt. Genieß den freien Kopf.":all.stream().anyMatch(t->t.priority()==Priority.HIGH&&!t.done())?"Hier wartet etwas Wichtiges auf deine Aufmerksamkeit.":"Wähle eine wichtige Aufgabe und bring sie in Ruhe zu Ende.");
        foot.setText(open.isEmpty()?"Alles hat seinen Platz. Ganz ohne Druck.":"Jede Aufgabe hat ihren Platz.");
        List<Todo> visible=new ArrayList<>();for(Todo t:all){boolean show=view.equals("completed")?t.done():!t.done()&&(view.equals("all")||t.priority().name().equals(view));if(show&&(query.isBlank()||t.title().toLowerCase(Locale.GERMAN).contains(query.toLowerCase(Locale.GERMAN))))visible.add(t);}
        crumb.setText(viewName());title.setText(titleForView());subtitle.setText(subtitleForView());listTitle.setText(view.equals("completed")?"Erledigte Aufgaben":view.equals("all")?"Offene Aufgaben":Priority.valueOf(view).label());total.setText(""+visible.size());
        list.removeAll();
        if(view.equals("completed")){if(!visible.isEmpty())section("ABGEHAKT",visible,Priority.LOW);}else{List<Priority> priorities=new ArrayList<>(List.of(Priority.values()));if(reverse)Collections.reverse(priorities);for(Priority p:priorities){List<Todo> group=visible.stream().filter(t->t.priority()==p).sorted(Comparator.comparing(Todo::title,String.CASE_INSENSITIVE_ORDER)).toList();if(!group.isEmpty())section(p.label().toUpperCase(Locale.ROOT),group,p);}}
        if(visible.isEmpty()){JPanel empty=new JPanel();empty.setOpaque(false);empty.setLayout(new BoxLayout(empty,BoxLayout.Y_AXIS));empty.setBorder(new EmptyBorder(45,10,30,10));JLabel star=label("✳","green",30,Font.PLAIN);star.setAlignmentX(CENTER_ALIGNMENT);JLabel heading=label(query.isBlank()?"Ein freier Kopf beginnt hier.":"Nichts gefunden.","ink",14,Font.BOLD);heading.setAlignmentX(CENTER_ALIGNMENT);JLabel copy=label(query.isBlank()?"Schreib auf, was dich beschäftigt.":"Probier einen anderen Suchbegriff.","muted",10,Font.PLAIN);copy.setAlignmentX(CENTER_ALIGNMENT);empty.add(star);empty.add(Box.createVerticalStrut(10));empty.add(heading);empty.add(Box.createVerticalStrut(5));empty.add(copy);list.add(empty);}
        fileInfo.setText("Lokal gespeichert · "+service.file().getFileName());list.revalidate();list.repaint();
    }
    private void section(String name,List<Todo> todos,Priority p){JPanel h=new JPanel(new BorderLayout());h.setOpaque(false);h.setBorder(new EmptyBorder(15,2,5,2));JLabel label=label("●  "+name,"muted",9,Font.BOLD);label.setForeground(groupColor(p));h.add(label,BorderLayout.WEST);h.add(this.label(""+todos.size(),"muted",9,Font.PLAIN),BorderLayout.EAST);h.setMaximumSize(new Dimension(Integer.MAX_VALUE,32));list.add(h);for(Todo todo:todos)list.add(row(todo));}
    private JPanel row(Todo todo){JPanel p=new JPanel(new BorderLayout(9,0));p.setOpaque(false);p.setBorder(BorderFactory.createMatteBorder(0,0,1,0,color("line")));p.setMaximumSize(new Dimension(Integer.MAX_VALUE,48));
        JCheckBox check=new JCheckBox("",todo.done());check.setOpaque(false);check.setFocusPainted(false);check.addActionListener(e->mutate(()->service.setDone(todo.id(),check.isSelected())));
        JLabel name=label(todo.title(),todo.done()?"muted":"ink",11,Font.PLAIN);if(todo.done())name.setText("<html><strike>"+escape(todo.title())+"</strike></html>");
        JComboBox<Priority> group=new JComboBox<>(Priority.values());group.setSelectedItem(todo.priority());group.setFont(new Font("SansSerif",Font.PLAIN,9));group.setOpaque(false);group.setBorder(null);group.addActionListener(e->{Priority selected=(Priority)group.getSelectedItem();if(selected!=todo.priority())mutate(()->service.changePriority(todo.id(),selected));});
        JButton more=button("···","quiet");more.addActionListener(e->menu(todo));JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,2,4));actions.setOpaque(false);actions.add(group);actions.add(more);p.add(check,BorderLayout.WEST);p.add(name,BorderLayout.CENTER);p.add(actions,BorderLayout.EAST);return p;}
    private void menu(Todo todo){Object[] options={"Bearbeiten","Löschen","Abbrechen"};int n=JOptionPane.showOptionDialog(this,todo.title(),"Aufgabe",JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,options,options[0]);if(n==0)edit(todo);if(n==1&&JOptionPane.showConfirmDialog(this,"Aufgabe wirklich löschen?","Löschen",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)mutate(()->service.remove(todo.id()));}

    private void edit(Todo old){JDialog d=new JDialog(this,old==null?"Neue Aufgabe":"Aufgabe bearbeiten",true);JPanel p=new JPanel();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBorder(new EmptyBorder(24,25,20,25));p.add(label("EIN GEDANKE WENIGER","green",9,Font.BOLD));p.add(Box.createVerticalStrut(8));p.add(label(old==null?"Neue Aufgabe":"Aufgabe bearbeiten","ink",21,Font.BOLD));p.add(Box.createVerticalStrut(18));p.add(label("Was möchtest du erledigen?","muted",10,Font.BOLD));p.add(Box.createVerticalStrut(7));
        p.putClientProperty("role","surface");JTextField input=new JTextField(old==null?"":old.title());input.putClientProperty("role","field");input.setMaximumSize(new Dimension(Integer.MAX_VALUE,40));input.setFont(new Font("SansSerif",Font.PLAIN,12));input.setBorder(BorderFactory.createCompoundBorder(new LineBorder(color("line")),new EmptyBorder(8,10,8,10)));p.add(input);p.add(Box.createVerticalStrut(15));p.add(label("Wichtigkeit","muted",10,Font.BOLD));p.add(Box.createVerticalStrut(6));JComboBox<Priority> priority=new JComboBox<>(Priority.values());priority.putClientProperty("role","field");priority.setSelectedItem(old==null?defaultPriority():old.priority());priority.setMaximumSize(new Dimension(Integer.MAX_VALUE,36));p.add(priority);p.add(Box.createVerticalStrut(19));
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));buttons.setOpaque(false);JButton cancel=button("Abbrechen","quiet");cancel.addActionListener(e->d.dispose());JButton save=button("Speichern   →","accent");save.addActionListener(e->{if(input.getText().trim().isEmpty()){input.requestFocus();return;}mutate(()->{if(old==null)service.add(input.getText(),(Priority)priority.getSelectedItem());else service.update(old.id(),input.getText(),(Priority)priority.getSelectedItem());});d.dispose();});buttons.add(cancel);buttons.add(save);p.add(buttons);recolor(p);d.setContentPane(p);d.setSize(400,300);d.setResizable(false);d.setLocationRelativeTo(this);d.setVisible(true);}
    private Priority defaultPriority(){return switch(view){case "HIGH"->Priority.HIGH;case "MEDIUM"->Priority.MEDIUM;case "LOW"->Priority.LOW;default->Priority.HIGH;};}
    private String viewName(){return switch(view){case "completed"->"Erledigt";case "HIGH"->"Jetzt wichtig";case "MEDIUM"->"Als Nächstes";case "LOW"->"Irgendwann";default->"Alle Aufgaben";};}
    private String titleForView(){return switch(view){case "completed"->"Schon geschafft.";case "HIGH"->"Das zählt jetzt.";case "MEDIUM"->"Für den nächsten Schritt.";case "LOW"->"Ohne Eile.";default->"Alles im Blick.";};}
    private String subtitleForView(){return switch(view){case "completed"->"Jeder kleine Schritt ist ein Schritt nach vorn.";case "HIGH"->"Eine Sache, die deine Aufmerksamkeit verdient.";case "MEDIUM"->"Das kommt dran, wenn du so weit bist.";case "LOW"->"Gute Ideen laufen nicht weg. Sie warten hier auf dich.";default->"Sortiere deinen Kopf. Der Rest kommt Schritt für Schritt.";};}
    private void mutate(IoAction action){try{action.run();refresh();}catch(IOException ex){JOptionPane.showMessageDialog(this,"Die Änderung konnte nicht gespeichert werden.\n"+ex.getMessage(),"Dateifehler",JOptionPane.ERROR_MESSAGE);}}
    private void open(){JFileChooser c=chooser();if(c.showOpenDialog(this)==JFileChooser.APPROVE_OPTION)try{service.open(c.getSelectedFile().toPath());refresh();}catch(IOException ex){error(ex);}}
    private void saveAs(){JFileChooser c=chooser();c.setSelectedFile(service.file().getFileName().toFile());if(c.showSaveDialog(this)==JFileChooser.APPROVE_OPTION){Path target=c.getSelectedFile().toPath();if(java.nio.file.Files.exists(target)&&JOptionPane.showConfirmDialog(this,"Die Datei ist bereits vorhanden. Überschreiben?","Speichern",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;try{service.saveAs(target);refresh();}catch(IOException ex){error(ex);}}}
    private JFileChooser chooser(){return new JFileChooser(service.file().toAbsolutePath().getParent().toFile());}
    private void error(IOException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Dateifehler",JOptionPane.ERROR_MESSAGE);}
    private void theme(){Color bg=color("background");root.setBackground(bg);sidebar.setBackground(color("sidebar"));recolor(root);sidebar.setBackground(color("sidebar"));for(JButton b:navButtons){boolean active=Objects.equals(view,b.getClientProperty("target"));b.setBackground(active?color("mint"):color("sidebar"));b.setForeground(color("muted"));}search.setBackground(color("field"));search.setForeground(color("ink"));progress.setForeground(color("green"));progress.setBackground(color("track"));repaint();}
    private void recolor(Component c){if(c instanceof JComponent jc&&jc.getClientProperty("role")!=null){String role=(String)jc.getClientProperty("role");jc.setBackground(color(role));if(c instanceof JLabel label)label.setForeground(role.equals("mint")?color("green"):color(role));else if(c instanceof AbstractButton button)button.setForeground(role.equals("accent")?(dark?Color.BLACK:Color.WHITE):color("muted"));else if(c instanceof JTextField field)field.setForeground(color("ink"));else if(c instanceof JComboBox<?> combo)combo.setForeground(color("ink"));}else if(c instanceof JPanel p)p.setBackground(color("background"));else if(c instanceof JLabel l)l.setForeground(color("ink"));else if(c instanceof AbstractButton b){b.setBackground(color("surface"));b.setForeground(color("muted"));}else if(c instanceof JTextField f){f.setBackground(color("field"));f.setForeground(color("ink"));}else if(c instanceof JComboBox<?> combo){combo.setBackground(color("field"));combo.setForeground(color("ink"));}if(c instanceof Container parent)for(Component child:parent.getComponents())recolor(child);}
    private Color color(String role){if(dark)return switch(role){case "background","sidebar","surface","mint","quote","field","track"->Color.BLACK;case "ink","green","accent","muted","focusInk","quoteText","line"->Color.WHITE;default->Color.BLACK;};return switch(role){case "background"->new Color(246,247,245);case "sidebar"->new Color(241,244,240);case "surface","field"->Color.WHITE;case "ink"->new Color(34,43,40);case "muted"->new Color(135,144,140);case "mint"->new Color(231,242,238);case "green"->GREEN;case "accent"->GREEN;case "focusInk"->new Color(48,75,62);case "quote"->new Color(40,59,51);case "quoteText"->Color.WHITE;case "line"->new Color(232,235,231);case "track"->new Color(223,233,225);default->Color.WHITE;};}
    private Color groupColor(Priority p){return dark?Color.WHITE:GROUP_COLORS[p.order()];}
    private JPanel card(){JPanel p=new JPanel();p.putClientProperty("role","surface");p.setBackground(color("surface"));p.setBorder(BorderFactory.createCompoundBorder(new LineBorder(color("line")),new EmptyBorder(12,12,12,12)));p.setAlignmentX(LEFT_ALIGNMENT);return p;}
    private JLabel label(String text,String role,int size,int style){JLabel l=new JLabel(text);l.setFont(new Font("SansSerif",style,size));l.putClientProperty("role",role);l.setForeground(color(role));return l;}
    private JButton button(String text,String role){JButton b=new JButton(text);b.putClientProperty("role",role);b.setFont(new Font("SansSerif",Font.PLAIN,10));b.setFocusPainted(false);b.setBorder(new EmptyBorder(8,9,8,9));if(role.equals("accent")){b.setBackground(color("accent"));b.setForeground(dark?Color.BLACK:Color.WHITE);}else if(role.equals("nav")){b.setBackground(color("sidebar"));b.setForeground(color("muted"));b.setBorder(new EmptyBorder(8,8,8,4));}else{b.setBackground(color("surface"));b.setForeground(color("muted"));}return b;}
    private String escape(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");}
    @FunctionalInterface private interface IoAction{void run()throws IOException;}
    public static void main(String[] args){SwingUtilities.invokeLater(()->{try{Path file=Paths.get(System.getProperty("user.home"),".todoapp","todos.properties");new TodoApp(new TodoService(file)).setVisible(true);}catch(IOException ex){JOptionPane.showMessageDialog(null,"Die ToDo-Datei konnte nicht geöffnet werden.\n"+ex.getMessage(),"Startfehler",JOptionPane.ERROR_MESSAGE);}});}
}
