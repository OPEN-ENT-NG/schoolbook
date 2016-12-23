package fr.wseduc.schoolbook.service.impl;

import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.schoolbook.service.WordService;
import fr.wseduc.webutils.Either;
import org.entcore.common.sql.Sql;
import org.entcore.common.sql.SqlResult;
import org.entcore.common.sql.SqlStatementsBuilder;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.Handler;
import org.vertx.java.core.json.JsonArray;
import org.vertx.java.core.json.JsonObject;
import org.vertx.java.core.logging.Logger;
import org.vertx.java.core.logging.impl.LoggerFactory;

import java.util.List;

public class WordServiceImpl implements WordService {
	private final Sql sql;
	private final String schema;
	private static final Logger log = LoggerFactory.getLogger(WordServiceImpl.class);

	public WordServiceImpl() {
		sql = Sql.getInstance();
		schema = SchoolBook.SCHEMA + ".";
	}

	@Override
	public void publish(final JsonObject word, final UserInfos user, final Handler<Either<String, JsonObject>> handler) {

		final JsonArray usersJa = word.getArray("globalUsers");
		final String queryNewWordId = "SELECT nextval('" + schema + "word_id_seq') as id";
		sql.raw(queryNewWordId, SqlResult.validUniqueResultHandler(new Handler<Either<String, JsonObject>>() {
			@Override
			public void handle(Either<String, JsonObject> event) {
				if (event.isRight()) {
					final Long wordId = event.right().getValue().getLong("id");
					final SqlStatementsBuilder s = new SqlStatementsBuilder();

					createWord(s, wordId, word, user);
					createUserRecipient(s, wordId, usersJa);
					sql.transaction(s.build(), SqlResult.validUniqueResultHandler(0, handler));
				} else {
					log.error("failure to create a word : " + event.left().getValue());
					handler.handle(new Either.Left<String, JsonObject>(event.left().getValue()));
				}
			}
		}));

	}

	private void createWord(final SqlStatementsBuilder s, final Long wordId, JsonObject word, UserInfos user) {

		final String mergeUserQuery = "SELECT " + schema + "merge_users(?,?)";
		s.prepared(mergeUserQuery, new JsonArray().addString(user.getUserId()).addString(user.getUsername()));

		final String query = "INSERT INTO " + schema + "word (id, title, text, acknowledgment, reply, category, owner) " +
				"VALUES (?,?,?,?,?,?,?)";

		final JsonArray values = new JsonArray();
		values.addNumber(wordId).addString(word.getString("title")).addString(word.getString("text")).addBoolean(word.getBoolean("acknowledgment"))
				.addBoolean(word.getBoolean("reply")).addString(word.getString("category")).addString(user.getUserId());
		s.prepared(query, values);
	}


	private void createUserRecipient(final SqlStatementsBuilder s, final Long wordId, JsonArray users) {
		//TODO see for raw bulk request
		final String mergeUserQuery = "SELECT " + schema + "merge_users(?,?)";
		final String userRecipientQuery = "INSERT INTO " + schema + "word_user_recipient (word_id, user_id) VALUES (?,?)";

		for (int i=0;i<users.size();i++) {
			final JsonObject joUser =  users.<JsonObject>get(i);
			JsonArray mergeUserValues = new JsonArray();
			JsonArray userRecipientValues = new JsonArray();
			mergeUserValues.addString(joUser.getString("id")).addString(joUser.getString("name"));
			userRecipientValues.addNumber(wordId).addString(joUser.getString("id"));
			s.prepared(mergeUserQuery, mergeUserValues);
			s.prepared(userRecipientQuery, userRecipientValues);
		}
	}

	@Override
	public void delete(List<String> wordIds, Handler<Either<String, JsonObject>> result) {
		String deleteQuery =
				"DELETE FROM " + schema + "word WHERE id IN " + Sql.listPrepared(wordIds.toArray());

		sql.prepared(deleteQuery, new JsonArray(wordIds), SqlResult.validUniqueResultHandler(result));
	}
}