package elrh.softman.logic.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PAOutcome {

    STRIKEOUT(true, 0, 3, 3, 3),
    WALK(false, 4, 4, 0, 2),
    HIT_BY_PITCH(false, 1, 4, 0, 2),
    SACRIFICE_FLY(false, 0, 3, 0, 2),
    IN_PLAY(true, 0, 3, 1, 3);

    private final boolean atBat;
    private final int minBalls;
    private final int maxBalls;
    private final int minStrikes;
    private final int maxBaseStrikes;

}
