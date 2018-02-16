package fr.wseduc.schoolbook.service.impl;


import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.schoolbook.service.AcknowledgeService;
import fr.wseduc.webutils.Either;
import org.entcore.common.sql.Sql;
import org.entcore.common.sql.SqlResult;
import org.entcore.common.sql.SqlStatementsBuilder;
import org.entcore.common.user.UserInfos;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.core.logging.Logger;
import io.vertx.core.logging.LoggerFactory;

public class AcknowledgeServiceImpl implements AcknowledgeService{

    private final Sql sql;
    private final String schema;
    private static final Logger log = LoggerFactory.getLogger(WordServiceImpl.class);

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

        String query =
                "INSERT INTO " + schema + "acknowledgment (owner, word_id, student_id) VALUES (?,?,?) returning id";
        JsonArray values = new JsonArray()
                .add(user.getUserId())
                .add(Sql.parseId(wordId))
                .add(studentId);

        builder.prepared(query, values);

        sql.transaction(builder.build(), SqlResult.validUniqueResultHandler(1, handler));

    }
}
