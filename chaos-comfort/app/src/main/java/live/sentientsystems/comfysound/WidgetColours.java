package live.sentientsystems.comfysound;

/** 🎨 Which of a look's colours go where on the widget. Plain numbers, so PaletteTest can measure them. */
final class WidgetColours {
    /** the widget itself: colour, second colour of Bold's panel, edge, words, quieter words, the big word */
    final int back, fade, line, ink, soft, state;
    /** an ordinary button, then a chosen one (also "Turn off", while it is on) */
    final int face, edge, faceInk, picked, pickedEdge, pickedInk;

    /** 🪟 see-through: the same for every state, because words on glass are always white, and the word itself says the state */
    WidgetColours(Palette dark, int step) {
        int glass = Glass.colour(dark, step);
        back = dark == Palette.BOLD_DARK || dark == Palette.BOLD_LIGHT ? dark.heroA : dark.bg;
        fade = dark.heroB; line = dark.edge;
        ink = soft = state = faceInk = 0xFFFFFFFF;
        face = glass; edge = dark == Palette.TAUPE_DARK || dark == Palette.HIGH ? dark.edge : 0xFFCDBCF0;
        picked = dark.picked; pickedEdge = dark.pickedRing; pickedInk = dark.pickedInk;
    }

    WidgetColours(Palette p, boolean bold, int state) {
        if (bold) {   // on the colourful panel: outlined buttons, and the chosen one filled
            back = p.heroA; fade = p.heroB; line = p == Palette.HIGH ? p.edge : p.heroA;
            ink = soft = this.state = p.heroInk;
            face = 0x00FFFFFF & p.heroInk; edge = faceInk = p.heroInk;
            picked = pickedEdge = p.heroButton; pickedInk = p.heroButtonInk;
        } else {
            back = fade = p.card; line = p.line; ink = p.ink; soft = p.soft;
            this.state = state == Words.WORKING ? p.good : state >= Words.STUCK ? p.warn : p.ink;
            face = p.control; edge = p.edge; faceInk = p.ink;
            picked = p.picked; pickedEdge = p.pickedRing; pickedInk = p.pickedInk;
        }
    }
}
