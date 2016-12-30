package fr.wseduc.schoolbook.service;

import fr.wseduc.webutils.Either;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.Handler;
import org.vertx.java.core.json.JsonObject;

public interface AcknowledgeService {

    void create(final String wordId, final UserInfos user, final String studentId,
                final Handler<Either<String, JsonObject>> handler);
}
