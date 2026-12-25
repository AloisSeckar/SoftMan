package elrh.softman.logic.core.data;

import elrh.softman.logic.enums.PlayerGender;
import java.util.Objects;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data @EqualsAndHashCode(callSuper=true) @NoArgsConstructor
public class ClubInfo extends AbstractEntity {

    private Long clubId;

    private String name;

    private String shortName;

    private String logo;

    private String city;

    private String stadium;

    private String color; // web hex, e.g. "#ADD8E6"

    private Uniform homeUniform;

    private Uniform awayUniform;

    private Uniform womenHomeUniform;

    private Uniform womenAwayUniform;

    private int registered;

    private long money;

    /**
     * Returns a club's kit for the given gender and match role.
     *
     * @param gender team's gender
     * @param home true for home, false for away
     * @return the selected uniform
     */
    public Uniform getUniform(PlayerGender gender, boolean home) {
        return switch (Objects.requireNonNull(gender, "gender")) {
            case M -> home ? homeUniform : awayUniform;
            case F -> home ? womenHomeUniform : womenAwayUniform;
        };
    }

    /**
     * Replaces a club's kit for the given gender and match role.
     *
     * @param gender team's gender
     * @param home true for home, false for away
     * @param uniform new uniform
     */
    public void setUniform(PlayerGender gender, boolean home, Uniform uniform) {
        Objects.requireNonNull(uniform, "uniform");
        switch (Objects.requireNonNull(gender, "gender")) {
            case M -> {
                if (home) homeUniform = uniform;
                else awayUniform = uniform;
            }
            case F -> {
                if (home) womenHomeUniform = uniform;
                else womenAwayUniform = uniform;
            }
        }
    }

    @Override
    public Long getId() {
        return getClubId();
    }

}
