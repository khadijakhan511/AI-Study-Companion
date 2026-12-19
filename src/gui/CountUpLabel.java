package gui;

import javax.swing.JLabel;
import javax.swing.Timer;

/** JLabel that animates numeric text changes (0 -> 12) with an ease-out count-up. */
public class CountUpLabel extends JLabel {
    private static final long serialVersionUID = 1L;
    private Timer timer;
    private int shown = 0;

    public CountUpLabel(String initial) {
        super(initial);
        try {
            shown = Integer.parseInt(initial);
        } catch (NumberFormatException ignored) {
            shown = 0;
        }
    }

    @Override
    public void setText(String text) {
        int target;
        try {
            target = Integer.parseInt(text == null ? "" : text.trim());
        } catch (NumberFormatException e) {
            super.setText(text);
            return;
        }
        if (timer != null) timer.stop();
        final int start = shown;
        if (start == target || !isShowing()) {
            shown = target;
            super.setText(String.valueOf(target));
            return;
        }
        timer = Fx.animate(700, p -> {
            shown = start + Math.round((target - start) * p);
            super.setText(String.valueOf(shown));
        }, () -> { shown = target; super.setText(String.valueOf(target)); });
    }
}
