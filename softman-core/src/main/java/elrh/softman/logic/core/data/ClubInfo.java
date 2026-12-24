package elrh.softman.logic.core.data;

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

    private int registered;

    private long money;

    @Override
    public Long getId() {
        return getClubId();
    }

}
