package fr.wseduc.schoolbook.service;

import fr.wseduc.webutils.Either;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.Handler;
import org.vertx.java.core.json.JsonArray;
import org.vertx.java.core.json.JsonObject;

public interface WordService {

	void publish(final JsonObject word, final UserInfos user, final Handler<Either<String, JsonObject>> handler);

	void list(String ownerId, int page, int pagingSize, final Handler<Either<String, JsonArray>> handler);

	void listWordByRecipient(String studentId, int page, int pagingSize, final Handler<Either<String, JsonArray>> handler);

	void wordReport(String wordId, final Handler<Either<String, JsonObject>> handler);

}
