package eu.amadeos.games.reef.domain;

/** How a game ended: the points, the wave the last sub was lost in, and how hard the game was. */
public record GameResult(int score, int wave, Difficulty difficulty) {
}
