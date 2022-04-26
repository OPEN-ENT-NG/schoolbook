package fr.wseduc.schoolbook.service;

import fr.wseduc.webutils.Either;
import org.entcore.common.user.UserInfos;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

public interface WordService {

	void publish(final JsonObject word, final UserInfos user, final Handler<Either<String, JsonObject>> handler);

	void list(final UserInfos user, WordFilters fitlers, final Handler<Either<String, JsonArray>> handler);

	void listWordByRecipient(String studentId, int page, int pagingSize,
			final Handler<Either<String, JsonArray>> handler);

	void wordReport(String wordId, final Handler<Either<String, JsonObject>> handler);
	void wordReportByUser(final UserInfos user, String wordId, final Handler<Either<String, JsonObject>> handler);

	void countUnreadByRecipient(final String userId, final String studentId, final Handler<Either<String, JsonObject>> handler);

}
