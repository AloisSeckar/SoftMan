package elrh.softman.db;

import com.j256.ormlite.field.FieldType;
import com.j256.ormlite.field.SqlType;
import com.j256.ormlite.field.types.BaseDataType;
import com.j256.ormlite.support.DatabaseResults;
import elrh.softman.logic.core.data.Uniform;
import java.lang.reflect.Field;
import java.sql.SQLException;

/** Stores a uniform as a versioned, validated string without Java object deserialization. */
public class UniformPersister extends BaseDataType {

    private static final UniformPersister SINGLETON = new UniformPersister();

    private UniformPersister() {
        super(SqlType.STRING, new Class<?>[] { Uniform.class });
    }

    /** @return the OrmLite persister instance */
    public static UniformPersister getSingleton() {
        return SINGLETON;
    }

    @Override
    public Object parseDefaultString(FieldType fieldType, String defaultStr) {
        return defaultStr;
    }

    @Override
    public Object resultToSqlArg(FieldType fieldType, DatabaseResults results, int columnPos) throws SQLException {
        return results.getString(columnPos);
    }

    @Override
    public Object sqlArgToJava(FieldType fieldType, Object sqlArg, int columnPos) throws SQLException {
        if (!(sqlArg instanceof String value) || value.length() > 200) {
            throw new SQLException("Missing or invalid uniform data");
        }
        var fields = value.split("\\|", -1);
        if (fields.length != 13 || !fields[0].equals("2")) {
            throw new SQLException("Unsupported uniform format");
        }
        try {
            return new Uniform(fields[1], fields[2], fields[3], fields[4], fields[5], fields[6], fields[7],
                fields[8], fields[9], Uniform.StripeStyle.valueOf(fields[10]),
                Uniform.ChestStyle.valueOf(fields[11]), Uniform.PantsStyle.valueOf(fields[12]));
        } catch (IllegalArgumentException ex) {
            throw new SQLException("Invalid uniform data", ex);
        }
    }

    @Override
    public Object javaToSqlArg(FieldType fieldType, Object javaObject) throws SQLException {
        if (!(javaObject instanceof Uniform uniform)) {
            throw new SQLException("A uniform is required");
        }
        return String.join("|", "2", uniform.capColor(), uniform.jerseyColor(), uniform.stripeColor(),
            uniform.pantsColor(), uniform.socksColor(), uniform.beltColor(), uniform.shoesColor(),
            uniform.numberColor(), uniform.nameColor(),
            uniform.stripeStyle().name(), uniform.chestStyle().name(), uniform.pantsStyle().name());
    }

    @Override
    public boolean isValidForField(Field field) {
        return Uniform.class == field.getType();
    }
}
