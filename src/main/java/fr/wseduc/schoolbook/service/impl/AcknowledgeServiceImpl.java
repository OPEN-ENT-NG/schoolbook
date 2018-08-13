package fr.wseduc.schoolbook.service.impl;

import java.util.ArrayList;
import java.util.List;

import org.entcore.common.sql.Sql;
import org.entcore.common.sql.SqlResult;
import org.entcore.common.sql.SqlStatementsBuilder;
import org.entcore.common.user.UserInfos;

import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.schoolbook.service.AcknowledgeService;
import fr.wseduc.webutils.Either;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

public class AcknowledgeServiceImpl implements AcknowledgeService {

	private final Sql sql;
	private final String schema;

	public AcknowledgeServiceImpl() {
		sql = Sql.getInstance();
		schema = SchoolBook.SCHEMA + ".";
	}

	@Override
	public void create(final String wordId, final UserInfos user, final String studentId,
			final Handler<Either<String, JsonObject>> handler) {
		final SqlStatementsBuilder builder = new SqlStatementsBuilder();
		final String mergeUserQuery = "SELECT " + schema + "merge_users(?,?)";
		builder.prepared(mergeUserQuery, new JsonArray().add(user.getUserId()).add(user.getUsername()));

		String query = "INSERT INTO " + schema
				+ "acknowledgment (owner, word_id, student_id) VALUES (?,?,?) returning id";
		JsonArray values = new JsonArray().add(user.getUserId()).add(Sql.parseId(wordId)).add(studentId);

		builder.prepared(query, values);

		sql.transaction(builder.build(), SqlResult.validUniqueResultHandler(1, handler));

	}

	@Override
	public void unacknowledgedUsersForWord(String wordId, final Handler<Either<String, List<String>>> handler) {
		String subQuery = String.format("SELECT student_id FROM %sacknowledgment WHERE word_id=?", schema);
		String query = String.format(//
				"SELECT user_id FROM %sword_user_recipient wur WHERE wur.user_id NOT IN (%s) AND wur.word_id= ?",
				schema, subQuery);
		Object id = Sql.parseId(wordId);
		JsonArray values = new JsonArray().add(id).add(id);
		final SqlStatementsBuilder builder = new SqlStatementsBuilder();
		builder.prepared(query, values);
		sql.transaction(builder.build(), SqlResult.validResultHandler(0, res -> {
			if (res.isRight()) {
				JsonArray userIds = res.right().getValue();
				List<String> userIdsList = new ArrayList<>();
				for (int i = 0; i < userIds.size(); i++) {
					userIdsList.add(userIds.getJsonObject(i).getString("user_id"));
				}
				handler.handle(new Either.Right<>(userIdsList));
			} else {
				handler.handle(new Either.Left<>(res.left().getValue()));
			}
		}));
	}
}
