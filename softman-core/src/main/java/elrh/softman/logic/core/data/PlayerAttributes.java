package elrh.softman.logic.core.data;

import java.util.UUID;
import java.util.random.RandomGenerator;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data @EqualsAndHashCode(callSuper=true)
public class PlayerAttributes extends AbstractEntity {

    private UUID playerAttributesId = UUID.randomUUID();

    private int battingPower;

    private int swingControl;

    private int pitchEvaluation;

    private int pitchingSpeed;

    private int ballControl;

    private int pitchVariety;

    private int fieldingReach;

    private int gloveControl;

    private int throwControl;

    private int strength;

    private int speed;

    private int endurance;

    private int recovery;

    private int talent;

    private int dedication;

    private int luck;

    private int fatigue;

    // rolls a new player; the no-arg constructor is for ORMLite, whose fields come from the save file
    public PlayerAttributes(RandomGenerator random) {
        this.battingPower = random.nextInt(100) + 1;
        this.swingControl = random.nextInt(100) + 1;
        this.pitchEvaluation = random.nextInt(100) + 1;
        this.pitchingSpeed = random.nextInt(100) + 1;
        this.ballControl = random.nextInt(100) + 1;
        this.pitchVariety = random.nextInt(100) + 1;
        this.fieldingReach = random.nextInt(100) + 1;
        this.gloveControl = random.nextInt(100) + 1;
        this.throwControl = random.nextInt(100) + 1;
        this.strength = random.nextInt(100) + 1;
        this.speed = random.nextInt(100) + 1;
        this.endurance = random.nextInt(100) + 1;
        this.recovery = random.nextInt(100) + 1;
        this.talent = random.nextInt(100) + 1;
        this.dedication = random.nextInt(100) + 1;
        this.luck = random.nextInt(100) + 1;
        this.fatigue = 0;
    }

    public PlayerAttributes() {
    }

    public int getBattingSkill() {
        return (battingPower + swingControl + pitchEvaluation) / 3;
    }

    public int getPitchingSkill() {
        return (pitchingSpeed + ballControl + pitchVariety) / 3;
    }

    public int getFieldingSkill() {
        return (fieldingReach + gloveControl + throwControl) / 3;
    }

    public int getPhysicalSkill() {
        return (strength + speed + endurance + recovery) / 4;
    }

    public int getTotal() {
        return (getBattingSkill() + getPitchingSkill() + getFieldingSkill() + getPhysicalSkill()) / 4;
    }

    @Override
    public UUID getId() {
        return getPlayerAttributesId();
    }

}
