package dev.freddy.trazo;

import java.awt.*;
import java.awt.event.*;
import java.nio.file.Path;
import java.util.ArrayList;
import javax.swing.*;

public class Trazo {
    private final Path storage = Path.of("data","ejemplos.txt");
    private final ArrayList<GestureModel.Point> path = new ArrayList<>();
    private final JLabel verdict = new JLabel("Dibuja una flecha sin punta hacia la derecha");
    private final JLabel count = new JLabel();
    private GestureModel model;

    private final JPanel pad = new JPanel() {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D pen = (Graphics2D)g.create();
            pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            pen.setColor(new Color(60,78,93));
            for (int y=20;y<getHeight();y+=24)
                for (int x=20;x<getWidth();x+=24) pen.fillOval(x,y,2,2);
            pen.setColor(new Color(91,229,194));
            pen.setStroke(new BasicStroke(6,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            for (int i=1;i<path.size();i++) {
                var a=path.get(i-1);
                var b=path.get(i);
                pen.drawLine((int)a.x(),(int)a.y(),(int)b.x(),(int)b.y());
            }
            pen.dispose();
        }
    };

    private void refresh() {
        count.setText(model.custom() + " ejemplos personales");
        if (path.isEmpty()) return;
        try { verdict.setText(model.predict(path).describe()); }
        catch (IllegalArgumentException ex) { verdict.setText(ex.getMessage()); }
    }

    private void show() {
        try { model = GestureModel.load(storage); }
        catch (Exception e) { JOptionPane.showMessageDialog(null,"No se pudo leer el modelo. " + e.getMessage()); return; }
        var frame = new JFrame("Trazo ML · Clasificador de gestos");
        var root = new JPanel(new BorderLayout(12,12));
        root.setBorder(BorderFactory.createEmptyBorder(18,18,18,18));
        var header = new JPanel(new GridLayout(3,1));
        verdict.setFont(new Font(Font.SANS_SERIF,Font.BOLD,17));
        header.add(verdict);
        header.add(new JLabel("Un trazo por gesto   /   Cuatro direcciones, marca ✓, pico ∧ y zeta Z"));
        header.add(count);
        root.add(header,BorderLayout.NORTH);
        pad.setBackground(new Color(19,38,54));
        var mouse = new MouseAdapter() {
            void point(MouseEvent e) {
                path.add(new GestureModel.Point(e.getX(),e.getY()));
                pad.repaint();
            }
            public void mousePressed(MouseEvent e) { path.clear(); point(e); }
            public void mouseDragged(MouseEvent e) { point(e); }
            public void mouseReleased(MouseEvent e) { point(e); refresh(); }
        };
        pad.addMouseListener(mouse);
        pad.addMouseMotionListener(mouse);
        root.add(pad);
        var actions = new JPanel();
        var teach = new JButton("Enseñar este gesto");
        teach.addActionListener(e -> {
            String label = JOptionPane.showInputDialog(frame,"¿Cómo se llama el gesto?");
            if (label == null) return;
            try { model.teach(storage,label,path); refresh(); }
            catch (Exception ex) { verdict.setText(ex.getMessage()); }
        });
        var undo = new JButton("Deshacer aprendizaje");
        undo.addActionListener(e -> {
            try { model.undo(storage); refresh(); }
            catch (Exception ex) { verdict.setText(ex.getMessage()); }
        });
        actions.add(teach);
        actions.add(undo);
        root.add(actions,BorderLayout.SOUTH);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(root);
        frame.setSize(785,520);
        frame.setLocationRelativeTo(null);
        refresh();
        frame.setVisible(true);
    }

    public static void main(String[] args) {
        if (args.length == 1 && args[0].equals("--demo")) {
            var model = new GestureModel();
            var query = GestureModel.line(10,5, 11,98, 105,96);
            System.out.println("Antes: " + model.predict(query).describe());
            model.add("Esquina",GestureModel.line(0,0, 0,60, 60,60));
            System.out.println("Después: " + model.predict(query).describe());
        } else SwingUtilities.invokeLater(() -> new Trazo().show());
    }
}
