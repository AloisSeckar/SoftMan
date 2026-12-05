package elrh.softman.logic.interfaces;

import elrh.softman.logic.Result;
import elrh.softman.logic.World;

// whole-world save/load; the only persistence operation the rest of the app is allowed to see
public interface IGameRepository {

    boolean saveExists(String gameId);

    Result save(String gameId, World world);

    Result load(String gameId, World world);

}
