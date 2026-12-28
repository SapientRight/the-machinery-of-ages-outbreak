package dev.tmoa.outbreak.infection;



/** Which wounds can carry the infection. Free of Minecraft, so that the offline test runs the code of the game. */
public final class InfectionOdds {
    private InfectionOdds() {
    }

    /** The chance that belongs to a wound. A deep wound, which only Vulnus makes, counts as a laceration. Others never infect. */
    public static double of(String wound, double scratch, double laceration, double bite) {
        return switch (wound) {
            case "scratch" -> scratch;
            case "laceration", "deep_wound" -> laceration;
            case "bite" -> bite;
            default -> 0;
        };
    }
}