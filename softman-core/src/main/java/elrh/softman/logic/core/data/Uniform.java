package elrh.softman.logic.core.data;

/**
 * Immutable garment choices shared by the teams of a club.
 *
 * @param capColor cap RGB colour
 * @param jerseyColor jersey base RGB colour
 * @param stripeColor jersey stripe RGB colour
 * @param pantsColor pants RGB colour
 * @param socksColor visible socks RGB colour
 * @param numberColor back number RGB colour
 * @param nameColor back name and front lettering RGB colour
 * @param stripeStyle jersey stripe layout
 * @param chestStyle logo or club name on the front
 * @param pantsStyle long pants or short pants with socks
 */
public record Uniform(String capColor, String jerseyColor, String stripeColor, String pantsColor,
                      String socksColor, String numberColor, String nameColor,
                      StripeStyle stripeStyle, ChestStyle chestStyle, PantsStyle pantsStyle) {

    public Uniform {
        for (var color : new String[] {capColor, jerseyColor, stripeColor, pantsColor, socksColor, numberColor, nameColor}) {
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
        CHEST_STRIPE("Horizontal chest stripe");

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
        LOGO("Logo on left chest"), NAME("Club name across chest");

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
        LONG("Long pants"), SHORT("Short pants with socks");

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
