package fr.wseduc.schoolbook.service.impl;

import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.schoolbook.service.ResponseService;
import fr.wseduc.webutils.Either;
import org.entcore.common.sql.Sql;
import org.entcore.common.sql.SqlResult;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.Handler;
import org.vertx.java.core.json.JsonArray;
import org.vertx.java.core.json.JsonObject;
import org.vertx.java.core.logging.Logger;
import org.vertx.java.core.logging.impl.LoggerFactory;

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
                       final Handler<Either<String, JsonObject>> result) {
        String query =
                "INSERT INTO " + schema + "response (parent_id, word_id, student_id, comment) VALUES (?,?,?,?)";

        JsonArray values = new JsonArray()
                .add(user.getUserId())
                .add(wordId)
                .add(studentId)
                .add(text);

        sql.prepared(query, values, SqlResult.validUniqueResultHandler(result));
    }


}
