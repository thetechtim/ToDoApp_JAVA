package de.todoapp;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.AbstractBorder;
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
    private static final String BODY_FONT = preferredFont("DM Sans", "Segoe UI");
    private static final String DISPLAY_FONT = preferredFont("Manrope", "Segoe UI");
    private static final Preferences PREFS = Preferences.userNodeForPackage(TodoApp.class);
    private final TodoService service;
    private final JPanel root = new JPanel(new BorderLayout()), sidebar = new JPanel();
    private final JPanel list = new JPanel(), insights = new JPanel();
    private JPanel brandPanel, topbarPanel, topActions, outerWorkspace, taskColumn, headerLeft;
    private JLabel brandName, overviewHeading, groupsHeading;
    private JButton sidebarAdd, menuButton, fileButton, themeButton;
    private final Map<JButton,String> navText = new HashMap<>();
    private final Map<JButton,IconKind> navIcons = new HashMap<>();
    private final Map<JButton,JPanel> navRows = new HashMap<>();
    private final JLabel crumb = label("Alle Aufgaben","ink",12,Font.BOLD), title = label("Alle Aufgaben.","ink",34,Font.BOLD);
    private final JLabel subtitle = label("Offene Aufgaben, sortiert nach Wichtigkeit.","muted",12,Font.PLAIN);
    private final JLabel listTitle = label("Offene Aufgaben","ink",15,Font.BOLD), total = label("0","muted",10,Font.PLAIN);
    private final JLabel progressText = label("0 von 0","green",10,Font.BOLD), foot = label("0 offen","muted",9,Font.PLAIN);
    private final JLabel fileInfo = label("","muted",9,Font.PLAIN);
    private final JProgressBar progress = new JProgressBar(0,100);
    private final List<JButton> navButtons = new ArrayList<>();
    private final List<JLabel> navCounts = new ArrayList<>();
    private final Map<Priority,JLabel> groupCounts = new EnumMap<>(Priority.class);
    private String view="all"; private boolean reverse, dark, menuOpen=true;

    private TodoApp(TodoService service) {
        super("Klar — Aufgaben, auf einen Blick"); this.service=service;
        dark=PREFS.getBoolean("darkMode",false); setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(560,500)); setSize(1220,800); setLocationRelativeTo(null);
        setContentPane(root); build(); theme(); refresh(); adaptLayout();
        addComponentListener(new java.awt.event.ComponentAdapter(){@Override public void componentResized(java.awt.event.ComponentEvent e){adaptLayout();}});
    }

    private void build() {
        sidebar.setLayout(new BoxLayout(sidebar,BoxLayout.Y_AXIS)); sidebar.setBorder(new EmptyBorder(31,22,18,19)); sidebar.setPreferredSize(new Dimension(254,0));
        brandPanel=new JPanel(new FlowLayout(FlowLayout.LEFT,9,0)); brandPanel.setOpaque(false);
        JComponent mark=new BrandMark();mark.setPreferredSize(new Dimension(33,33));
        brandName=label("klar","ink",23,Font.BOLD);brandPanel.add(mark);brandPanel.add(brandName);sidebar.add(brandPanel);sidebar.add(Box.createVerticalStrut(25));
        sidebarAdd=button("Aufgabe hinzufügen","sidebarAdd");sidebarAdd.setFont(new Font(BODY_FONT,Font.BOLD,12));sidebarAdd.setIcon(new AppIcon(IconKind.PLUS,16));sidebarAdd.setIconTextGap(10);sidebarAdd.setHorizontalAlignment(SwingConstants.LEFT);sidebarAdd.setAlignmentX(Component.LEFT_ALIGNMENT);sidebarAdd.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder("line",9),new EmptyBorder(9,12,9,12)));sidebarAdd.setMaximumSize(new Dimension(400,43)); sidebarAdd.setToolTipText("Aufgabe hinzufügen");sidebarAdd.addActionListener(e->edit(null)); sidebar.add(sidebarAdd);
        sidebar.add(Box.createVerticalStrut(25)); overviewHeading=label("ÜBERSICHT","muted",9,Font.BOLD);sidebar.add(overviewHeading);sidebar.add(Box.createVerticalStrut(8));
        nav("Alle Aufgaben","all"); nav("Erledigt","completed");
        sidebar.add(Box.createVerticalStrut(23)); groupsHeading=label("DEINE GRUPPEN","muted",9,Font.BOLD);sidebar.add(groupsHeading);sidebar.add(Box.createVerticalStrut(8));
        nav("Jetzt wichtig","HIGH"); nav("Als Nächstes","MEDIUM"); nav("Irgendwann","LOW");
        sidebar.add(Box.createVerticalGlue());
        root.add(sidebar,BorderLayout.WEST);
        JPanel main=new JPanel(new BorderLayout()); main.add(topbar(),BorderLayout.NORTH); main.add(workspace(),BorderLayout.CENTER); root.add(main,BorderLayout.CENTER);
    }

    private void nav(String name,String target) {
        JPanel row=new JPanel(new BorderLayout(7,0)); row.setOpaque(false); row.setMaximumSize(new Dimension(400,39));
        JButton b=button(name,"nav");b.setIcon(new AppIcon(iconForView(target),15));b.setIconTextGap(10); b.setHorizontalAlignment(SwingConstants.LEFT); b.putClientProperty("target",target);b.setToolTipText(name); b.addActionListener(e->{view=target;refresh();});
        JLabel count=label("0","muted",9,Font.PLAIN); count.setHorizontalAlignment(SwingConstants.RIGHT); row.add(b,BorderLayout.CENTER); row.add(count,BorderLayout.EAST); sidebar.add(row); navButtons.add(b); navCounts.add(count);navText.put(b,name);navIcons.put(b,iconForView(target));navRows.put(b,row);
    }

    private JPanel topbar() {
        topbarPanel=new JPanel(new BorderLayout(14,0)); topbarPanel.putClientProperty("role","topbar"); topbarPanel.setPreferredSize(new Dimension(100,68));topbarPanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,color("line")),new EmptyBorder(17,50,17,50)));
        headerLeft=new JPanel(new FlowLayout(FlowLayout.LEFT,9,0));headerLeft.setOpaque(false);
        menuButton=button("","quiet");menuButton.setIcon(new AppIcon(IconKind.MENU,17));menuButton.setToolTipText("Navigation ein- oder ausblenden");menuButton.addActionListener(e->{menuOpen=!menuOpen;adaptLayout();});
        headerLeft.add(menuButton);headerLeft.add(crumb);topbarPanel.add(headerLeft,BorderLayout.WEST); topActions=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0)); topActions.setOpaque(false);
        fileButton=button("Datei","quiet");fileButton.setIcon(new AppIcon(IconKind.FILE,15));fileButton.setIconTextGap(7);fileButton.setToolTipText("Datei öffnen oder speichern");
        JPopupMenu fileMenu=new JPopupMenu();JMenuItem openItem=new JMenuItem("Öffnen…");openItem.addActionListener(e->open());JMenuItem saveItem=new JMenuItem("Speichern unter…");saveItem.addActionListener(e->saveAs());fileMenu.add(openItem);fileMenu.add(saveItem);fileButton.addActionListener(e->fileMenu.show(fileButton,0,fileButton.getHeight()));
        themeButton=button("","quiet");themeButton.setIcon(new AppIcon(IconKind.THEME,16)); themeButton.setToolTipText("Darstellung wechseln"); themeButton.addActionListener(e->toggleTheme());
        topActions.add(fileButton);topActions.add(themeButton);topbarPanel.add(topActions,BorderLayout.EAST);return topbarPanel;
    }

    private JPanel workspace() {
        outerWorkspace=new JPanel(new GridBagLayout()); outerWorkspace.setBorder(new EmptyBorder(49,50,55,50));
        taskColumn=new JPanel(new BorderLayout(0,16));taskColumn.setOpaque(false);
        JPanel intro=new JPanel();intro.setLayout(new BoxLayout(intro,BoxLayout.Y_AXIS));intro.setOpaque(false);
        JLabel eyebrow=label("DEIN PERSÖNLICHER ÜBERBLICK","muted",9,Font.BOLD);eyebrow.setIcon(new AppIcon(IconKind.LIVE,6));eyebrow.setIconTextGap(7);intro.add(eyebrow);intro.add(Box.createVerticalStrut(12));intro.add(title);intro.add(Box.createVerticalStrut(5));intro.add(subtitle);
        JPanel toolbar=new JPanel(new BorderLayout());toolbar.setOpaque(false);toolbar.setBorder(BorderFactory.createMatteBorder(0,0,1,0,color("line")));
        JPanel heading=new JPanel(new FlowLayout(FlowLayout.LEFT,9,8));heading.setOpaque(false);heading.add(listTitle);heading.add(total);toolbar.add(heading,BorderLayout.WEST);
        JButton sort=button("Wichtigkeit","quiet");sort.setIcon(new AppIcon(IconKind.SORT,14));sort.setIconTextGap(7);sort.addActionListener(e->{reverse=!reverse;refresh();});toolbar.add(sort,BorderLayout.EAST);
        list.setLayout(new BoxLayout(list,BoxLayout.Y_AXIS));list.setOpaque(false);JScrollPane scroll=new JScrollPane(list);scroll.setBorder(null);scroll.setOpaque(false);scroll.getViewport().setOpaque(false);scroll.getVerticalScrollBar().setUnitIncrement(16);
        JButton quick=button("Aufgabe hinzufügen","quick");quick.setIcon(new AppIcon(IconKind.PLUS,15));quick.setIconTextGap(9);quick.setHorizontalAlignment(SwingConstants.LEFT);quick.addActionListener(e->edit(null));
        JPanel tasks=new JPanel(new BorderLayout());tasks.setOpaque(false);tasks.add(scroll,BorderLayout.CENTER);tasks.add(quick,BorderLayout.SOUTH);
        JPanel mid=new JPanel(new BorderLayout(0,7));mid.setOpaque(false);mid.add(toolbar,BorderLayout.NORTH);mid.add(tasks,BorderLayout.CENTER);taskColumn.add(intro,BorderLayout.NORTH);taskColumn.add(mid,BorderLayout.CENTER);
        insights.setLayout(new BoxLayout(insights,BoxLayout.Y_AXIS));insights.setOpaque(false);insights.setBorder(new EmptyBorder(12,0,0,0));insights.add(focusCard());insights.add(Box.createVerticalStrut(12));insights.add(groupCard());fileInfo.setBorder(new EmptyBorder(11,2,0,0));insights.add(fileInfo);
        insights.setPreferredSize(new Dimension(263,300));
        GridBagConstraints c=new GridBagConstraints();c.gridx=0;c.gridy=0;c.weightx=1;c.weighty=1;c.fill=GridBagConstraints.BOTH;c.insets=new Insets(0,0,0,58);outerWorkspace.add(taskColumn,c);
        c.gridx=1;c.weightx=0;c.insets=new Insets(0,0,0,0);outerWorkspace.add(insights,c);return outerWorkspace;
    }

    /** Switches between full dashboard, single-column, and compact-rail layouts. */
    private void adaptLayout(){
        int width=getWidth();boolean compact=width<760,compactActions=width<980,showInsights=width>=1120;
        boolean rail=!menuOpen&&!compact;int sidebarWidth=menuOpen?254:compact?0:70;
        sidebar.setVisible(sidebarWidth>0);sidebar.setPreferredSize(new Dimension(sidebarWidth,0));
        sidebar.setBorder(sidebarWidth==0?new EmptyBorder(0,0,0,0):new EmptyBorder(rail?18:31,rail?9:22,rail?12:18,rail?9:19));
        brandName.setVisible(!rail);brandPanel.setLayout(new FlowLayout(rail?FlowLayout.CENTER:FlowLayout.LEFT,9,0));
        sidebarAdd.setText(rail?"":"Aufgabe hinzufügen");sidebarAdd.setIcon(new AppIcon(IconKind.PLUS,rail?18:16));sidebarAdd.setIconTextGap(rail?0:10);sidebarAdd.setHorizontalAlignment(rail?SwingConstants.CENTER:SwingConstants.LEFT);
        sidebarAdd.setFont(new Font(BODY_FONT,Font.BOLD,rail?12:12));sidebarAdd.setBorder(rail?new RoundedBorder("line",9):BorderFactory.createCompoundBorder(new RoundedBorder("line",9),new EmptyBorder(9,12,9,12)));
        sidebarAdd.setMaximumSize(rail?new Dimension(42,40):new Dimension(400,43));sidebarAdd.setToolTipText("Aufgabe hinzufügen");
        overviewHeading.setVisible(!rail);groupsHeading.setVisible(!rail);
        for(JButton b:navButtons){b.setText(rail?"":navText.get(b));b.setIcon(new AppIcon(navIcons.get(b),rail?18:15));b.setIconTextGap(10);b.setHorizontalAlignment(rail?SwingConstants.CENTER:SwingConstants.LEFT);b.setPreferredSize(rail?new Dimension(42,39):new Dimension(190,39));navCounts.get(navButtons.indexOf(b)).setVisible(!rail);navRows.get(b).setMaximumSize(new Dimension(rail?52:400,39));}
        crumb.setVisible(!compact);
        fileButton.setText(compactActions?"":"Datei");
        fileButton.setIcon(new AppIcon(IconKind.FILE,compactActions?16:15));fileButton.setPreferredSize(compactActions?new Dimension(38,34):null);
        topbarPanel.setPreferredSize(new Dimension(100,compact?56:compactActions?60:68));
        topbarPanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,color("line")),new EmptyBorder(compact?11:compactActions?13:17,compact?12:compactActions?24:50,compact?11:compactActions?13:17,compact?12:compactActions?24:50)));
        outerWorkspace.setBorder(new EmptyBorder(compact?24:showInsights?49:38,compact?16:showInsights?50:34,compact?24:showInsights?55:38,compact?16:showInsights?50:34));
        GridBagLayout layout=(GridBagLayout)outerWorkspace.getLayout();GridBagConstraints leftConstraints=layout.getConstraints(taskColumn);leftConstraints.weightx=1;leftConstraints.insets=new Insets(0,0,0,showInsights?58:0);layout.setConstraints(taskColumn,leftConstraints);
        boolean attached=insights.getParent()==outerWorkspace;
        if(showInsights&&!attached){GridBagConstraints right=new GridBagConstraints();right.gridx=1;right.gridy=0;right.weightx=0;right.weighty=1;right.fill=GridBagConstraints.BOTH;outerWorkspace.add(insights,right);}
        else if(!showInsights&&attached)outerWorkspace.remove(insights);
        root.revalidate();root.repaint();
    }

    private JPanel focusCard() {
        JPanel p=card();p.putClientProperty("role","focusSurface");p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder("line",10),new EmptyBorder(17,17,15,17)));
        p.add(label("AUFGABENÜBERSICHT","green",9,Font.BOLD));p.add(Box.createVerticalStrut(16));
        JPanel meta=new JPanel(new BorderLayout());meta.setOpaque(false);meta.add(label("Erledigt","muted",9,Font.PLAIN),BorderLayout.WEST);meta.add(progressText,BorderLayout.EAST);p.add(meta);
        progress.setPreferredSize(new Dimension(200,9));progress.setMinimumSize(new Dimension(80,9));progress.setBorderPainted(false);progress.setOpaque(true);progress.setForeground(GREEN);progress.setBackground(new Color(223,233,225));progress.setAlignmentX(LEFT_ALIGNMENT);p.add(Box.createVerticalStrut(6));p.add(progress);p.setMaximumSize(new Dimension(300,190));return p;
    }
    private JPanel groupCard() {
        JPanel p=card();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder("line",10),new EmptyBorder(14,14,10,14)));
        p.add(label("GUT SORTIERT","muted",8,Font.BOLD));p.add(Box.createVerticalStrut(5));p.add(label("Deine Prioritäten","ink",13,Font.BOLD));p.add(Box.createVerticalStrut(9));
        for(Priority priority:Priority.values()){JPanel row=new JPanel(new BorderLayout());row.setOpaque(false);JButton b=button(priority.label(),"priority");b.setIcon(new AppIcon(iconForPriority(priority),8));b.setIconTextGap(8);b.setHorizontalAlignment(SwingConstants.LEFT);b.putClientProperty("priority",priority);b.addActionListener(e->{view=priority.name();refresh();});JLabel count=label("0","muted",9,Font.BOLD);JLabel arrow=label("","muted",12,Font.PLAIN);arrow.setIcon(new AppIcon(IconKind.CHEVRON,10));JPanel action=new JPanel(new FlowLayout(FlowLayout.RIGHT,0,3));action.setOpaque(false);action.add(count);action.add(arrow);row.add(b,BorderLayout.CENTER);row.add(action,BorderLayout.EAST);p.add(row);groupCounts.put(priority,count);}
        p.add(foot);p.setMaximumSize(new Dimension(300,190));return p;
    }

    private void refresh() {
        List<Todo> all=new ArrayList<>(service.todos());List<Todo> open=all.stream().filter(t->!t.done()).toList();List<Todo> done=all.stream().filter(Todo::done).toList();
        for(int i=0;i<navButtons.size();i++){JButton b=navButtons.get(i);String target=(String)b.getClientProperty("target");long n=target.equals("all")?open.size():target.equals("completed")?done.size():open.stream().filter(t->t.priority().name().equals(target)).count();navCounts.get(i).setText(""+n);b.setBackground(view.equals(target)?color("mint"):color("sidebar"));b.setForeground(view.equals(target)?color("green"):color("muted"));}
        for(Priority p:Priority.values())groupCounts.get(p).setText(""+open.stream().filter(t->t.priority()==p).count());
        long checked=done.size();int taskCount=all.size();progressText.setText(checked+" von "+taskCount);progress.setValue(taskCount==0?0:(int)(checked*100/taskCount));
        foot.setText(open.size()+" offen");
        List<Todo> visible=new ArrayList<>();for(Todo t:all){boolean show=view.equals("completed")?t.done():!t.done()&&(view.equals("all")||t.priority().name().equals(view));if(show)visible.add(t);}
        crumb.setText(viewName());title.setText(titleForView());subtitle.setText(subtitleForView());listTitle.setText(view.equals("completed")?"Erledigte Aufgaben":view.equals("all")?"Offene Aufgaben":Priority.valueOf(view).label());total.setText(""+visible.size());
        list.removeAll();
        if(view.equals("completed")){if(!visible.isEmpty())section("ABGEHAKT",visible,Priority.LOW);}else{List<Priority> priorities=new ArrayList<>(List.of(Priority.values()));if(reverse)Collections.reverse(priorities);for(Priority p:priorities){List<Todo> group=visible.stream().filter(t->t.priority()==p).sorted(Comparator.comparing(Todo::title,String.CASE_INSENSITIVE_ORDER)).toList();if(!group.isEmpty())section(p.label().toUpperCase(Locale.ROOT),group,p);}}
        if(visible.isEmpty()){String headingText=all.isEmpty()?"Keine Aufgaben vorhanden.":view.equals("completed")?"Keine erledigten Aufgaben.":view.equals("all")?"Keine offenen Aufgaben.":"Keine Aufgaben in dieser Gruppe.";String copyText=all.isEmpty()?"Lege eine Aufgabe an, um sie hier anzuzeigen.":view.equals("completed")?"Abgehakte Aufgaben werden hier angezeigt.":view.equals("all")?"Alle vorhandenen Aufgaben sind erledigt.":"Wähle eine andere Wichtigkeitsgruppe.";JPanel empty=new JPanel();empty.setOpaque(false);empty.setLayout(new BoxLayout(empty,BoxLayout.Y_AXIS));empty.setBorder(new EmptyBorder(45,10,30,10));JLabel art=label("","green",12,Font.PLAIN);art.setIcon(new AppIcon(IconKind.EMPTY,34));art.setPreferredSize(new Dimension(48,48));art.setAlignmentX(CENTER_ALIGNMENT);JLabel heading=label(headingText,"ink",14,Font.BOLD);heading.setAlignmentX(CENTER_ALIGNMENT);JLabel copy=label(copyText,"muted",10,Font.PLAIN);copy.setAlignmentX(CENTER_ALIGNMENT);empty.add(art);empty.add(Box.createVerticalStrut(10));empty.add(heading);empty.add(Box.createVerticalStrut(5));empty.add(copy);list.add(empty);}
        fileInfo.setText("Lokal gespeichert · "+service.file().getFileName());list.revalidate();list.repaint();
    }
    private void section(String name,List<Todo> todos,Priority p){JPanel h=new JPanel(new BorderLayout());h.setOpaque(false);h.setBorder(new EmptyBorder(17,2,5,2));JLabel label=label(name,"muted",9,Font.BOLD);label.setIcon(new AppIcon(iconForPriority(p),6));label.setIconTextGap(7);label.setForeground(groupColor(p));h.add(label,BorderLayout.WEST);h.add(this.label(""+todos.size(),"muted",9,Font.PLAIN),BorderLayout.EAST);h.setMaximumSize(new Dimension(Integer.MAX_VALUE,34));list.add(h);for(Todo todo:todos)list.add(row(todo));}
    private JPanel row(Todo todo){JPanel p=new JPanel(new BorderLayout(11,0));p.setOpaque(false);p.setBorder(BorderFactory.createMatteBorder(0,0,1,0,color("line")));p.setMaximumSize(new Dimension(Integer.MAX_VALUE,50));
        JCheckBox check=new JCheckBox("",todo.done());check.setOpaque(false);check.setFocusPainted(false);check.addActionListener(e->mutate(()->service.setDone(todo.id(),check.isSelected())));
        JLabel name=label(todo.title(),todo.done()?"muted":"ink",11,Font.PLAIN);if(todo.done())name.setText("<html><strike>"+escape(todo.title())+"</strike></html>");
        JComboBox<Priority> group=new JComboBox<>(Priority.values());group.setSelectedItem(todo.priority());group.setFont(new Font(BODY_FONT,Font.PLAIN,9));group.setOpaque(false);group.setBorder(null);group.addActionListener(e->{Priority selected=(Priority)group.getSelectedItem();if(selected!=todo.priority())mutate(()->service.changePriority(todo.id(),selected));});
        JButton more=button("","quiet");more.setIcon(new AppIcon(IconKind.MORE,15));more.setToolTipText("Weitere Aktionen");more.addActionListener(e->menu(todo));JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,2,4));actions.setOpaque(false);actions.add(group);actions.add(more);p.add(check,BorderLayout.WEST);p.add(name,BorderLayout.CENTER);p.add(actions,BorderLayout.EAST);return p;}
    private void menu(Todo todo){Object[] options={"Bearbeiten","Löschen","Abbrechen"};int n=JOptionPane.showOptionDialog(this,todo.title(),"Aufgabe",JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,options,options[0]);if(n==0)edit(todo);if(n==1&&JOptionPane.showConfirmDialog(this,"Aufgabe wirklich löschen?","Löschen",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)mutate(()->service.remove(todo.id()));}

    private void edit(Todo old){JDialog d=new JDialog(this,old==null?"Neue Aufgabe":"Aufgabe bearbeiten",true);JPanel p=new RoundedPanel(14);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder("line",14),new EmptyBorder(24,25,20,25)));p.add(label("AUFGABE","green",9,Font.BOLD));p.add(Box.createVerticalStrut(8));p.add(label(old==null?"Neue Aufgabe":"Aufgabe bearbeiten","ink",21,Font.BOLD));p.add(Box.createVerticalStrut(18));p.add(label("Was möchtest du erledigen?","muted",10,Font.BOLD));p.add(Box.createVerticalStrut(7));
        p.putClientProperty("role","surface");JTextField input=new RoundedTextField(8);input.setText(old==null?"":old.title());input.putClientProperty("role","field");input.setMaximumSize(new Dimension(Integer.MAX_VALUE,40));input.setFont(new Font(BODY_FONT,Font.PLAIN,12));input.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder("line",8),new EmptyBorder(8,10,8,10)));p.add(input);p.add(Box.createVerticalStrut(15));p.add(label("Wichtigkeit","muted",10,Font.BOLD));p.add(Box.createVerticalStrut(6));JComboBox<Priority> priority=new JComboBox<>(Priority.values());priority.putClientProperty("role","field");priority.setSelectedItem(old==null?defaultPriority():old.priority());priority.setMaximumSize(new Dimension(Integer.MAX_VALUE,36));p.add(priority);p.add(Box.createVerticalStrut(19));
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));buttons.setOpaque(false);JButton cancel=button("Abbrechen","quiet");cancel.addActionListener(e->d.dispose());JButton save=button("Speichern","accent");save.addActionListener(e->{if(input.getText().trim().isEmpty()){input.requestFocus();return;}mutate(()->{if(old==null)service.add(input.getText(),(Priority)priority.getSelectedItem());else service.update(old.id(),input.getText(),(Priority)priority.getSelectedItem());});d.dispose();});buttons.add(cancel);buttons.add(save);p.add(buttons);recolor(p);d.setContentPane(p);d.setSize(400,300);d.setResizable(false);d.setLocationRelativeTo(this);d.setVisible(true);}
    private Priority defaultPriority(){return switch(view){case "HIGH"->Priority.HIGH;case "MEDIUM"->Priority.MEDIUM;case "LOW"->Priority.LOW;default->Priority.HIGH;};}
    private String viewName(){return switch(view){case "completed"->"Erledigt";case "HIGH"->"Jetzt wichtig";case "MEDIUM"->"Als Nächstes";case "LOW"->"Irgendwann";default->"Alle Aufgaben";};}
    private String titleForView(){return switch(view){case "completed"->"Erledigte Aufgaben.";case "HIGH"->"Jetzt wichtig.";case "MEDIUM"->"Als Nächstes.";case "LOW"->"Irgendwann.";default->"Alle Aufgaben.";};}
    private String subtitleForView(){return switch(view){case "completed"->"Alle als erledigt markierten Aufgaben.";case "HIGH"->"Offene Aufgaben dieser Gruppe.";case "MEDIUM"->"Offene Aufgaben dieser Gruppe.";case "LOW"->"Offene Aufgaben dieser Gruppe.";default->"Offene Aufgaben, sortiert nach Wichtigkeit.";};}
    private void mutate(IoAction action){try{action.run();refresh();}catch(IOException ex){JOptionPane.showMessageDialog(this,"Die Änderung konnte nicht gespeichert werden.\n"+ex.getMessage(),"Dateifehler",JOptionPane.ERROR_MESSAGE);}}
    private void toggleTheme(){dark=!dark;PREFS.putBoolean("darkMode",dark);theme();adaptLayout();}
    private void open(){JFileChooser c=chooser();if(c.showOpenDialog(this)==JFileChooser.APPROVE_OPTION)try{service.open(c.getSelectedFile().toPath());refresh();}catch(IOException ex){error(ex);}}
    private void saveAs(){JFileChooser c=chooser();c.setSelectedFile(service.file().getFileName().toFile());if(c.showSaveDialog(this)==JFileChooser.APPROVE_OPTION){Path target=c.getSelectedFile().toPath();if(java.nio.file.Files.exists(target)&&JOptionPane.showConfirmDialog(this,"Die Datei ist bereits vorhanden. Überschreiben?","Speichern",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;try{service.saveAs(target);refresh();}catch(IOException ex){error(ex);}}}
    private JFileChooser chooser(){return new JFileChooser(service.file().toAbsolutePath().getParent().toFile());}
    private void error(IOException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Dateifehler",JOptionPane.ERROR_MESSAGE);}
    private void theme(){Color bg=color("background");root.setBackground(bg);sidebar.setBackground(color("sidebar"));recolor(root);sidebar.setBackground(color("sidebar"));for(JButton b:navButtons){boolean active=Objects.equals(view,b.getClientProperty("target"));b.setBackground(active?color("mint"):color("sidebar"));b.setForeground(color("muted"));}progress.setForeground(color("green"));progress.setBackground(color("track"));repaint();}
    private void recolor(Component c){if(c instanceof JComponent jc&&jc.getClientProperty("role")!=null){String role=(String)jc.getClientProperty("role");jc.setBackground(color(role));if(c instanceof JLabel label)label.setForeground(role.equals("mint")?color("green"):role.equals("accent")?(dark?new Color(20,30,25):Color.WHITE):color(role));else if(c instanceof AbstractButton button)button.setForeground(role.equals("accent")?(dark?new Color(20,30,25):Color.WHITE):role.equals("sidebarAdd")?color("ink"):color("muted"));else if(c instanceof JTextField field)field.setForeground(color("ink"));else if(c instanceof JComboBox<?> combo)combo.setForeground(color("ink"));}else if(c instanceof JPanel p)p.setBackground(color("background"));else if(c instanceof JLabel l)l.setForeground(color("ink"));else if(c instanceof AbstractButton b){b.setBackground(color("surface"));b.setForeground(color("muted"));}else if(c instanceof JTextField f){f.setBackground(color("field"));f.setForeground(color("ink"));}else if(c instanceof JComboBox<?> combo){combo.setBackground(color("field"));combo.setForeground(color("ink"));}if(c instanceof Container parent)for(Component child:parent.getComponents())recolor(child);}
    private Color color(String role){if(dark)return switch(role){case "background"->new Color(31,37,34);case "sidebar"->new Color(24,30,27);case "surface","field","sidebarAdd"->new Color(37,45,41);case "topbar"->new Color(28,34,31);case "focusSurface"->new Color(37,55,45);case "mint"->new Color(42,61,51);case "track"->new Color(52,66,58);case "line"->new Color(62,75,67);case "quote"->new Color(23,32,28);case "ink","focusInk","quoteText"->new Color(244,247,245);case "muted"->new Color(199,210,203);case "green","accent"->new Color(103,196,164);default->new Color(31,37,34);};return switch(role){case "background"->new Color(246,247,245);case "sidebar"->new Color(251,252,250);case "surface","field","sidebarAdd"->Color.WHITE;case "topbar"->new Color(249,250,248);case "focusSurface"->new Color(237,245,239);case "ink"->new Color(34,43,40);case "muted"->new Color(135,144,140);case "mint"->new Color(231,242,238);case "green"->GREEN;case "accent"->GREEN;case "focusInk"->new Color(48,75,62);case "quote"->new Color(40,59,51);case "quoteText"->Color.WHITE;case "line"->new Color(232,235,231);case "track"->new Color(223,233,225);default->Color.WHITE;};}
    private Color groupColor(Priority p){if(!dark)return GROUP_COLORS[p.order()];return switch(p){case HIGH->new Color(244,151,123);case MEDIUM->new Color(233,194,105);case LOW->new Color(159,201,185);};}
    private IconKind iconForView(String target){return switch(target){case "all"->IconKind.GRID;case "completed"->IconKind.CHECK;case "HIGH"->IconKind.DOT_HIGH;case "MEDIUM"->IconKind.DOT_MEDIUM;default->IconKind.DOT_LOW;};}
    private IconKind iconForPriority(Priority priority){return switch(priority){case HIGH->IconKind.DOT_HIGH;case MEDIUM->IconKind.DOT_MEDIUM;case LOW->IconKind.DOT_LOW;};}

    private enum IconKind { GRID,CHECK,DOT_HIGH,DOT_MEDIUM,DOT_LOW,PLUS,THEME,MORE,SORT,EMPTY,CHEVRON,LIVE,MENU,FILE }
    /** Small vector icons drawn by Swing, independent of installed symbol fonts. */
    private final class RoundedPanel extends JPanel {
        private final int radius;
        private RoundedPanel(int radius){this.radius=radius;setOpaque(false);}
        @Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();try{g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(getBackground());g.fillRoundRect(0,0,getWidth()-1,getHeight()-1,radius*2,radius*2);}finally{g.dispose();}super.paintComponent(graphics);}
    }

    private final class BrandMark extends JComponent {
        private BrandMark(){setOpaque(false);}
        @Override protected void paintComponent(Graphics graphics){
            Graphics2D g=(Graphics2D)graphics.create();
            try{
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                float scale=Math.min(getWidth(),getHeight())/64f;
                int size=Math.min(getWidth(),getHeight()),left=(getWidth()-size)/2,top=(getHeight()-size)/2;
                g.setColor(color("accent"));g.fillRoundRect(left,top,size,size,Math.round(38*scale),Math.round(38*scale));
                g.setColor(dark?new Color(20,30,25):Color.WHITE);g.setStroke(new BasicStroke(Math.max(1f,6*scale),BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.drawLine(left+Math.round(16*scale),top+Math.round(32*scale),left+Math.round(27*scale),top+Math.round(43*scale));
                g.drawLine(left+Math.round(27*scale),top+Math.round(43*scale),left+Math.round(49*scale),top+Math.round(19*scale));
            }finally{g.dispose();}
        }
    }

    private final class RoundedTextField extends JTextField {
        private final int radius;
        private RoundedTextField(int radius){this.radius=radius;setOpaque(false);}
        @Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();try{g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(getBackground());g.fillRoundRect(0,0,getWidth()-1,getHeight()-1,radius*2,radius*2);}finally{g.dispose();}super.paintComponent(graphics);}
    }

    private final class RoundedBorder extends AbstractBorder {
        private final String colorRole;private final int radius;
        private RoundedBorder(String colorRole,int radius){this.colorRole=colorRole;this.radius=radius;}
        @Override public Insets getBorderInsets(Component c,Insets insets){insets.set(1,1,1,1);return insets;}
        @Override public void paintBorder(Component c,Graphics graphics,int x,int y,int width,int height){Graphics2D g=(Graphics2D)graphics.create();try{g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(color(colorRole));g.drawRoundRect(x,y,width-1,height-1,radius*2,radius*2);}finally{g.dispose();}}
    }

    private final class SmoothButton extends JButton {
        private final int radius;private float hover;private float hoverTarget;private javax.swing.Timer hoverTimer;
        private SmoothButton(String text,int radius){super(text);this.radius=radius;setOpaque(false);setContentAreaFilled(false);setRolloverEnabled(true);
            addMouseListener(new java.awt.event.MouseAdapter(){@Override public void mouseEntered(java.awt.event.MouseEvent e){animateHover(1f);}@Override public void mouseExited(java.awt.event.MouseEvent e){animateHover(0f);}});
        }
        private void animateHover(float target){hoverTarget=target;if(hoverTimer!=null&&hoverTimer.isRunning())return;hoverTimer=new javax.swing.Timer(15,e->{float delta=hoverTarget-hover;hover+=Math.signum(delta)*Math.min(Math.abs(delta),.14f);repaint();if(Math.abs(hoverTarget-hover)<.01f){hover=hoverTarget;hoverTimer.stop();}});hoverTimer.start();}
        @Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();try{g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);Color base=getBackground();Color target="accent".equals(getClientProperty("role"))?(dark?new Color(137,214,184):new Color(18,106,89)):color("mint");Color fill=blend(base,target,hover*.28f);if(getModel().isPressed())fill=blend(fill,getForeground(),.12f);g.setColor(fill);g.fillRoundRect(0,0,getWidth()-1,getHeight()-1,radius*2,radius*2);}finally{g.dispose();}super.paintComponent(graphics);}
    }

    private Color blend(Color from,Color to,float amount){float a=Math.max(0,Math.min(1,amount));return new Color(Math.round(from.getRed()*(1-a)+to.getRed()*a),Math.round(from.getGreen()*(1-a)+to.getGreen()*a),Math.round(from.getBlue()*(1-a)+to.getBlue()*a));}

    private final class AppIcon implements Icon {
        private final IconKind kind; private final int size;
        private AppIcon(IconKind kind,int size){this.kind=kind;this.size=size;}
        @Override public int getIconWidth(){return size;}
        @Override public int getIconHeight(){return size;}
        @Override public void paintIcon(Component component,Graphics graphics,int x,int y){
            Graphics2D g=(Graphics2D)graphics.create();
            try{
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                Color ink=component==null?Color.BLACK:component.getForeground();
                float stroke=Math.max(1f,size/12f);g.setStroke(new BasicStroke(stroke,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                int pad=Math.max(1,size/6),inner=size-2*pad,mid=x+size/2,cy=y+size/2;
                switch(kind){
                    case GRID->{g.setColor(ink);int cell=Math.max(2,size/3),gap=Math.max(1,size/8),round=Math.max(1,size/8);for(int r=0;r<2;r++)for(int col=0;col<2;col++)g.drawRoundRect(x+pad+col*(cell+gap),y+pad+r*(cell+gap),cell,cell,round,round);}
                    case CHECK->{g.setColor(ink);int left=x+size/5,top=y+size/5,d=size*3/5;g.drawArc(left,top,d,d,48,282);g.drawLine(x+size*3/10,y+size/2,x+size*9/20,y+size*13/20);g.drawLine(x+size*9/20,y+size*13/20,x+size*4/5,y+size/5);}
                    case DOT_HIGH,DOT_MEDIUM,DOT_LOW->{Priority p=kind==IconKind.DOT_HIGH?Priority.HIGH:kind==IconKind.DOT_MEDIUM?Priority.MEDIUM:Priority.LOW;g.setColor(groupColor(p));int d=Math.max(2,size*2/3);g.fillOval(x+(size-d)/2,y+(size-d)/2,d,d);}
                    case PLUS->{g.setColor(component instanceof JComponent jc&&"sidebarAdd".equals(jc.getClientProperty("role"))?color("green"):ink);g.drawLine(mid,y+pad,mid,y+size-pad);g.drawLine(x+pad,cy,x+size-pad,cy);}
                    case THEME->{g.setColor(ink);g.drawOval(x+pad,y+pad,inner,inner);g.fillArc(x+pad,y+pad,inner,inner,90,180);}
                    case MORE->{g.setColor(ink);int d=Math.max(2,size/6);for(int i=0;i<3;i++)g.fillOval(x+size/2-d/2,y+size/4+i*size/4-d/2,d,d);}
                    case SORT->{g.setColor(ink);float scale=size/24f;g.setStroke(new BasicStroke(Math.max(1f,1.8f*scale),BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.drawLine(x+Math.round(4*scale),y+Math.round(6*scale),x+Math.round(20*scale),y+Math.round(6*scale));g.drawLine(x+Math.round(7*scale),y+Math.round(12*scale),x+Math.round(20*scale),y+Math.round(12*scale));g.drawLine(x+Math.round(10*scale),y+Math.round(18*scale),x+Math.round(20*scale),y+Math.round(18*scale));g.drawLine(x+Math.round(4*scale),y+Math.round(12*scale),x+Math.round(7*scale),y+Math.round(15*scale));g.drawLine(x+Math.round(7*scale),y+Math.round(15*scale),x+Math.round(10*scale),y+Math.round(12*scale));}
                    case EMPTY->{g.setColor(ink);g.drawRoundRect(x+pad,y+pad,inner,inner,Math.max(3,size/5),Math.max(3,size/5));g.drawLine(x+size/3,y+size/2,x+size*2/3,y+size/2);g.drawLine(x+size/3,y+size*2/3,x+size*3/5,y+size*2/3);}
                    case CHEVRON->{g.setColor(ink);g.drawLine(x+size/3,y+size*2/5,mid,y+size*3/5);g.drawLine(mid,y+size*3/5,x+size*2/3,y+size*2/5);}
                    case LIVE->{g.setColor(color("green"));g.fillOval(x+pad,y+pad,inner,inner);}
                    case MENU->{g.setColor(ink);float scale=size/24f;for(int i=0;i<3;i++){int yy=y+Math.round((7+i*5)*scale);g.drawLine(x+Math.round(4*scale),yy,x+Math.round(20*scale),yy);}}
                    case FILE->{g.setColor(ink);int left=x+size/4,top=y+size/8,right=x+size*3/4,bottom=y+size*7/8;g.drawRoundRect(left,top,right-left,bottom-top,2,2);g.drawLine(x+size*2/5,y+size/2,x+size*3/5,y+size/2);g.drawLine(x+size*2/5,y+size*2/3,x+size*3/5,y+size*2/3);}
                }
            }finally{g.dispose();}
        }
    }
    private JPanel card(){JPanel p=new RoundedPanel(10);p.putClientProperty("role","surface");p.setBackground(color("surface"));p.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder("line",10),new EmptyBorder(12,12,12,12)));p.setAlignmentX(LEFT_ALIGNMENT);return p;}
    private JLabel label(String text,String role,int size,int style){JLabel l=new JLabel(text);l.setFont(new Font(size>=18?DISPLAY_FONT:BODY_FONT,style,size));l.putClientProperty("role",role);l.setForeground(color(role));return l;}
    private JButton button(String text,String role){JButton b=new SmoothButton(text,8);b.putClientProperty("role",role);b.setFont(new Font(BODY_FONT,Font.PLAIN,10));b.setFocusPainted(false);b.setBorder(new EmptyBorder(8,9,8,9));if(role.equals("accent")){b.setBackground(color("accent"));b.setForeground(dark?Color.BLACK:Color.WHITE);}else if(role.equals("sidebarAdd")){b.setBackground(color("surface"));b.setForeground(color("green"));b.setBorder(new RoundedBorder("line",8));}else if(role.equals("nav")){b.setBackground(color("sidebar"));b.setForeground(color("muted"));b.setBorder(new EmptyBorder(8,8,8,4));}else{b.setBackground(color("surface"));b.setForeground(color("muted"));}return b;}
    private static String preferredFont(String name,String fallback){for(String family:GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())if(family.equalsIgnoreCase(name))return name;return fallback;}
    private String escape(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");}
    @FunctionalInterface private interface IoAction{void run()throws IOException;}
    public static void main(String[] args){SwingUtilities.invokeLater(()->{try{Path file=Paths.get(System.getProperty("user.home"),".todoapp","todos.properties");new TodoApp(new TodoService(file)).setVisible(true);}catch(IOException ex){JOptionPane.showMessageDialog(null,"Die ToDo-Datei konnte nicht geöffnet werden.\n"+ex.getMessage(),"Startfehler",JOptionPane.ERROR_MESSAGE);}});}
}
