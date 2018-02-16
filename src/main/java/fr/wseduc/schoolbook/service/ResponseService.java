package fr.wseduc.schoolbook.service;


import fr.wseduc.webutils.Either;
import org.entcore.common.user.UserInfos;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonObject;

public interface ResponseService {

    void create(final String wordId, final UserInfos user, final String studentId, final String text, final
                Handler<Either<String, JsonObject>> handler);

    void update(final String id, final String text,
                final Handler<Either<String, JsonObject>> handler);
}
