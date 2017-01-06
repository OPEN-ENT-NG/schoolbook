package fr.wseduc.schoolbook.service;

import fr.wseduc.webutils.Either;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.Handler;
import org.vertx.java.core.json.JsonArray;
import org.vertx.java.core.json.JsonObject;

import java.util.List;

public interface WordService {

	void publish(final JsonObject word, final UserInfos user, final Handler<Either<String, JsonObject>> handler);

	void delete(List<String> wordIds, Handler<Either<String, JsonObject>> result);

	void list(String ownerId, int page, int pagingSize, final Handler<Either<String, JsonArray>> handler);

	void listWordByRecipient(String studentId, int page, int pagingSize, final Handler<Either<String, JsonArray>> handler);

	void wordReport(Number wordId, final Handler<Either<String, JsonArray>> handler);

}
