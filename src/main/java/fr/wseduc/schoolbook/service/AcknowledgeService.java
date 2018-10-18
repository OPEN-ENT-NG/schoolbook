package fr.wseduc.schoolbook.service;

import java.util.List;

import org.entcore.common.user.UserInfos;

import fr.wseduc.webutils.Either;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonObject;

public interface AcknowledgeService {

	void create(final String wordId, final UserInfos user, final String studentId,
			final Handler<Either<String, JsonObject>> handler);

	void unacknowledgedUsersForWord(final UserInfos user, final String wordId,
			final Handler<Either<String, List<String>>> handler);
}
