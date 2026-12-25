package elrh.softman.logic.core.data;

/**
 * Immutable garment choices shared by a club's teams of one gender.
 *
 * @param capColor cap RGB colour
 * @param jerseyColor jersey base RGB colour
 * @param stripeColor jersey stripe RGB colour
 * @param pantsColor pants RGB colour
 * @param socksColor visible socks RGB colour
 * @param beltColor belt RGB colour
 * @param shoesColor shoes RGB colour
 * @param numberColor back number RGB colour
 * @param nameColor back name and front lettering RGB colour
 * @param stripeStyle jersey stripe layout
 * @param chestStyle logo or club name on the front
 * @param pantsStyle full pants, three-quarter pants or shorts
 */
public record Uniform(String capColor, String jerseyColor, String stripeColor, String pantsColor,
                      String socksColor, String beltColor, String shoesColor, String numberColor, String nameColor,
                      StripeStyle stripeStyle, ChestStyle chestStyle, PantsStyle pantsStyle) {

    public Uniform {
        for (var color : new String[] {capColor, jerseyColor, stripeColor, pantsColor, socksColor, beltColor,
                                      shoesColor, numberColor, nameColor}) {
            if (color == null || !color.matches("#[0-9a-fA-F]{6}")) {
                throw new IllegalArgumentException("Uniform colours must be six-digit RGB hex values");
            }
        }
        if (stripeStyle == null || chestStyle == null || pantsStyle == null) {
            throw new IllegalArgumentException("All uniform styles are required");
        }
    }

    /** Selectable jersey stripe layouts. */
    public enum StripeStyle {
        PLAIN("Plain"), PINSTRIPES("Pinstripes"), SIDE_PANELS("Vertical side panels"),
        OUTLINES("Outlines"), SLEEVES("Sleeves");

        private final String label;

        StripeStyle(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Selectable front chest decoration. */
    public enum ChestStyle {
        NAME("Club name"), LOGO("Logo");

        private final String label;

        ChestStyle(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Selectable pants lengths. */
    public enum PantsStyle {
        LONG("Full pants"), THREE_QUARTER("3/4 pants"), SHORT("Shorts");

        private final String label;

        PantsStyle(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
