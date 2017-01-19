package fr.wseduc.schoolbook.service.impl;

import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.schoolbook.service.ResponseService;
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

import static org.entcore.common.sql.Sql.parseId;
import static org.entcore.common.sql.SqlResult.validRowsResultHandler;

public class ResponseServiceImpl implements ResponseService{
    private final Sql sql;
    private final String schema;
    private static final Logger log = LoggerFactory.getLogger(WordServiceImpl.class);

    public ResponseServiceImpl() {
        sql = Sql.getInstance();
        schema = SchoolBook.SCHEMA + ".";
    }

    @Override
    public void create(final String wordId, final UserInfos user, final String studentId, final String text,
                       final Handler<Either<String, JsonObject>> handler) {

        final SqlStatementsBuilder builder = new SqlStatementsBuilder();
        final String mergeUserQuery = "SELECT " + schema + "merge_users(?,?)";
        builder.prepared(mergeUserQuery, new JsonArray().addString(user.getUserId()).addString(user.getUsername()));

        final Object wId = Sql.parseId(wordId);

        final String query =
                "INSERT INTO " + schema + "response (owner, word_id, student_id, comment) VALUES (?,?,?,?) returning id as response_id";

        final JsonArray values = new JsonArray().add(user.getUserId()).add(wId).add(studentId).add(text);

        builder.prepared(query, values);

        //ack if not exist
        final String queryAck =
                "INSERT INTO " + schema + "acknowledgment (owner, word_id, student_id) SELECT ?,?,? WHERE NOT EXISTS " +
                        "(SELECT 1 FROM " + schema + "acknowledgment WHERE owner = ? AND word_id = ? AND student_id = ?) returning id as acknowledgment_id";
        final JsonArray ackValues = new JsonArray().add(user.getUserId()).add(wId).add(studentId)
                .add(user.getUserId()).add(wId).add(studentId);

        builder.prepared(queryAck, ackValues);

        sql.transaction(builder.build(), SqlResult.validResultsHandler(new Handler<Either<String, JsonArray>>() {
            @Override
            public void handle(Either<String, JsonArray> event) {
                if (event.isRight()) {
                    final JsonArray ja = event.right().getValue();
                    if (ja != null && ja.size() == 3) {
                        final JsonObject joResult = new JsonObject();
                        for (Object o : ja) {
                            if (!(o instanceof JsonArray)) continue;
                            final JsonArray ra = (JsonArray) o;
                            if (ra.size() > 0) {
                                if (!(ra.get(0) instanceof JsonObject)) continue;
                                final JsonObject ro = ra.get(0);
                                if (ro.containsField("response_id")) {
                                    joResult.putNumber("response_id", ro.getNumber("response_id"));
                                } else if (ro.containsField("acknowledgment_id")) {
                                    joResult.putNumber("acknowledgment_id", ro.getNumber("acknowledgment_id"));
                                }
                            }
                        }

                        handler.handle(new Either.Right<String, JsonObject>(joResult));
                        return;
                    }

                    handler.handle(new Either.Left<String, JsonObject>("missing.result"));
                } else {
                    handler.handle(new Either.Left<String, JsonObject>(event.left().getValue()));
                }
            }
        }));
    }

    public void update(final String id, final String text,
                       final Handler<Either<String, JsonObject>> handler) {

        final String query =
                "UPDATE " + schema + "response SET comment = ?, modified = timezone('utc'::text, now()) WHERE id = ?";

        sql.prepared(query, new JsonArray().addString(text).add(parseId(id)), validRowsResultHandler(handler));
    }

}
