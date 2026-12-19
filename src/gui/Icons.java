package gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Vector icons drawn with Java2D so they stay sharp at any DPI and need no image files. */
public final class Icons {
    private Icons() { }

    public static void draw(Graphics2D g0, String kind, float x, float y, float s, Color color) {
        Graphics2D g = (Graphics2D) g0.create();
        Fx.quality(g);
        g.translate(x, y);
        g.scale(s / 24f, s / 24f);
        g.setColor(color);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (kind) {
            case "Dashboard":
                g.draw(new RoundRectangle2D.Float(3, 3, 7, 9, 2, 2));
                g.draw(new RoundRectangle2D.Float(14, 3, 7, 5, 2, 2));
                g.draw(new RoundRectangle2D.Float(14, 12, 7, 9, 2, 2));
                g.draw(new RoundRectangle2D.Float(3, 16, 7, 5, 2, 2));
                break;
            case "Performance Analytics":
                g.drawLine(5, 20, 5, 13);
                g.drawLine(12, 20, 12, 5);
                g.drawLine(19, 20, 19, 10);
                g.drawLine(3, 21, 21, 21);
                break;
            case "Assessments":
                g.draw(new RoundRectangle2D.Float(5, 4, 14, 17, 3, 3));
                g.drawLine(9, 3, 9, 6);
                g.drawLine(15, 3, 15, 6);
                g.drawPolyline(new int[] {9, 11, 15}, new int[] {13, 15, 10}, 3);
                break;
            case "Study Planner":
                g.draw(new RoundRectangle2D.Float(3, 5, 18, 16, 3, 3));
                g.drawLine(3, 10, 21, 10);
                g.drawLine(8, 3, 8, 7);
                g.drawLine(16, 3, 16, 7);
                g.fill(new Ellipse2D.Float(7, 13, 2.6f, 2.6f));
                g.fill(new Ellipse2D.Float(11, 13, 2.6f, 2.6f));
                break;
            case "Recommendations":
                g.draw(new Ellipse2D.Float(6, 2.5f, 12, 12));
                g.drawLine(9, 18, 15, 18);
                g.drawLine(10, 21, 14, 21);
                g.drawLine(12, 14, 12, 10);
                break;
            case "Subjects & Topics":
                g.draw(new RoundRectangle2D.Float(4, 3, 16, 18, 2, 2));
                g.drawLine(8, 3, 8, 21);
                g.drawLine(12, 8, 16, 8);
                g.drawLine(12, 12, 16, 12);
                break;
            case "Goals & Flashcards":
                g.draw(new Ellipse2D.Float(3, 3, 18, 18));
                g.draw(new Ellipse2D.Float(7, 7, 10, 10));
                g.fill(new Ellipse2D.Float(10.5f, 10.5f, 3, 3));
                break;
            case "Documents":
                Path2D sheet = new Path2D.Float();
                sheet.moveTo(6, 3);
                sheet.lineTo(14, 3);
                sheet.lineTo(19, 8);
                sheet.lineTo(19, 21);
                sheet.lineTo(6, 21);
                sheet.closePath();
                g.draw(sheet);
                g.drawLine(14, 3, 14, 8);
                g.drawLine(14, 8, 19, 8);
                g.drawLine(9, 13, 16, 13);
                g.drawLine(9, 17, 16, 17);
                break;
            case "AI Tutor":
                g.draw(new RoundRectangle2D.Float(3, 4, 18, 13, 5, 5));
                Path2D tail = new Path2D.Float();
                tail.moveTo(8, 17);
                tail.lineTo(7, 21);
                tail.lineTo(12, 17);
                g.draw(tail);
                g.fill(new Ellipse2D.Float(8, 9.5f, 2.2f, 2.2f));
                g.fill(new Ellipse2D.Float(13.8f, 9.5f, 2.2f, 2.2f));
                break;
            case "Focus Timer":
                g.draw(new Ellipse2D.Float(4, 5, 16, 16));
                g.drawLine(12, 9, 12, 13);
                g.drawLine(12, 13, 15, 15);
                g.drawLine(9, 2, 15, 2);
                break;
            case "Student Profile":
                g.draw(new Ellipse2D.Float(8, 3, 8, 8));
                g.draw(new Arc2D.Float(4, 13, 16, 14, 0, 180, Arc2D.OPEN));
                break;
            case "Settings":
                g.drawLine(4, 7, 20, 7);
                g.drawLine(4, 17, 20, 17);
                g.fill(new Ellipse2D.Float(14, 4, 6, 6));
                g.fill(new Ellipse2D.Float(4, 14, 6, 6));
                break;
            case "Deadlines":
                g.draw(new Ellipse2D.Float(3.5f, 3.5f, 17, 17));
                g.drawLine(12, 7, 12, 12);
                g.drawLine(12, 12, 16, 14);
                g.fill(new Ellipse2D.Float(11, 11, 2, 2));
                break;
            case "Self Quiz":
                g.draw(new RoundRectangle2D.Float(3.5f, 4, 17, 16, 4, 4));
                Path2D qm = new Path2D.Float();
                qm.moveTo(9.5f, 9.5f);
                qm.curveTo(9.5f, 6.5f, 14.5f, 6.5f, 14.5f, 9.5f);
                qm.curveTo(14.5f, 11.5f, 12, 11.5f, 12, 13.5f);
                g.draw(qm);
                g.fill(new Ellipse2D.Float(11, 15.5f, 2, 2));
                break;
            case "sound":
                Path2D spk = new Path2D.Float();
                spk.moveTo(4, 9.5f);
                spk.lineTo(8, 9.5f);
                spk.lineTo(13, 5);
                spk.lineTo(13, 19);
                spk.lineTo(8, 14.5f);
                spk.lineTo(4, 14.5f);
                spk.closePath();
                g.draw(spk);
                g.draw(new Arc2D.Float(10, 8, 8, 8, -50, 100, Arc2D.OPEN));
                g.draw(new Arc2D.Float(8, 5, 14, 14, -50, 100, Arc2D.OPEN));
                break;
            case "bell":
                Path2D bell = new Path2D.Float();
                bell.moveTo(6, 17);
                bell.curveTo(7, 15, 7, 13, 7, 10);
                bell.curveTo(7, 6, 9.5f, 4, 12, 4);
                bell.curveTo(14.5f, 4, 17, 6, 17, 10);
                bell.curveTo(17, 13, 17, 15, 18, 17);
                bell.closePath();
                g.draw(bell);
                g.drawLine(10, 20, 14, 20);
                break;
            case "logout":
                g.draw(new RoundRectangle2D.Float(4, 4, 9, 16, 2, 2));
                g.drawLine(11, 12, 21, 12);
                g.drawPolyline(new int[] {17, 21, 17}, new int[] {8, 12, 16}, 3);
                break;
            case "play":
                Path2D p = new Path2D.Float();
                p.moveTo(7, 4);
                p.lineTo(20, 12);
                p.lineTo(7, 20);
                p.closePath();
                g.fill(p);
                break;
            case "pause":
                g.fill(new RoundRectangle2D.Float(6, 4, 4.5f, 16, 2, 2));
                g.fill(new RoundRectangle2D.Float(13.5f, 4, 4.5f, 16, 2, 2));
                break;
            case "send":
                Path2D send = new Path2D.Float();
                send.moveTo(3, 11);
                send.lineTo(21, 3);
                send.lineTo(14, 21);
                send.lineTo(11, 14);
                send.closePath();
                g.draw(send);
                break;
            default:
                g.draw(new Ellipse2D.Float(4, 4, 16, 16));
        }
        g.dispose();
    }
}
