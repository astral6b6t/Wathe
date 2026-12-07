package dev.doctor4t.wathe.game;

public final class TeamSizes {
    private static final int ACCOMPLICE_FROM = 8;

    private TeamSizes() {
    }

    public static int killers(int players) {
        if (players < ACCOMPLICE_FROM) return 1;
        return steps(players) / 2 + 1;
    }

    public static boolean hasAccomplice(int players) {
        return players >= ACCOMPLICE_FROM && steps(players) % 2 == 1;
    }

    private static int steps(int players) {
        return (players - ACCOMPLICE_FROM) / 2 + 1;
    }
}
